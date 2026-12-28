package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.worldgen.sea.SeaZone;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** What hangs in the water of the caves: the mist on the floor of the Leviathan Grave, and sparks over the lava. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class SeaAmbience {
    private static final RandomSource RANDOM = RandomSource.create();
    private static final double MIST_REACH = 34.0, EMBER_REACH = 26.0;
    private static final int MIST_PER_TICK = 9, EMBERS_PER_TICK = 4;

    private SeaAmbience() {}

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AlternaParticles.GRAVE_MIST.get(), GraveMistParticle.Provider::new);
        event.registerSpriteSet(AlternaParticles.EMBER.get(), EmberParticle.Provider::new);
    }

    private static SeaZone zone(ClientLevel level, BlockPos pos) {
        return SeaZone.of(level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused() || level.dimension() != Level.OVERWORLD) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (cam.y > -640.0) return;
        SeaZone here = zone(level, BlockPos.containing(cam));
        int share = switch (mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 2;
            default -> 4;
        };
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        if (here == SeaZone.LEVIATHAN_GRAVE) {
            for (int i = 0; i < MIST_PER_TICK; i++) {
                if (share > 1 && RANDOM.nextInt(share) != 0) continue;
                double turn = RANDOM.nextDouble() * Math.PI * 2.0, far = MIST_REACH * Math.sqrt(RANDOM.nextDouble());
                double x = cam.x + Math.cos(turn) * far, z = cam.z + Math.sin(turn) * far;
                int y = (int) Math.floor(cam.y) + 6, low = y - 46;
                p.set(x, y, z);
                while (y > low && !isWater(level, p.setY(y))) y--;
                while (y > low && isWater(level, p.setY(y))) y--;
                if (y == low || !level.getBlockState(p).isFaceSturdy(level, p, net.minecraft.core.Direction.UP) || zone(level, p.setY(y + 1)) != SeaZone.LEVIATHAN_GRAVE || nearBones(level, (int) Math.floor(x), y, (int) Math.floor(z))) continue;
                level.addParticle(AlternaParticles.GRAVE_MIST.get(), true, false, x, y + 1.25 + RANDOM.nextDouble() * RANDOM.nextDouble() * 1.7, z, 0.0, 0.0, 0.0);
            }
        } else if (here == SeaZone.EMBER_RIFT) {
            for (int i = 0; i < EMBERS_PER_TICK; i++) {
                if (share > 1 && RANDOM.nextInt(share) != 0) continue;
                double x = cam.x + spread(), y = cam.y + spread(), z = cam.z + spread();
                if (isWater(level, p.set(x, y, z))) level.addParticle(AlternaParticles.EMBER.get(), x, y, z, 0.0, 0.02 + RANDOM.nextDouble() * 0.04, 0.0);
            }
        }
    }

    /** The sheets of mist are several blocks wide; any that would cut through the skeleton is left out. */
    private static boolean nearBones(ClientLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -6; dx <= 6; dx += 2) for (int dz = -6; dz <= 6; dz += 2) {
            if (dx * dx + dz * dz > 40) continue;
            for (int dy = 0; dy <= 4; dy++) if (level.getBlockState(p.set(x + dx, y + dy, z + dz)).is(net.minecraft.world.level.block.Blocks.BONE_BLOCK)) return true;
        }
        return false;
    }

    private static double spread() {
        return (RANDOM.nextDouble() - 0.5) * 2.0 * EMBER_REACH;
    }

    /** Water, or something growing in it. */
    private static boolean isWater(ClientLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(level, pos).isEmpty();
    }
}
