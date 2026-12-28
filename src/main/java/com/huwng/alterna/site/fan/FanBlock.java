package com.huwng.alterna.site.fan;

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
import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.Turns;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.PushReaction;

/** A fan one, two or three blocks across, in a wall, on the floor or under a ceiling. It only looks and sounds as if it blew. */
public class FanBlock extends Block implements EntityBlock {
    /** Where the front of it looks. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final IntegerProperty COLUMN = IntegerProperty.create("column", 0, 2), ROW = IntegerProperty.create("row", 0, 2);
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public final int size;

    public FanBlock(int size, Properties properties) {
        super(properties);
        this.size = size;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(COLUMN, 0).setValue(ROW, 0).setValue(ON, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new FanBlock(this.size, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, COLUMN, ROW, ON);
    }

    public static Direction up(Direction facing) {
        return facing.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
    }

    /** Along x of the model. */
    public static Direction across(Direction facing) {
        return switch (facing) {
            case UP -> Direction.WEST;
            case DOWN -> Direction.EAST;
            default -> facing.getClockWise();
        };
    }

    /** The part that has the block entity: the middle one, or the last of two. */
    private int middle() {
        return this.size == 1 ? 0 : 1;
    }

    private BlockPos part(BlockPos heart, Direction facing, int column, int row) {
        return heart.relative(across(facing), column - this.middle()).relative(up(facing), row - this.middle());
    }

    private BlockPos heart(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return pos.relative(across(facing), this.middle() - state.getValue(COLUMN)).relative(up(facing), this.middle() - state.getValue(ROW));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(COLUMN) == this.middle() && state.getValue(ROW) == this.middle() ? new FanBlockEntity(pos, state) : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() && type == Site.FAN_ENTITY.get() ? (BlockEntityTicker<T>) (BlockEntityTicker<FanBlockEntity>) FanBlockEntity::tick : null;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getClickedFace();
        // sneaking: into an opening, across the way one looks
        if (context.isSecondaryUseActive()) facing = context.getNearestLookingDirection().getOpposite();
        int[] order = this.size == 3 ? new int[] {1, 0, 2} : new int[] {0, 1};
        for (int row : order) {
            for (int column : order) {
                if (column >= this.size || row >= this.size) continue;
                BlockState state = this.defaultBlockState().setValue(FACING, facing).setValue(COLUMN, column).setValue(ROW, row);
                if (this.fits(context, this.heart(state, context.getClickedPos()), facing)) return state;
            }
        }
        return null;
    }

    private boolean fits(BlockPlaceContext context, BlockPos heart, Direction facing) {
        Level level = context.getLevel();
        for (int i = 0; i < this.size * this.size; i++) {
            BlockPos pos = this.part(heart, facing, i % this.size, i / this.size);
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).canBeReplaced(context)) return false;
        }
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.isClientSide()) return;
        BlockPos heart = this.heart(state, pos);
        for (int i = 0; i < this.size * this.size; i++) {
            BlockPos part = this.part(heart, state.getValue(FACING), i % this.size, i / this.size);
            if (!part.equals(pos)) level.setBlock(part, state.setValue(COLUMN, i % this.size).setValue(ROW, i / this.size), Block.UPDATE_ALL);
        }
    }

    private boolean isPart(BlockState there, BlockState state, int column, int row) {
        return there.is(this) && there.getValue(COLUMN) == column && there.getValue(ROW) == row && there.getValue(FACING) == state.getValue(FACING);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BlockPos heart = this.heart(state, pos);
        for (int i = 0; i < this.size * this.size; i++) {
            BlockPos part = this.part(heart, state.getValue(FACING), i % this.size, i / this.size);
            if (this.isPart(level.getBlockState(part), state, i % this.size, i / this.size)) level.setBlock(part, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        boolean on = !state.getValue(ON);
        BlockPos heart = this.heart(state, pos);
        for (int i = 0; i < this.size * this.size; i++) {
            BlockPos part = this.part(heart, state.getValue(FACING), i % this.size, i / this.size);
            BlockState there = level.getBlockState(part);
            if (this.isPart(there, state, i % this.size, i / this.size)) level.setBlock(part, there.setValue(ON, on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        level.playSound(null, pos, SiteSounds.LIGHT_SWITCH.get(), SoundSource.BLOCKS, 0.5F, on ? 0.9F : 0.75F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Turns.box(state.getValue(FACING), up(state.getValue(FACING)), 0.0, 0.0, 3.0, 16.0, 16.0, 13.0);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }
}
