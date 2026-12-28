package com.huwng.alterna.block;

import com.huwng.alterna.AlternaParticles;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A mineral chimney breathing hot gas: bubbles under water, steam where they reach the surface (or straight from
 * the mouth on dry ground). Every so often it blows harder. Looks only, the timing comes from the game time and position.
 */
public class HydrothermalVentBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<HydrothermalVentBlock> CODEC = simpleCodec(HydrothermalVentBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final int REACH = 20;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(3, 8, 3, 13, 15, 13));

    public HydrothermalVentBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends HydrothermalVentBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction dir, BlockPos nextPos, BlockState next, RandomSource random) {
        if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, level, ticks, pos, dir, nextPos, next, random);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** 0 while it simmers, up to 1 in the middle of an eruption (about 3 seconds out of 14). */
    public static float eruption(Level level, BlockPos pos) {
        long t = Math.floorMod(level.getGameTime() + pos.asLong() * 37L, 280L);
        return t < 64 ? (float) Math.sin(Math.PI * t / 64.0) : 0;
    }

    /** One tick of its plume; the client calls this for every vent it has seen nearby. */
    public static void breathe(Level level, BlockPos pos, RandomSource random) {
        float burst = eruption(level, pos);
        BlockPos.MutableBlockPos p = pos.mutable().move(Direction.UP);
        int up = 0;
        while (up < REACH && level.getFluidState(p).is(Fluids.WATER)) { p.move(Direction.UP); up++; }
        boolean open = !level.getBlockState(p).isSolidRender() && level.getFluidState(p).isEmpty();
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        if (up > 0) {
            for (int i = 0; i < 1 + (int) (burst * 5); i++) {
                level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x + spread(random, 0.25 + burst * 0.5), pos.getY() + 0.95 + random.nextDouble() * up * 0.6,
                        z + spread(random, 0.25 + burst * 0.5), 0, 0.06 + burst * 0.2, 0);
            }
            if (open && random.nextInt(burst > 0 ? 1 : 3) == 0) {
                level.addParticle(ParticleTypes.BUBBLE_POP, x + spread(random, 0.8), pos.getY() + up + 1.0, z + spread(random, 0.8), 0, 0.03, 0);
            }
        }
        if (open && random.nextFloat() < 0.22F + burst * 0.75F) {
            double top = up > 0 ? pos.getY() + up + 1.05 : pos.getY() + 1.0, wide = up > 0 ? 0.9 : 0.15;
            level.addParticle(AlternaParticles.STEAM.get(), x + spread(random, wide), top, z + spread(random, wide), 0, 0.045 + burst * 0.13, 0);
        }
        if (random.nextInt(burst > 0.5F ? 40 : 160) == 0) {
            level.playLocalSound(x, pos.getY() + up + 0.5, z, up > 0 ? SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT : SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, up > 0 ? 0.5F + burst * 0.4F : 0.12F, 0.6F + random.nextFloat() * 0.2F, false);
        }
    }

    private static double spread(RandomSource r, double wide) {
        return (r.nextDouble() - 0.5) * 2 * wide;
    }
}
