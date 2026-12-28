package com.huwng.alterna.client.site;

import com.huwng.alterna.client.flashlight.GlowLights;
import com.huwng.alterna.site.glow.GlowCubeEntity;
import com.huwng.alterna.site.glow.GlowCubeItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.joml.Vector3f;

/** What glows on the building site: the cubes, on the ground, dropped and in the hand, and the lasers. */
public final class SiteLights {
    /** Each colour as light: purer than the dye, or it would look washed out on a wall. */
    private static final int[] COLORS = {0xFFF6E6, 0xFF7A14, 0xF032DC, 0x32AEFF, 0xFFD020, 0x78FF1E, 0xFF78B4, 0x8CA0B4, 0xC8D4DC, 0x10F0E6, 0x9030FF, 0x2846FF, 0xC86420, 0x1EE63C, 0xFF2020, 0x5A32B4};
    private static final double SEEN_FROM = 80.0;

    private record Glow(Vec3 at, int color) {
    }

    private static final List<Glow> GLOWS = new ArrayList<>();

    private SiteLights() {
    }

    /** Called once a frame, before the lights are drawn. */
    public static void collect(ExtractLevelRenderStateEvent event) {
        ClientLevel level = event.getLevel();
        Camera camera = event.getCamera();
        Vec3 eye = camera.position();
        GLOWS.clear();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity.distanceToSqr(eye) > SEEN_FROM * SEEN_FROM) continue;
            float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(!level.tickRateManager().isEntityFrozen(entity));
            if (entity instanceof GlowCubeEntity cube) shine(cube.getId(), cube.getPosition(partial), cube.color().getId(), 3.4F, 9.0F, true);
            else if (entity instanceof ItemEntity item && item.getItem().getItem() instanceof GlowCubeItem cube) shine(item.getId(), item.getPosition(partial).add(0.0, 0.35, 0.0), cube.color.getId(), 2.0F, 8.0F, true);
            else if (entity instanceof LivingEntity living && !living.isSpectator()) {
                ItemStack held = living.getMainHandItem().getItem() instanceof GlowCubeItem ? living.getMainHandItem() : living.getOffhandItem();
                if (!(held.getItem() instanceof GlowCubeItem cube)) continue;
                boolean own = camera.entity() == living && !camera.isDetached();
                Vec3 look = living.getViewVector(partial), at = living.getEyePosition(partial).add(look.x * 0.6, look.y * 0.4 - 0.35, look.z * 0.6);
                shine(living.getId(), at, cube.color.getId(), 1.5F, 8.0F, !own);
            }
        }
        glow(camera);
        LaserBeams.trace(event);
        LaserBeams.glow(camera);
    }

    private static void shine(int id, Vec3 at, int color, float strength, float range, boolean halo) {
        GlowLights.add(id, at, COLORS[color], strength, range, true);
        if (halo) GLOWS.add(new Glow(at, COLORS[color]));
    }

    private static void glow(Camera camera) {
        Vec3 eye = camera.position();
        Vector3f right = new Vector3f(camera.leftVector()).negate(), up = new Vector3f(camera.upVector());
        for (Glow glow : GLOWS) {
            Vec3 at = glow.at.subtract(eye);
            float away = (float) at.length(), fade = Mth.clamp((float) (SEEN_FROM - away) / 20.0F, 0.0F, 1.0F) * Mth.clamp(away - 0.3F, 0.0F, 1.0F);
            if (fade <= 0.0F) continue;
            // towards the eye, so that the light spills over the cube itself
            at = at.scale(1.0 - Math.min(0.34 / away, 0.5));
            float x = (float) at.x, y = (float) at.y, z = (float) at.z;
            Halo.spot(x, y, z, new Vector3f(right).mul(0.5F), new Vector3f(up).mul(0.5F), glow.color, 0.55F * fade);
            Halo.spot(x, y, z, new Vector3f(right).mul(1.5F), new Vector3f(up).mul(1.5F), glow.color, 0.2F * fade);
        }
    }
}
