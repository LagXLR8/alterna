package com.huwng.alterna.site.pipe;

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
import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.Turns;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.material.FluidState;

/** The end of a pipe. While it is open and there is something in the pipes, it pours into the block in front of it. */
public class PipeTapBlock extends Piping {
    public static final MapCodec<PipeTapBlock> CODEC = simpleCodec(PipeTapBlock::new);
    /** Where it pours. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** What is running out of it right now. */
    public static final EnumProperty<PipeFlow> FLOW = EnumProperty.create("flow", PipeFlow.class);

    public PipeTapBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true).setValue(FLOW, PipeFlow.NONE).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, FLOW, WATERLOGGED);
        builder.add(ARMS);
    }

    private static final BooleanProperty[] ARMS = PipeBlock.ARMS;

    @Override
    protected boolean joins(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction facing = context.getClickedFace();
        // hung on the end of a pipe that comes down or goes up, it looks at whoever puts it there
        if (level.getBlockState(pos.relative(facing.getOpposite())).getBlock() instanceof Piping && facing.getAxis().isVertical() && !context.isSecondaryUseActive()) facing = context.getHorizontalDirection().getOpposite();
        BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(WATERLOGGED, wet(level, pos));
        for (Direction side : Direction.values()) state = state.setValue(ARMS[side.ordinal()], side != facing && joined(level, pos, side));
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random).setValue(ARMS[direction.ordinal()], direction != state.getValue(FACING) && joined(level, pos, direction));
    }

    /** Called with what is in the pipes behind it. */
    static void run(ServerLevel level, BlockPos pos, PipeFlow in) {
        BlockState state = level.getBlockState(pos);
        PipeFlow flow = state.getValue(OPEN) ? in : PipeFlow.NONE, before = state.getValue(FLOW);
        if (flow != before) level.setBlock(pos, state.setValue(FLOW, flow), Block.UPDATE_CLIENTS);
        BlockPos front = pos.relative(state.getValue(FACING));
        if (!level.isLoaded(front)) return;
        FluidState there = level.getFluidState(front);
        // the one that was running dries up from here on
        if (before.fluid != null && flow != before && there.getType().isSame(before.fluid)) level.scheduleTick(front, there.getType(), there.getType().getTickDelay(level));
        if (flow.fluid == null || there.getType().isSame(flow.fluid)) return;
        if (flow == PipeFlow.WATER && level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, front)) return;
        BlockState block = level.getBlockState(front);
        if (!block.canBeReplaced(flow.fluid) || block.getBlock() instanceof LiquidBlock) return;
        if (!block.isAir()) Block.dropResources(block, level, front);
        level.setBlock(front, flow.fluid.getFlowing(8, true).createLegacyBlock(), Block.UPDATE_ALL);
    }

    /** Whether a tap pours that into this block. Then it does not dry up, although there is no source. */
    public static boolean pours(BlockGetter level, BlockPos into, net.minecraft.world.level.material.Fluid fluid) {
        for (Direction side : Direction.values()) {
            BlockState state = level.getBlockState(into.relative(side));
            if (!(state.getBlock() instanceof PipeTapBlock) || state.getValue(FACING) != side.getOpposite()) continue;
            PipeFlow flow = state.getValue(FLOW);
            if (flow.fluid != null && flow.fluid.isSame(fluid)) return true;
        }
        return false;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos front = pos.relative(state.getValue(FACING));
        FluidState there = level.getFluidState(front);
        if (state.getValue(FLOW) != PipeFlow.NONE && !there.isEmpty()) level.scheduleTick(front, there.getType(), there.getType().getTickDelay(level));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            boolean open = !state.getValue(OPEN);
            level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
            level.playSound(null, pos, SiteSounds.BUTTON.get(), SoundSource.BLOCKS, 0.5F, open ? 0.8F : 0.7F);
            refresh(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        PipeFlow flow = state.getValue(FLOW);
        if (flow == PipeFlow.NONE) return;
        Direction facing = state.getValue(FACING);
        Vec3 mouth = Vec3.atCenterOf(pos).add(facing.getUnitVec3().scale(0.7)).add(0.0, facing.getAxis().isVertical() ? 0.0 : -0.42, 0.0);
        for (int i = 0; i < 3; i++) level.addParticle(flow == PipeFlow.WATER ? ParticleTypes.SPLASH : ParticleTypes.SMOKE, mouth.x + (random.nextDouble() - 0.5) * 0.3, mouth.y, mouth.z + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.0, 0.0);
        if (random.nextInt(6) == 0) level.playLocalSound(mouth.x, mouth.y, mouth.z, flow == PipeFlow.WATER ? SoundEvents.WATER_AMBIENT : SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 0.35F + 0.25F * random.nextFloat(), 0.8F + 0.4F * random.nextFloat(), false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction front = state.getValue(FACING), top = front.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
        return Shapes.or(Turns.box(front, top, 2, 2, 1.5, 14, 14, 13), front.getAxis().isVertical() ? Turns.box(front, top, 5, 5, -3, 11, 11, 1.5) : Turns.box(front, top, 5, 1.5, -5, 11, 11.5, 1.5));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(ARMS[rotation.rotate(side).ordinal()], state.getValue(ARMS[side.ordinal()]));
        return turned;
    }
}
