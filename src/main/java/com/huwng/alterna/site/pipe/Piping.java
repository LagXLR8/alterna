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
import com.huwng.alterna.site.block.WetBlock;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.material.FluidState;

/**
 * Pipes, valves and taps. All that hang together and are not cut off by a closed valve share what is in
 * them: as soon as one of them touches a source of water or lava, that comes out of every open tap.
 */
public abstract class Piping extends WetBlock {
    /** With straps up to the ceiling. */
    public static final BooleanProperty HUNG = BooleanProperty.create("hung");
    private static final int MOST = 4096;

    protected Piping(Properties properties) {
        super(properties);
    }

    /** Whether a pipe on that side can be joined on. */
    protected abstract boolean joins(BlockState state, Direction side);

    /** Whether anything gets through. */
    protected boolean passes(BlockState state) {
        return true;
    }

    /** Whether there is a ceiling right above it. */
    protected static boolean ceiling(LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return !(above.getBlock() instanceof Piping) && above.isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    protected static boolean joined(BlockGetter level, BlockPos pos, Direction side) {
        BlockState there = level.getBlockState(pos.relative(side));
        return there.getBlock() instanceof Piping piping && piping.joins(there, side.getOpposite());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !oldState.is(this)) refresh(server, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        for (Direction side : Direction.values()) if (joined(level, pos, side)) refresh(level, pos.relative(side));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        // something beside it has changed: there may be a source now, or none any more
        if (!level.isClientSide() && !(neighbour.getBlock() instanceof Piping)) ticks.scheduleTick(pos, this, 4);
        return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbour, random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        refresh(level, pos);
    }

    private static PipeFlow source(FluidState fluid) {
        return fluid.isSource() ? PipeFlow.of(fluid.getType()) : PipeFlow.NONE;
    }

    /** Finds out what is in all the pipes that hang together with this one, and tells their taps. */
    static void refresh(ServerLevel level, BlockPos start) {
        BlockState first = level.getBlockState(start);
        if (!(first.getBlock() instanceof Piping)) return;
        if (!((Piping) first.getBlock()).passes(first)) {
            // a closed valve: both sides for themselves
            for (Direction side : Direction.values()) {
                if (((Piping) first.getBlock()).joins(first, side) && joined(level, start, side)) fill(level, start.relative(side));
            }
            return;
        }
        fill(level, start);
    }

    private static void fill(ServerLevel level, BlockPos start) {
        LongOpenHashSet seen = new LongOpenHashSet();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        List<BlockPos> taps = new ArrayList<>();
        PipeFlow in = PipeFlow.NONE;
        open.add(start.immutable());
        seen.add(start.asLong());
        while (!open.isEmpty() && seen.size() < MOST) {
            BlockPos pos = open.poll();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof Piping piping) || !piping.passes(state)) continue;
            if (state.getBlock() instanceof PipeTapBlock) taps.add(pos);
            if (in == PipeFlow.NONE) in = source(state.getFluidState());
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                if (!level.isLoaded(beside)) continue;
                BlockState there = level.getBlockState(beside);
                if (there.getBlock() instanceof Piping other) {
                    if (piping.joins(state, side) && other.joins(there, side.getOpposite()) && seen.add(beside.asLong())) open.add(beside);
                } else if (in == PipeFlow.NONE && !(state.getBlock() instanceof PipeTapBlock)) in = source(there.getFluidState());
            }
        }
        for (BlockPos tap : taps) PipeTapBlock.run(level, tap, in);
    }
}
