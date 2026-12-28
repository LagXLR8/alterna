package com.huwng.alterna.site.frame;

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
import com.huwng.alterna.site.block.WetBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Rotation;

/** A steel frame with a deck on top: climb up inside it, sneak to climb down, and build it out as far as you like. */
public class ScaffoldBlock extends WetBlock implements ExtendingItem.Extending {
    public static final MapCodec<ScaffoldBlock> CODEC = simpleCodec(ScaffoldBlock::new);
    private static final VoxelShape DECK = Block.box(0.0, 14.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape FRAME = Shapes.or(DECK, Block.box(0.0, 0.0, 0.0, 2.0, 14.0, 2.0), Block.box(14.0, 0.0, 0.0, 16.0, 14.0, 2.0), Block.box(0.0, 0.0, 14.0, 2.0, 14.0, 16.0), Block.box(14.0, 0.0, 14.0, 16.0, 14.0, 16.0));

    public ScaffoldBlock(Properties properties) {
        super(properties);
        BlockState state = this.stateDefinition.any().setValue(WATERLOGGED, false);
        for (Direction side : Direction.Plane.HORIZONTAL) state = state.setValue(CatwalkBlock.RAILS[side.ordinal()], false);
        this.registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    /** True where another one stands beside it, and no braces are needed. */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        BlockState state = this.defaultBlockState().setValue(WATERLOGGED, wet(context.getLevel(), pos));
        for (Direction side : Direction.Plane.HORIZONTAL) state = state.setValue(CatwalkBlock.RAILS[side.ordinal()], context.getLevel().getBlockState(pos.relative(side)).is(this));
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        state = super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
        return direction.getAxis().isHorizontal() ? state.setValue(CatwalkBlock.RAILS[direction.ordinal()], neighbour.is(this)) : state;
    }

    /** Pointed at from the side it grows upwards, from above it grows ahead. */
    @Override
    public BlockPos next(BlockState state, BlockPos pos, BlockPlaceContext context) {
        return context.getClickedFace() == Direction.UP ? pos.relative(context.getHorizontalDirection()) : pos.above();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // easier to hit for whoever builds with it
        return ExtendingItem.building(context) ? Shapes.block() : FRAME;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context.isPlacement()) return Shapes.empty();
        // loose boxes and the like have no feet to tell above from below
        if (!(context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext body) || !(body.getEntity() instanceof LivingEntity)) return DECK;
        return context.isAbove(Shapes.block(), pos, true) && !context.isDescending() ? DECK : Shapes.empty();
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return true;
    }

    @Override
    public boolean isScaffolding(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(CatwalkBlock.RAILS[rotation.rotate(side).ordinal()], state.getValue(CatwalkBlock.RAILS[side.ordinal()]));
        return turned;
    }
}
