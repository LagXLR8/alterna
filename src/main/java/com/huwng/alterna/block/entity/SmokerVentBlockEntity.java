package com.huwng.alterna.block.entity;

import com.huwng.alterna.AlternaParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds no data; lets a smoker vent smoke steadily for everyone near enough to see it. */
public class SmokerVentBlockEntity extends BlockEntity {
    public SmokerVentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMOKER_VENT.get(), pos, state);
    }

    /** Client only. */
    public static void smoke(Level level, BlockPos pos, BlockState state, SmokerVentBlockEntity vent) {
        RandomSource random = level.getRandom();
        if (random.nextInt(3) != 0 || level.getBlockState(pos.above()).isSolidRender()) return;
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        Player near = level.getNearestPlayer(x, pos.getY() + 8, z, 44, null);
        // there are many of them: the further ones send up less
        if (near == null || random.nextFloat() > 1.25F - near.distanceToSqr(x, pos.getY() + 8, z) / (44.0F * 44.0F)) return;
        level.addAlwaysVisibleParticle(AlternaParticles.SMOKER_SMOKE.get(), true, x + (random.nextDouble() - 0.5) * 0.7, pos.getY() + 1.1, z + (random.nextDouble() - 0.5) * 0.7,
                (random.nextDouble() - 0.5) * 0.03, 0.17 + random.nextDouble() * 0.07, (random.nextDouble() - 0.5) * 0.03);
    }
}
