package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.Config;
import com.huwng.alterna.worldgen.FungiteBay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * Marine snow: pale flakes that sink through the rift sea far down, from {@link #FROM} on. A fixed number of them
 * lives in a box around the diver and comes back in on the far side when it is left behind, so the
 * water is evenly filled however fast one swims. The box shrinks with the diver's sight, which is
 * what makes the snow thicker the deeper one goes.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class MarineSnow {
    /** The first few flakes show below this height, all of them this many blocks further down. */
    private static final float FROM = -420.0F, UNTIL_ALL = 70.0F;
    /** How many flakes there are once all of them show. */
    private static final int COUNT = 1600;
    /** Half the width of the box they live in, where they begin and far down. */
    private static final float REACH_SHALLOW = 15.0F, REACH_DEEP = 9.5F;
    /** Depth over which most of the way from one to the other is gone. */
    private static final float FALLOFF = 45.0F;
    /** Most flakes that may appear in one tick. */
    private static final int ADDED_PER_TICK = 40;

    private static final RandomSource RANDOM = RandomSource.create();
    private static SpriteSet sprites;
    private static ClientLevel seen;
    private static Vec3 last = Vec3.ZERO;
    private static int alive, added, surplus;

    // What every flake looks at once a tick.
    static boolean snowing;
    private static boolean noSpecks;
    static float reach = REACH_SHALLOW;
    /** The slow current they all drift with. */
    static double currentX, currentZ;
    /** The way the diver went during this tick. */
    static Vec3 wake = Vec3.ZERO;

    private MarineSnow() {
    }

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AlternaParticles.MARINE_SNOW.get(), set -> {
            sprites = set;
            return (options, level, x, y, z, xd, yd, zd, random) -> new MarineSnowParticle(level, x, y, z, set.get(random));
        });
    }

    /** Whether the game's own specks in the water stay away, as in all of the sea outside the bay. */
    public static boolean replacesSpecks() {
        return noSpecks;
    }

    /** Which share of the flakes shows at this height, 0..1. */
    static float share(double y) {
        float t = Mth.clamp((FROM - (float) y) / UNTIL_ALL, 0.0F, 1.0F);
        return t * (2.0F - t);
    }

    /**
     * Called by each flake every tick, to know how many there are: the game may clear them at any
     * time. False when there are too many and this one has to go.
     */
    static boolean stays() {
        if (surplus > 0) {
            surplus--;
            return false;
        }
        alive++;
        return true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || sprites == null) {
            snowing = noSpecks = false;
            return;
        }
        if (mc.isPaused() || !level.tickRateManager().runsNormally()) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        if (level != seen) {
            seen = level;
            last = cam;
            alive = added = surplus = 0;
        }
        Vec3 step = cam.subtract(last);
        wake = step.lengthSqr() < 4.0 ? step : Vec3.ZERO;
        last = cam;
        int there = alive + added; // the ones added last tick have not had a tick of their own yet
        alive = added = surplus = 0;

        double share = switch (mc.options.particles().get()) {
            case ALL -> 1.0;
            case DECREASED -> 0.5;
            case MINIMAL -> 0.15;
        };
        noSpecks = Config.MARINE_SNOW.get() && RiftSea.cameraInside() && !RiftSea.inBay(level, BlockPos.containing(cam));
        snowing = noSpecks && cam.y < FROM + REACH_SHALLOW;
        if (!snowing) return;

        float deep = 1.0F - (float) Math.exp(-Math.max(0.0, FROM - cam.y) / FALLOFF);
        reach = Mth.lerp(deep, REACH_SHALLOW, REACH_DEEP);
        double time = level.getGameTime();
        currentX = 0.006 * Math.sin(time * 0.0021) + 0.003 * Math.sin(time * 0.0083);
        currentZ = 0.006 * Math.cos(time * 0.0017) + 0.003 * Math.sin(time * 0.0071 + 2.0);

        int wanted = (int) (COUNT * share * (RiftSea.inHeat() ? 0.12 : 1.0));
        added = Mth.clamp(wanted - there, 0, ADDED_PER_TICK);
        surplus = Mth.clamp(there - wanted, 0, ADDED_PER_TICK);
        for (int i = 0; i < added; i++) {
            mc.particleEngine.add(new MarineSnowParticle(level, cam.x + spread(), cam.y + spread(), cam.z + spread(), sprites.get(RANDOM)));
        }
    }

    /** Anywhere in the box, along one axis. */
    static double spread() {
        return (RANDOM.nextDouble() * 2.0 - 1.0) * reach;
    }

    /** Whether snow falls through this block: open water of the rift sea outside the Fungite Bay. */
    static boolean fallsAt(ClientLevel level, BlockPos pos) {
        return pos.getY() <= FungiteBay.WATER_Y && level.getFluidState(pos).isSource() && !RiftSea.inBay(level, pos);
    }
}
