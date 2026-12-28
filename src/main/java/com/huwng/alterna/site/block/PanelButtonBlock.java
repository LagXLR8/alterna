package com.huwng.alterna.site.block;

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
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.gameevent.GameEvent;

/** Buttons for doors and machines, on any side of a block. */
public class PanelButtonBlock extends FaceAttachedHorizontalDirectionalBlock {
    /** What a press does. */
    public enum Kind {
        /** On for a moment. */
        PULSE(10, 6, 2.5),
        /** Stays in until it is pressed again. */
        LATCH(8, 8, 5.0),
        /** Two buttons: the upper one switches on, the lower one off. */
        PAIR(8, 14, 3.0);

        final double width, length, height;

        Kind(double width, double length, double height) {
            this.width = width;
            this.length = length;
            this.height = height;
        }
    }

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final int PULSE_TICKS = 30;
    public final Kind kind;

    public PanelButtonBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends FaceAttachedHorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new PanelButtonBlock(this.kind, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FACE, POWERED);
    }

    /** Where the upper edge of it points. */
    private static Direction top(BlockState state) {
        return state.getValue(FACE) == AttachFace.WALL ? Direction.UP : state.getValue(FACING).getOpposite();
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        AttachFace face = side == Direction.UP ? AttachFace.FLOOR : side == Direction.DOWN ? AttachFace.CEILING : AttachFace.WALL;
        BlockState state = this.defaultBlockState().setValue(FACE, face).setValue(FACING, face == AttachFace.WALL ? side : context.getHorizontalDirection().getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : super.getStateForPlacement(context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double x = this.kind.width / 2.0, y = this.kind.length / 2.0;
        return Turns.box(getConnectedDirection(state), top(state), 8.0 - x, 8.0 - y, 16.0 - this.kind.height, 8.0 + x, 8.0 + y, 16.0);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        boolean on = switch (this.kind) {
            case PULSE -> true;
            case LATCH -> !state.getValue(POWERED);
            case PAIR -> hit.getLocation().subtract(Vec3.atCenterOf(pos)).dot(top(state).getUnitVec3()) > 0.0;
        };
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        level.playSound(null, pos, SiteSounds.BUTTON.get(), SoundSource.BLOCKS, 0.6F, this.kind == Kind.LATCH ? on ? 0.75F : 0.85F : on ? 1.05F : 0.95F);
        if (on != state.getValue(POWERED)) {
            this.set(state, level, pos, on);
            level.gameEvent(player, on ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE, pos);
        }
        if (this.kind == Kind.PULSE) level.scheduleTick(pos, this, PULSE_TICKS);
        return InteractionResult.SUCCESS;
    }

    private void set(BlockState state, Level level, BlockPos pos, boolean on) {
        level.setBlock(pos, state.setValue(POWERED, on), Block.UPDATE_ALL);
        this.tellNeighbours(state, level, pos);
    }

    private void tellNeighbours(BlockState state, Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, this);
        level.updateNeighborsAt(pos.relative(getConnectedDirection(state).getOpposite()), this);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.kind != Kind.PULSE || !state.getValue(POWERED)) return;
        this.set(state, level, pos, false);
        level.playSound(null, pos, SiteSounds.BUTTON.get(), SoundSource.BLOCKS, 0.35F, 0.9F);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!movedByPiston && state.getValue(POWERED)) this.tellNeighbours(state, level, pos);
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) && getConnectedDirection(state) == direction ? 15 : 0;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }
}
