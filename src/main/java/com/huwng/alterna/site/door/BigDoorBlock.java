package com.huwng.alterna.site.door;

import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A door two or three blocks wide and high. All its blocks know which part they are; one of them has the
 * block entity that moves the wings, and what is solid follows the wings while they move.
 */
public class BigDoorBlock extends BaseEntityBlock {
    /** Where someone looks who stands in front of it. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Counted from the left and from below. */
    public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, 2), ROW = IntegerProperty.create("row", 0, 2);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN, POWERED = BlockStateProperties.POWERED;
    /** The wings swing towards the front instead; that is how a door gets its pins on the right. */
    public static final BooleanProperty TURNED = BooleanProperty.create("turned");
    private static final Map<Long, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public final DoorKind kind;

    public BigDoorBlock(DoorKind kind, BlockBehaviour.Properties properties) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLUMN, 0).setValue(ROW, 0)
                .setValue(OPEN, false).setValue(POWERED, false).setValue(TURNED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new BigDoorBlock(this.kind, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLUMN, ROW, OPEN, POWERED, TURNED);
    }

    // ---- parts

    private int heartRow() {
        return this.kind.height == 3 ? 1 : 0;
    }

    /** The block with the block entity in it. */
    public BlockPos heart(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getClockWise(), 1 - state.getValue(COLUMN)).above(this.heartRow() - state.getValue(ROW));
    }

    private BlockPos part(BlockPos heart, Direction facing, int column, int row) {
        return heart.relative(facing.getClockWise(), column - 1).above(row - this.heartRow());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(COLUMN) == 1 && state.getValue(ROW) == this.heartRow() ? new BigDoorBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Site.BIG_DOOR_ENTITY.get(), BigDoorBlockEntity::tick);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    // ---- setting it up and taking it down

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction look = context.getHorizontalDirection(), right = look.getClockWise();
        BlockPos pos = context.getClickedPos();
        if (this.kind.width == 3) {
            BlockPos heart = pos.above(this.heartRow());
            return this.fits(context, heart, look) ? this.defaultBlockState().setValue(FACING, look).setValue(COLUMN, 1).setValue(ROW, 0) : null;
        }
        // two wide: it stands with its pins in the clicked block, and reaches over to the side that was pointed at
        double across = (context.getClickLocation().x - pos.getX()) * right.getStepX() + (context.getClickLocation().z - pos.getZ()) * right.getStepZ();
        if (right.getStepX() + right.getStepZ() < 0) across += 1.0;
        boolean toRight = across >= 0.5;
        for (int attempt = 0; attempt < 2; attempt++, toRight = !toRight) {
            // turned about, left is right and the wing would swing the other way
            Direction facing = toRight ? look : look.getOpposite();
            if (this.fits(context, pos.relative(facing.getClockWise()), facing)) {
                return this.defaultBlockState().setValue(FACING, facing).setValue(TURNED, !toRight).setValue(COLUMN, 0).setValue(ROW, 0);
            }
        }
        return null;
    }

    private boolean fits(BlockPlaceContext context, BlockPos heart, Direction facing) {
        Level level = context.getLevel();
        for (int column = 0; column < this.kind.width; column++) {
            for (int row = 0; row < this.kind.height; row++) {
                BlockPos pos = this.part(heart, facing, column, row);
                if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced(context)) return false;
            }
        }
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.isClientSide()) return;
        BlockPos heart = this.heart(state, pos);
        for (int column = 0; column < this.kind.width; column++) {
            for (int row = 0; row < this.kind.height; row++) {
                BlockPos part = this.part(heart, state.getValue(FACING), column, row);
                if (!part.equals(pos)) level.setBlock(part, state.setValue(COLUMN, column).setValue(ROW, row), Block.UPDATE_ALL);
            }
        }
        this.checkPower(level, pos, level.getBlockState(pos));
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos heart = this.heart(state, pos);
        for (int column = 0; column < this.kind.width; column++) {
            for (int row = 0; row < this.kind.height; row++) {
                BlockPos part = this.part(heart, state.getValue(FACING), column, row);
                BlockState there = level.getBlockState(part);
                if (there.is(this) && there.getValue(COLUMN) == column && there.getValue(ROW) == row && there.getValue(FACING) == state.getValue(FACING)) {
                    level.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
    }

    // ---- opening and closing

    /** Locked: only redstone moves it, or a crowbar and some luck. By hand it just rattles. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(OPEN)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            level.playSound(null, pos, SiteSounds.DOOR_LOCKED.get(), SoundSource.BLOCKS, 0.8F, 0.95F + 0.1F * level.getRandom().nextFloat());
            level.blockEvent(this.heart(state, pos), this, BigDoorBlockEntity.RATTLE, 0);
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("block.alterna.big_door.locked"));
        }
        return InteractionResult.SUCCESS;
    }

    /** A crowbar is for the lock, not for the handle. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof CrowbarItem ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Something pulls at the wings; see {@link BigDoorBlockEntity}. */
    public void heave(Level level, BlockPos pos, BlockState state, boolean hard) {
        level.blockEvent(this.heart(state, pos), this, hard ? BigDoorBlockEntity.HEAVE : BigDoorBlockEntity.RATTLE, 0);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int event, int data) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity != null && entity.triggerEvent(event, data);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide() && !block.defaultBlockState().is(this)) this.checkPower(level, pos, state);
    }

    private void checkPower(Level level, BlockPos pos, BlockState state) {
        if (!state.is(this)) return;
        BlockPos heart = this.heart(state, pos);
        boolean powered = false;
        for (int column = 0; column < this.kind.width && !powered; column++)
            for (int row = 0; row < this.kind.height && !powered; row++) powered = level.hasNeighborSignal(this.part(heart, state.getValue(FACING), column, row));
        if (powered == state.getValue(POWERED)) return;
        this.set(level, state, heart, state.getValue(OPEN), powered);
        this.setOpen(level, pos, level.getBlockState(pos), powered);
    }

    public void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
        if (!state.is(this) || state.getValue(OPEN) == open) return;
        BlockPos heart = this.heart(state, pos);
        this.set(level, state, heart, open, state.getValue(POWERED));
        level.playSound(null, heart, (open ? this.kind.open : this.kind.close).get(), SoundSource.BLOCKS, this.kind == DoorKind.BUNKER ? 3.0F : 2.2F, 0.97F + 0.06F * level.getRandom().nextFloat());
    }

    private void set(Level level, BlockState state, BlockPos heart, boolean open, boolean powered) {
        for (int column = 0; column < this.kind.width; column++) {
            for (int row = 0; row < this.kind.height; row++) {
                BlockPos part = this.part(heart, state.getValue(FACING), column, row);
                BlockState there = level.getBlockState(part);
                if (there.is(this)) level.setBlock(part, there.setValue(OPEN, open).setValue(POWERED, powered), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    // ---- what is solid

    /** How far open it is at the moment, 0..1. */
    private float opened(BlockState state, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(this.heart(state, pos)) instanceof BigDoorBlockEntity door) return door.opened(1.0F);
        return state.getValue(OPEN) ? 1.0F : 0.0F;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape(state, this.opened(state, level, pos), false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape(state, this.opened(state, level, pos), true);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    /** A closed door keeps the light out. */
    @Override
    protected int getLightDampening(BlockState state) {
        return state.getValue(OPEN) ? 0 : 15;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return state.getValue(OPEN);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN);
    }

    /**
     * The piece of the door in this block. A wing that has swung out of the door way belongs to the blocks
     * with the pins; that part only stops bodies, a line of sight looks for it in vain.
     */
    private VoxelShape shape(BlockState state, float opened, boolean solid) {
        int column = state.getValue(COLUMN), row = state.getValue(ROW), step = Math.round(opened * 48.0F);
        if (column >= this.kind.width || row >= this.kind.height) return Shapes.empty();
        Direction facing = state.getValue(FACING);
        boolean turned = state.getValue(TURNED);
        long key = ((((((long) this.kind.ordinal() * 4 + facing.get2DDataValue()) * 3 + column) * 3 + row) * 64 + step) * 2 + (turned ? 1 : 0)) * 2 + (solid ? 1 : 0);
        return SHAPES.computeIfAbsent(key, unused -> build(this.kind, facing, column, row, step / 48.0, turned, solid));
    }

    private static VoxelShape build(DoorKind kind, Direction facing, int column, int row, double opened, boolean turned, boolean solid) {
        double left = (column - 1) * 16.0, bottom = kind.bottom() + row * 16.0;
        AABB own = new AABB(left, bottom, 0.0, left + 16.0, bottom + 16.0, 16.0);
        VoxelShape shape = Shapes.empty();
        for (int[] part : kind.frame) shape = add(shape, new AABB(part[0], part[1], part[2], part[3], part[4], part[5]), own, facing, left, bottom);
        double top = kind == DoorKind.LAB ? 28.0 : 32.0;
        for (DoorKind.Leaf leaf : kind.leaves) {
            if (kind.slides()) {
                double off = leaf.way() * opened * DoorKind.SLIDES;
                double x0 = Math.max(leaf.x0() + off, -DoorKind.POCKET), x1 = Math.min(leaf.x1() + off, 16.0 + DoorKind.POCKET);
                shape = add(shape, new AABB(x0, kind.bottom(), leaf.z0(), x1, top, leaf.z1()), own, facing, left, bottom);
                continue;
            }
            double angle = opened * Mth.HALF_PI * leaf.way() * (turned ? -1 : 1), sin = Math.sin(angle), cos = Math.cos(angle);
            double pinZ = turned ? 16.0 - leaf.pinZ() : leaf.pinZ();
            int pieces = opened < 0.01 || opened > 0.99 ? 1 : 8;
            boolean home = Mth.floor(Mth.clamp((leaf.pinX() + 16.0) / 16.0, 0.0, kind.width - 0.01)) == column;
            for (int i = 0; i < pieces; i++) {
                double from = leaf.x0() + (leaf.x1() - leaf.x0()) * i / pieces, to = leaf.x0() + (leaf.x1() - leaf.x0()) * (i + 1) / pieces;
                double minX = 99.0, minZ = 99.0, maxX = -99.0, maxZ = -99.0;
                for (int corner = 0; corner < 4; corner++) {
                    double dx = ((corner & 1) == 0 ? from : to) - leaf.pinX(), dz = ((corner & 2) == 0 ? leaf.z0() : leaf.z1()) - pinZ;
                    double x = leaf.pinX() + dx * cos + dz * sin, z = pinZ - dx * sin + dz * cos;
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minZ = Math.min(minZ, z);
                    maxZ = Math.max(maxZ, z);
                }
                AABB piece = new AABB(minX, kind.bottom(), minZ, maxX, top, maxZ);
                shape = add(shape, piece, own, facing, left, bottom);
                if (!solid || !home) continue;
                AABB behind = new AABB(-99.0, bottom, -99.0, 99.0, bottom + 16.0, 0.0), before = new AABB(-99.0, bottom, 16.0, 99.0, bottom + 16.0, 99.0);
                shape = add(add(shape, piece, behind, facing, left, bottom), piece, before, facing, left, bottom);
            }
        }
        return shape.optimize();
    }

    private static VoxelShape add(VoxelShape shape, AABB box, AABB within, Direction facing, double left, double bottom) {
        double x0 = Math.max(box.minX, within.minX), y0 = Math.max(box.minY, within.minY), z0 = Math.max(box.minZ, within.minZ);
        double x1 = Math.min(box.maxX, within.maxX), y1 = Math.min(box.maxY, within.maxY), z1 = Math.min(box.maxZ, within.maxZ);
        if (x1 - x0 < 0.01 || y1 - y0 < 0.01 || z1 - z0 < 0.01) return shape;
        x0 = (x0 - left) / 16.0;
        x1 = (x1 - left) / 16.0;
        y0 = (y0 - bottom) / 16.0;
        y1 = (y1 - bottom) / 16.0;
        z0 /= 16.0;
        z1 /= 16.0;
        // the model faces south; turned the same way as the picture of it, see BigDoorRenderer
        VoxelShape piece = switch (facing) {
            case WEST -> Shapes.create(z0, y0, 1.0 - x1, z1, y1, 1.0 - x0);
            case SOUTH -> Shapes.create(1.0 - x1, y0, 1.0 - z1, 1.0 - x0, y1, 1.0 - z0);
            case EAST -> Shapes.create(1.0 - z1, y0, x0, 1.0 - z0, y1, x1);
            default -> Shapes.create(x0, y0, z0, x1, y1, z1);
        };
        return Shapes.or(shape, piece);
    }
}
