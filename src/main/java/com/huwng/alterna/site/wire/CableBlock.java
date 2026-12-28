package com.huwng.alterna.site.wire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import com.huwng.alterna.mixin.RedStoneWireAccessor;
import com.huwng.alterna.site.block.ExitSignBlock;
import com.huwng.alterna.site.block.TubeLightBlock;
import com.huwng.alterna.site.block.WetBlock;
import com.huwng.alterna.site.door.BigDoorBlock;
import com.huwng.alterna.site.pipe.PipeValveBlock;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.redstone.Orientation;

/**
 * An electric cable. It carries a signal the way redstone dust does, but gets no weaker on the way: where it
 * runs, over slabs and stairs, up walls, along ceilings, round corners and under water, there is no room for repeaters. It only joins
 * cables of its own colour.
 */
public class CableBlock extends WetBlock {
    public static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);
    /** The sides of the block it is fixed to, by the number of the direction. */
    public static final BooleanProperty[] FACES = {BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST};
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    private static final Direction[] SIDES = Direction.values();
    private static final int MOST = 8192;
    private static final Map<List<CableRun>, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    /** While a cable listens, no cable speaks. */
    private static boolean mute;

    public CableBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(POWER, 0).setValue(WATERLOGGED, false);
        for (BooleanProperty face : FACES) state = state.setValue(face, false);
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACES).add(POWER, WATERLOGGED);
    }

    private static int count(BlockState state) {
        int count = 0;
        for (BooleanProperty face : FACES) if (state.getValue(face)) count++;
        return count;
    }

    // ---- what it is joined to

    /** The cable that this one, on that face, meets when it runs that way; null if there is none. In the same block it is this one. */
    @Nullable BlockPos partner(BlockGetter level, BlockPos pos, BlockState state, Direction face, Direction way) {
        // up the wall in front
        if (state.getValue(FACES[way.ordinal()])) return pos;
        BlockPos next = pos.relative(way);
        BlockState there = level.getBlockState(next);
        float depth = CableRun.depth(level, pos, face, way);
        if (depth > CableRun.DEEPEST) return null;
        if (there.is(this) && there.getValue(FACES[face.ordinal()])) return next;
        // half a block up, onto a slab or the next stair
        BlockPos up = next.relative(face.getOpposite());
        BlockState above = level.getBlockState(up);
        if (above.is(this) && above.getValue(FACES[face.ordinal()]) && isStep(1.0F - CableRun.depth(level, up, face, way.getOpposite()) + depth)) return up;
        if (!there.is(this) && there.isCollisionShapeFullBlock(level, next)) return null;
        BlockPos round = next.relative(face);
        BlockState beyond = level.getBlockState(round);
        if (!beyond.is(this)) return null;
        // half a block down
        if (beyond.getValue(FACES[face.ordinal()]) && isStep(1.0F + CableRun.depth(level, round, face, way.getOpposite()) - depth)) return round;
        // over the edge
        return depth < 0.01F && beyond.getValue(FACES[way.getOpposite().ordinal()]) ? round : null;
    }

    private static boolean isStep(float height) {
        return height > 0.01F && height <= CableRun.DEEPEST;
    }

    /** Things that are worked by a cable, or work one. */
    static boolean plugsInto(BlockGetter level, BlockPos pos, Direction way) {
        BlockPos next = pos.relative(way);
        BlockState there = level.getBlockState(next);
        Block block = there.getBlock();
        if (block instanceof CableBlock) return false;
        return block instanceof BigDoorBlock || block instanceof TubeLightBlock || block instanceof ExitSignBlock || block instanceof PipeValveBlock || block instanceof RedstoneLampBlock || block instanceof DoorBlock
                || block instanceof TrapDoorBlock || block instanceof PistonBaseBlock || there.canRedstoneConnectTo(level, next, way);
    }

    // ---- the signal

    /** What comes in from outside, from anything but cables of this colour. */
    private int fed(Level level, BlockPos pos) {
        int most = 0;
        RedStoneWireAccessor dust = (RedStoneWireAccessor) Blocks.REDSTONE_WIRE;
        mute = true;
        dust.alterna$setShouldSignal(false);
        try {
            for (Direction side : SIDES) {
                BlockPos next = pos.relative(side);
                BlockState there = level.getBlockState(next);
                if (there.getBlock() instanceof CableBlock) continue;
                // one weaker from dust, or the two would keep each other going for ever
                if (there.getBlock() instanceof RedStoneWireBlock) most = Math.max(most, there.getValue(RedStoneWireBlock.POWER) - 1);
                else most = Math.max(most, level.getSignal(next, side));
            }
        } finally {
            mute = false;
            dust.alterna$setShouldSignal(true);
        }
        return most;
    }

    private void partners(Level level, BlockPos pos, BlockState state, LongArrayList into) {
        for (Direction face : SIDES) {
            if (!state.getValue(FACES[face.ordinal()])) continue;
            for (Direction way : SIDES) {
                if (way.getAxis() == face.getAxis()) continue;
                BlockPos partner = this.partner(level, pos, state, face, way);
                if (partner != null && partner != pos) into.add(partner.asLong());
            }
        }
    }

    /** Works out the signal in everything that hangs together with this one, all at once. Returns all that is. */
    private LongLinkedOpenHashSet settle(Level level, BlockPos start) {
        LongLinkedOpenHashSet all = new LongLinkedOpenHashSet();
        LongArrayList open = new LongArrayList(), partners = new LongArrayList();
        int most = 0;
        all.add(start.asLong());
        open.add(start.asLong());
        for (int i = 0; i < open.size(); i++) {
            BlockPos pos = BlockPos.of(open.getLong(i));
            BlockState state = level.getBlockState(pos);
            if (!state.is(this)) continue;
            most = Math.max(most, this.fed(level, pos));
            partners.clear();
            this.partners(level, pos, state, partners);
            for (int k = 0; k < partners.size() && open.size() < MOST; k++) if (all.add(partners.getLong(k))) open.add(partners.getLong(k));
        }
        LongLinkedOpenHashSet told = new LongLinkedOpenHashSet();
        for (int i = 0; i < open.size(); i++) {
            BlockPos pos = BlockPos.of(open.getLong(i));
            BlockState state = level.getBlockState(pos);
            if (!state.is(this) || state.getValue(POWER) == most) continue;
            level.setBlock(pos, state.setValue(POWER, most), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            told.add(open.getLong(i));
            for (Direction side : SIDES) told.add(pos.relative(side).asLong());
        }
        for (long at : told.toLongArray()) level.updateNeighborsAt(BlockPos.of(at), this);
        return all;
    }

    /** Which sides get the signal: what it is fixed to, and what it runs up to. */
    private boolean gives(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        if (state.getValue(FACES[side.ordinal()])) return true;
        for (Direction face : SIDES) {
            if (face.getAxis() == side.getAxis() || !state.getValue(FACES[face.ordinal()])) continue;
            CableRun run = CableRun.of(this, level, pos, state, face);
            if (run.arms().isEmpty() || run.goes(side)) return true;
        }
        return false;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return mute || state.getValue(POWER) == 0 || !this.gives(level, pos, state, direction.getOpposite()) ? 0 : state.getValue(POWER);
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return this.getSignal(state, level, pos, direction);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return !mute;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null;
    }

    // ---- putting it up and taking it down

    private static boolean holds(LevelReader level, BlockPos pos, Direction face) {
        return CableRun.holds(level, pos, face);
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.getItemInHand().is(this.asItem()) && !state.getValue(FACES[context.getClickedFace().getOpposite().ordinal()]);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState there = level.getBlockState(pos), state = there.is(this) ? there : this.defaultBlockState().setValue(WATERLOGGED, wet(level, pos));
        Direction wanted = context.getClickedFace().getOpposite();
        if (!state.getValue(FACES[wanted.ordinal()]) && holds(level, pos, wanted)) return state.setValue(FACES[wanted.ordinal()], true);
        for (Direction look : context.getNearestLookingDirections()) if (!state.getValue(FACES[look.ordinal()]) && holds(level, pos, look)) return state.setValue(FACES[look.ordinal()], true);
        return null;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level.isClientSide()) return;
        boolean same = oldState.is(this);
        for (BooleanProperty face : FACES) same = same && oldState.getValue(face) == state.getValue(face);
        if (same) return;
        this.lookAround(level, pos);
    }

    /** All cables near by may have lost or found a partner. */
    private void lookAround(Level level, BlockPos pos) {
        LongLinkedOpenHashSet done = new LongLinkedOpenHashSet();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (level.getBlockState(near).is(this) && !done.contains(near.asLong())) done.addAll(this.settle(level, near.immutable()));
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        this.lookAround(level, pos);
        if (state.getValue(POWER) == 0) return;
        for (Direction side : SIDES) level.updateNeighborsAt(pos.relative(side), this);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        // more than it has already, or less: then this may have been where it came from
        if (!level.isClientSide() && block != this && this.fed(level, pos) != state.getValue(POWER)) this.settle(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (state.getValue(FACES[direction.ordinal()]) && !holds(level, pos, direction)) ticks.scheduleTick(pos, this, 1);
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState left = state;
        for (Direction face : SIDES) if (state.getValue(FACES[face.ordinal()]) && !holds(level, pos, face)) left = left.setValue(FACES[face.ordinal()], false);
        if (left == state) return;
        if (count(left) == 0) level.destroyBlock(pos, true);
        else {
            Block.popResource(level, pos, new ItemStack(this, count(state) - count(left)));
            level.setBlock(pos, left, Block.UPDATE_ALL);
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        for (Direction face : SIDES) if (state.getValue(FACES[face.ordinal()]) && holds(level, pos, face)) return true;
        return false;
    }

    /** With cables on several sides of the block only the one that was hit comes off. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) {
        if (count(state) > 1 && player.pick(player.blockInteractionRange() + 1.0, 1.0F, false) instanceof BlockHitResult hit && hit.getBlockPos().equals(pos)) {
            Vec3 at = hit.getLocation().subtract(Vec3.atCenterOf(pos));
            Direction nearest = null;
            double most = 0.0;
            for (Direction face : SIDES) {
                double out = at.dot(face.getUnitVec3());
                if (state.getValue(FACES[face.ordinal()]) && out > most) {
                    most = out;
                    nearest = face;
                }
            }
            if (nearest != null) {
                level.setBlock(pos, state.setValue(FACES[nearest.ordinal()], false), Block.UPDATE_ALL);
                if (!level.isClientSide() && !player.isCreative()) Block.popResource(level, pos, new ItemStack(this));
                return false;
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, tool, willHarvest, fluid);
    }

    // ---- shape

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.computeIfAbsent(CableRun.of(this, level, pos, state), runs -> {
            VoxelShape shape = Shapes.empty();
            for (CableRun run : runs) shape = Shapes.or(shape, run.shape());
            return shape.optimize();
        });
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : SIDES) turned = turned.setValue(FACES[rotation.rotate(side).ordinal()], state.getValue(FACES[side.ordinal()]));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : SIDES) turned = turned.setValue(FACES[mirror.mirror(side).ordinal()], state.getValue(FACES[side.ordinal()]));
        return turned;
    }
}
