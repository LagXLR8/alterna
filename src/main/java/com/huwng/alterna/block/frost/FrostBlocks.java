package com.huwng.alterna.block.frost;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** The blocks of the Frostlace Shelf that do more than stand there. */
public final class FrostBlocks {
    private FrostBlocks() {}

    /** Small plants of the ice gardens. They stand on anything solid. */
    public static class Plant extends VegetationBlock {
        public static final MapCodec<Plant> CODEC = simpleCodec(p -> new Plant(14, 13, p));
        private final VoxelShape shape;

        public Plant(int wide, int tall, BlockBehaviour.Properties properties) {
            super(properties);
            this.shape = Block.column(wide, 0, tall);
        }

        @Override
        protected MapCodec<? extends VegetationBlock> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape.move(state.getOffset(pos));
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP);
        }
    }

    /** Lies on still water: the lace of ice, which carries people, and the drifting flower, which does not. */
    public static class Afloat extends LilyPadBlock {
        private static final VoxelShape SHAPE = Block.column(16, 0, 1);

        public Afloat(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** Ice lace on the water. Whoever stands on one spot for too long breaks through; left alone it freezes over again. */
    public static class Lace extends Afloat {
        public static final IntegerProperty CRACKS = IntegerProperty.create("cracks", 0, 3);
        /** Ticks from one stage to the next under a weight, and back again without one. */
        private static final int GIVES = 20, MENDS = 60;

        public Lace(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(CRACKS, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(CRACKS);
        }

        /** Not stepOn: that looks a little below the feet and finds the water under so thin a sheet. */
        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
            if (level instanceof ServerLevel server && heavy(entity) && !server.getBlockTicks().hasScheduledTick(pos, this)) server.scheduleTick(pos, this, GIVES);
            super.entityInside(state, level, pos, entity, effects, precise);
        }

        private static boolean heavy(Entity entity) {
            return entity instanceof LivingEntity && !entity.isSpectator() && entity.getBbWidth() * entity.getBbHeight() > 0.35F;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            int cracks = state.getValue(CRACKS);
            boolean loaded = !level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(-0.05, 0, -0.05), Lace::heavy).isEmpty();
            if (!loaded) {
                if (cracks == 0) return;
                level.setBlock(pos, state.setValue(CRACKS, cracks - 1), 2);
                level.scheduleTick(pos, this, MENDS);
            } else if (cracks < 3) {
                level.setBlock(pos, state.setValue(CRACKS, cracks + 1), 2);
                level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.7F, 0.7F + 0.15F * cracks);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.12, pos.getZ() + 0.5, 5, 0.3, 0.02, 0.3, 0.02);
                level.scheduleTick(pos, this, GIVES);
            } else {
                // takes its weakened neighbours along
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1)))
                    if (near.equals(pos) || level.getBlockState(near).is(this) && (level.getBlockState(near).getValue(CRACKS) > 0 || random.nextInt(3) == 0)) level.destroyBlock(near, false);
            }
        }
    }

    /** A cluster of snow bubbles. Bursts when something runs or falls into it. */
    public static class Foam extends Plant {
        public Foam(BlockBehaviour.Properties properties) {
            super(14, 9, properties);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
            if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity) || entity.isShiftKeyDown()) return;
            if (entity.getDeltaMovement().horizontalDistanceSqr() < 0.002 && entity.getDeltaMovement().y > -0.2 && entity.xOld == entity.getX() && entity.zOld == entity.getZ()) return;
            server.destroyBlock(pos, false, entity);
            server.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 10, 0.25, 0.2, 0.25, 0.03);
        }
    }

    /** Icicles hang from a ceiling or from each other. PART: 0 at the ceiling, 1 between, 2 the tip, 3 a tip right at the ceiling. */
    public static class Icicle extends Block implements Fallable {
        public static final MapCodec<Icicle> CODEC = simpleCodec(Icicle::new);
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
        private static final VoxelShape[] SHAPES = {Block.column(10, 0, 16), Block.column(7, 0, 16), Block.column(5, 3, 16), Block.column(9, 4, 16)};

        public Icicle(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(PART, 3));
        }

        public BlockState part(int index, int length) {
            return defaultBlockState().setValue(PART, length == 1 ? 3 : index == length - 1 ? 2 : index == 0 ? 0 : 1);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PART);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES[state.getValue(PART)];
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockPos up = pos.above();
            BlockState above = level.getBlockState(up);
            return above.is(this) || above.isFaceSturdy(level, up, Direction.DOWN);
        }

        private BlockState fitted(LevelReader level, BlockPos pos) {
            boolean top = !level.getBlockState(pos.above()).is(this), last = !level.getBlockState(pos.below()).is(this);
            return defaultBlockState().setValue(PART, top ? last ? 3 : 0 : last ? 2 : 1);
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState s = fitted(context.getLevel(), context.getClickedPos());
            return s.canSurvive(context.getLevel(), context.getClickedPos()) ? s : null;
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
            if (side.getAxis().isHorizontal()) return state;
            if (!canSurvive(state, level, pos)) {
                ticks.scheduleTick(pos, this, 2);
                return state;
            }
            return fitted(level, pos);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!canSurvive(state, level, pos)) drop(level, pos);
        }

        /** Lets this piece and everything below it fall. */
        private void drop(ServerLevel level, BlockPos from) {
            BlockPos.MutableBlockPos p = from.mutable();
            int length = 0;
            while (level.getBlockState(p).is(this)) {
                length++;
                p.move(Direction.DOWN);
            }
            for (int i = length - 1; i >= 0; i--) {
                BlockPos at = from.below(i);
                FallingBlockEntity piece = FallingBlockEntity.fall(level, at, level.getBlockState(at));
                piece.setHurtsEntities(0.6F + 0.5F * length, 16);
                piece.disableDrop();
            }
        }

        /** Shots and heavy steps right on top of it shake it loose. */
        @Override
        protected void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
            if (level instanceof ServerLevel server && projectile.getDeltaMovement().length() > 0.5) drop(server, hit.getBlockPos());
        }

        @Override
        public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity entity) {
            shatter(level, pos);
        }

        @Override
        public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaced, FallingBlockEntity entity) {
            level.setBlock(pos, replaced, 3);
            shatter(level, pos);
        }

        private void shatter(Level level, BlockPos pos) {
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.7F, 1.3F);
            if (level instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, defaultBlockState()), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 14, 0.25, 0.15, 0.25, 0.05);
        }
    }

    /** A flat plate of cold-water coral growing out of a wall. FACING points away from the wall. */
    public static class CoralShelf extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
        public static final MapCodec<CoralShelf> CODEC = simpleCodec(CoralShelf::new);
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Block.box(1, 5, 3, 15, 10, 16));

        public CoralShelf(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, WATERLOGGED);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPES.get(state.getValue(FACING));
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            Direction out = state.getValue(FACING);
            BlockPos wall = pos.relative(out.getOpposite());
            return level.getBlockState(wall).isFaceSturdy(level, wall, out);
        }

        @Override
        public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
            for (Direction d : context.getNearestLookingDirections()) {
                if (d.getAxis().isVertical()) continue;
                BlockState s = defaultBlockState().setValue(FACING, d.getOpposite()).setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
                if (s.canSurvive(context.getLevel(), context.getClickedPos())) return s;
            }
            return null;
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos beside, BlockState other, RandomSource random) {
            if (state.getValue(WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            if (side == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)) return (state.getValue(WATERLOGGED) ? Blocks.WATER : Blocks.AIR).defaultBlockState();
            return super.updateShape(state, level, ticks, pos, side, beside, other, random);
        }
    }

    /** Rime Root: grows on farmland like any crop, and on mossy ice, where others would freeze. */
    public static class RimeRoot extends BeetrootBlock {
        public RimeRoot(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        protected net.minecraft.world.level.ItemLike getBaseSeedId() {
            return ModFrost.RIME_ROOT_SEEDS.get();
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(ModFrost.MOSSY_ICE.get()) || super.mayPlaceOn(state, level, pos);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.getBlockState(pos.below()).is(ModFrost.MOSSY_ICE.get())) {
                super.randomTick(state, level, pos, random);
                return;
            }
            // mossy ice is never tilled or watered, so the usual sum of the ground around it would come out near nothing
            int age = getAge(state);
            if (age < getMaxAge() && level.getRawBrightness(pos, 0) >= 9 && random.nextInt(7) == 0) level.setBlock(pos, getStateForAge(age + 1), 2);
        }
    }
}
