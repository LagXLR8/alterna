package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Blizzard;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** Everything that walks over snow leaves prints in it. Falling snow fills them again, the storm within half a minute. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class SnowPrints {
    private static final Identifier TEXTURE = Alterna.id("textures/entity/snow_prints.png");
    /** How many there are at most, how long they last in ticks, and from how far they are seen. */
    private static final int MOST = 1400;
    private static final float LASTS = 4800.0F;
    private static final double SEEN = 40.0;

    private static final class Print {
        final Vec3 at;
        final BlockPos on;
        final float yaw, half;
        final boolean boot, left;
        float age;

        Print(Vec3 at, BlockPos on, float yaw, float half, boolean boot, boolean left) {
            this.at = at;
            this.on = on;
            this.yaw = yaw;
            this.half = half;
            this.boot = boot;
            this.left = left;
        }
    }

    private static final class Walker {
        Vec3 last;
        double way;
        boolean left;
        long seen;
    }

    private static final ArrayDeque<Print> PRINTS = new ArrayDeque<>();
    private static final Int2ObjectMap<Walker> WALKERS = new Int2ObjectOpenHashMap<>();
    private static ClientLevel level;

    private SnowPrints() {
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            PRINTS.clear();
            WALKERS.clear();
        }
        if (level == null || mc.isPaused()) return;
        long now = level.getGameTime();
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && !(entity instanceof ArmorStand) && !entity.isSpectator() && entity.distanceToSqr(eye) < SEEN * SEEN) walk(living, now);
        }
        if (now % 20 != 0) return;
        WALKERS.values().removeIf(walker -> now - walker.seen > 40);
        PRINTS.removeIf(print -> {
            print.age += 20.0F * filling(print.on.above());
            return print.age > LASTS || Double.isNaN(top(print.on)) || Math.abs(top(print.on) - print.at.y) > 0.01;
        });
    }

    /** How many times faster than in calm weather a print fills up. */
    private static float filling(BlockPos pos) {
        if (Blizzard.inside(level, pos)) return Blizzard.roofed(level, pos) ? 1.0F : 1.0F + 11.0F * Blizzard.strength(pos.getY(), level.getGameTime());
        return level.isRainingAt(pos) || level.isRaining() && level.canSeeSky(pos) ? 4.0F : 1.0F;
    }

    private static void walk(LivingEntity who, long now) {
        Walker walker = WALKERS.get(who.getId());
        Vec3 at = who.position();
        if (walker == null) {
            WALKERS.put(who.getId(), walker = new Walker());
            walker.last = at;
        }
        walker.seen = now;
        double x = at.x - walker.last.x, z = at.z - walker.last.z, step = Math.sqrt(x * x + z * z);
        walker.last = at;
        if (!who.onGround() || step < 0.004 || step > 2.0) return;
        float wide = who.getBbWidth();
        boolean boot = who instanceof Player || who.getBbHeight() > wide * 2.2F;
        // longer strides when running
        double stride = Mth.clamp((boot ? 0.62 : 0.42) * (0.55 + wide * 0.75) * (1.0 + step), 0.25, 3.0);
        walker.way += step;
        if (walker.way < stride) return;
        walker.way = 0.0;
        walker.left = !walker.left;
        double aside = (walker.left ? 1.0 : -1.0) * wide * (boot ? 0.21 : 0.32);
        double px = at.x + z / step * aside, pz = at.z - x / step * aside;
        BlockPos on = BlockPos.containing(px, at.y + 0.2, pz);
        double top = top(on);
        if (Double.isNaN(top)) top = top(on = on.below());
        if (Double.isNaN(top) || Math.abs(top - at.y) > 0.3) return;
        float half = Mth.clamp(wide / 0.6F, 0.5F, 4.0F) * (boot ? 4.0F : 3.0F) / 16.0F;
        // it has to lie on the snow all round
        double edge = half * 0.62;
        for (int i = 0; i < 4; i++) {
            BlockPos corner = BlockPos.containing(px + ((i & 1) == 0 ? -edge : edge), on.getY() + 0.5, pz + ((i & 2) == 0 ? -edge : edge));
            if (!corner.equals(on) && !(Math.abs(top(corner) - top) < 0.01)) return;
        }
        if (PRINTS.size() >= MOST) PRINTS.removeFirst();
        PRINTS.add(new Print(new Vec3(px, top, pz), on, (float) Math.atan2(x, z), half, boot, walker.left));
    }

    /** How high the snow lies in this block, or NaN where there is none to step on. */
    private static double top(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.SNOW) || level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN)) return Double.NaN;
        VoxelShape shape = state.getShape(level, pos);
        return shape.isEmpty() ? Double.NaN : pos.getY() + shape.max(Direction.Axis.Y);
    }

    @SubscribeEvent
    static void onSubmit(SubmitCustomGeometryEvent event) {
        if (PRINTS.isEmpty() || level == null) return;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        List<Print> near = PRINTS.stream().filter(print -> print.at.distanceToSqr(eye) < SEEN * SEEN && print.at.y < eye.y).toList();
        if (near.isEmpty()) return;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.entityTranslucent(TEXTURE), (last, to) -> {
            int layer = 0;
            for (Print print : near) {
                Vec3 at = print.at.subtract(eye);
                float strength = Math.min(1.0F, (LASTS - print.age) / (LASTS * 0.5F)) * (float) Mth.clamp((SEEN - at.length()) / 8.0, 0.0, 1.0);
                int color = Mth.clamp((int) (strength * 255.0F), 0, 255) << 24 | 0xFFFFFF, light = LevelRenderer.getLightCoords(level, print.on.above());
                float sin = Mth.sin(print.yaw) * print.half, cos = Mth.cos(print.yaw) * print.half, u = print.boot ? 0.0F : 0.5F;
                // two that overlap must not flicker
                float x = (float) at.x, y = (float) at.y + 0.004F + (layer++ % 8) * 0.0007F + (float) at.length() * 0.0003F, z = (float) at.z;
                for (int i = 0; i < 4; i++) {
                    float side = i == 0 || i == 3 ? -1.0F : 1.0F, ahead = i < 2 ? -1.0F : 1.0F;
                    to.addVertex(last, x + cos * side + sin * ahead, y, z - sin * side + cos * ahead).setColor(color)
                            .setUv(u + (side < 0.0F ^ print.left ? 0.0F : 0.5F), ahead > 0.0F ? 0.0F : 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(last, 0.0F, 1.0F, 0.0F);
                }
            }
        });
    }
}
