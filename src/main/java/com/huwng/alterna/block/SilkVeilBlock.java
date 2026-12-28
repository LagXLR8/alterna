package com.huwng.alterna.block;

import com.huwng.alterna.entity.spider.SilkSpider;
import com.huwng.alterna.entity.spider.SilkbackEntity;
import com.mojang.serialization.MapCodec;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Spider silk spread over any face of a block, from a few threads to a thick sheet. A Silkback feels whoever walks on it. */
public class SilkVeilBlock extends MultifaceBlock {
    public static final MapCodec<SilkVeilBlock> CODEC = simpleCodec(SilkVeilBlock::new);
    public static final IntegerProperty THICKNESS = IntegerProperty.create("thickness", 1, 3);

    public SilkVeilBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState().setValue(THICKNESS, 1));
    }

    @Override
    protected MapCodec<? extends MultifaceBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(THICKNESS);
    }

    /** Sneaking with more silk in hand spins it thicker. */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return context.isSecondaryUseActive() && context.getItemInHand().is(this.asItem()) ? state.getValue(THICKNESS) < 3 : super.canBeReplaced(state, context);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState old = context.getLevel().getBlockState(context.getClickedPos());
        if (old.is(this) && context.isSecondaryUseActive() && old.getValue(THICKNESS) < 3) return old.setValue(THICKNESS, old.getValue(THICKNESS) + 1);
        return super.getStateForPlacement(context);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!(entity instanceof LivingEntity walker) || entity instanceof SilkSpider) return;
        // only what lies underfoot holds anyone back
        if (hasFace(state, Direction.DOWN) && entity.onGround()) {
            double k = 1.0 - 0.1 * state.getValue(THICKNESS);
            Vec3 v = entity.getDeltaMovement();
            entity.setDeltaMovement(v.x * k, v.y, v.z * k);
        }
        if (level instanceof ServerLevel server && walker instanceof Player p && !p.isCreative() && !p.isSpectator() && !p.isSteppingCarefully() && (level.getGameTime() + p.getId()) % 10 == 0
                && p.getKnownMovement().horizontalDistanceSqr() > 0.0004) SilkbackEntity.feel(server, p);
    }

    /** Spreads silk over whatever solid faces this open spot has. */
    public static void cover(LevelAccessor level, BlockPos pos, RandomSource random) {
        BlockState now = level.getBlockState(pos), veil = ModBlocks.SILK_VEIL.get().defaultBlockState();
        if (now.is(veil.getBlock())) {
            if (now.getValue(THICKNESS) < 3) level.setBlock(pos, now.setValue(THICKNESS, now.getValue(THICKNESS) + 1), Block.UPDATE_ALL);
            return;
        }
        if (!now.isAir()) return;
        BlockState s = over(level, pos, List.of(Direction.values()));
        if (s != null) level.setBlock(pos.immutable(), s.setValue(THICKNESS, 1 + random.nextInt(2)), Block.UPDATE_ALL);
    }

    /** The veil that fits into this open spot, touching only these sides; null when none of them is solid. */
    public static @Nullable BlockState over(LevelAccessor level, BlockPos pos, Collection<Direction> sides) {
        BlockState s = ModBlocks.SILK_VEIL.get().defaultBlockState();
        boolean any = false;
        for (Direction d : sides) {
            BlockPos beside = pos.relative(d);
            BlockState b = level.getBlockState(beside);
            if (b.is(ModBlocks.SPIDER_COCOON.get()) || !canAttachTo(level, d, beside, b)) continue;
            s = s.setValue(getFaceProperty(d), true);
            any = true;
        }
        return any ? s : null;
    }
}
