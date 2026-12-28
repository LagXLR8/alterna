package com.huwng.alterna.client.climb;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Blizzard;
import com.huwng.alterna.climb.ClimbServer;
import com.huwng.alterna.climb.ClimbState;
import com.huwng.alterna.climb.IceGrip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;

/** What climbers leave on the wall for a while: scars of the picks. And their ropes. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
final class ClimbTraces {
    private static final Identifier ROPE = Alterna.id("textures/entity/climbing_rope.png"), SCAR = Alterna.id("textures/entity/ice_scar.png");
    private static final int MOST = 90, LASTS = 1800;
    private static final double SEEN = 72.0;

    private record Scar(Level level, Vec3 at, Direction face, long until, int kind) {
    }

    private static final List<Scar> SCARS = new ArrayList<>();
    /** By climber and by which piece of their rope it is. */
    private static final Map<Long, RopeLine> ROPES = new HashMap<>();

    private ClimbTraces() {
    }

    static void scar(Level level, Vec3 at, Direction face) {
        SCARS.removeIf(old -> old.level == level && old.at.distanceToSqr(at) < 0.004);
        if (SCARS.size() >= MOST) SCARS.removeFirst();
        SCARS.add(new Scar(level, at, face, level.getGameTime() + LASTS, level.getRandom().nextInt(4)));
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            SCARS.clear();
            ROPES.clear();
            return;
        }
        if (!Minecraft.getInstance().isPaused()) ropes(level);
        if (level.getGameTime() % 20 != 0) return;
        SCARS.removeIf(scar -> scar.level != level || scar.until < level.getGameTime() || IceGrip.of(level.getBlockState(BlockPos.containing(scar.at.subtract(scar.face.getUnitVec3().scale(0.05))))) == null);
        // others leave them too
        for (Player player : level.players()) {
            if (player == Minecraft.getInstance().player) continue;
            ClimbState state = ClimbState.of(player);
            state.left().ifPresent(hold -> scar(level, hold.at(), hold.face()));
            state.right().ifPresent(hold -> scar(level, hold.at(), hold.face()));
        }
    }

    @SubscribeEvent
    static void onSubmit(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        Vec3 eye = mc.gameRenderer.getMainCamera().position();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector out = event.getSubmitNodeCollector();
        List<Scar> near = SCARS.stream().filter(scar -> scar.level == level && scar.at.closerThan(eye, 32.0)).toList();
        if (!near.isEmpty()) {
            int[] light = near.stream().mapToInt(scar -> LevelRenderer.getLightCoords(level, BlockPos.containing(scar.at.add(scar.face.getUnitVec3().scale(0.1))))).toArray();
            out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(SCAR), (last, to) -> {
                for (int i = 0; i < near.size(); i++) scar(last, to, near.get(i), eye, light[i]);
            });
        }
        for (Player player : level.players()) pieces(level, player, partial, (key, from, to, spare) -> {
            RopeLine rope = ROPES.get(key);
            if (rope != null) draw(level, out, pose, rope, from, to, partial, eye);
        });
    }

    private interface Piece {
        void accept(long key, Vec3 from, Vec3 to, double spare);
    }

    /** Every length of rope of this climber: from screw to screw, and on to the waist. */
    private static void pieces(ClientLevel level, Player player, float partial, Piece piece) {
        ClimbState state = ClimbState.of(player);
        if (!state.roped()) return;
        Vec3 from = null;
        long key = (long) player.getId() << 32;
        for (int id : state.anchors()) {
            Entity end = level.getEntity(id);
            // between two climbers it is drawn once
            if (end instanceof Player && end.getId() < player.getId() && state.anchors().size() == 1) continue;
            Vec3 at = ClimbServer.anchor(end, partial);
            if (at == null) continue;
            if (from != null) piece.accept(key | id, from, at, 0.25);
            from = at;
        }
        if (from == null) return;
        Vec3 waist = ClimbServer.anchor(player, partial);
        float yaw = player.getPreciseBodyRotation(partial) * ((float) Math.PI / 180.0F);
        waist = waist.add(-Math.sin(yaw) * 0.16, -0.08, Math.cos(yaw) * 0.16);
        float paid = player == Minecraft.getInstance().player ? Climber.paid() : state.paid();
        piece.accept(key, from, waist, Math.max(0.0, paid - from.distanceTo(waist)));
    }

    private static void ropes(ClientLevel level) {
        long now = level.getGameTime();
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        for (Player player : level.players()) pieces(level, player, 1.0F, (key, from, to, spare) -> {
            if (from.distanceToSqr(eye) > SEEN * SEEN && to.distanceToSqr(eye) > SEEN * SEEN) return;
            Vec3 wind = Vec3.ZERO;
            if (Blizzard.inside(level, BlockPos.containing(to))) wind = Blizzard.wind(now, 0.0F).scale(0.012 * ClimbWeather.storm(player) * (0.4 + Blizzard.gust(now, 0.0F)));
            RopeLine rope = ROPES.get(key);
            if (rope == null) ROPES.put(key, rope = new RopeLine(level, from, to, from.distanceTo(to) + spare));
            rope.tick(level, from, to, spare, wind);
            rope.seen = now;
        });
        ROPES.values().removeIf(rope -> rope.seen != now);
    }

    private static void scar(PoseStack.Pose last, VertexConsumer to, Scar scar, Vec3 eye, int light) {
        Vec3 n = scar.face.getUnitVec3(), up = scar.face.getAxis().isVertical() ? new Vec3(0.0, 0.0, 1.0) : new Vec3(0.0, 1.0, 0.0), right = up.cross(n);
        Vec3 at = scar.at.subtract(eye).add(n.scale(0.004 + 0.0004 * scar.kind));
        float u = scar.kind * 0.25F, half = 2.0F / 16.0F;
        for (int i = 0; i < 4; i++) {
            double x = i == 0 || i == 3 ? -half : half, y = i < 2 ? -half : half;
            Vec3 p = at.add(right.scale(x)).add(up.scale(y));
            to.addVertex(last, (float) p.x, (float) p.y, (float) p.z).setColor(-1).setUv(u + (x < 0.0 ? 0.0F : 0.25F), y < 0.0 ? 1.0F : 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(last, (float) n.x, (float) n.y, (float) n.z);
        }
    }

    /** Two crossed bands of rope along its beads. */
    private static void draw(ClientLevel level, SubmitNodeCollector out, PoseStack pose, RopeLine rope, Vec3 from, Vec3 to, float partial, Vec3 eye) {
        int parts = rope.beads() - 1;
        Vector3f[] line = new Vector3f[parts + 1];
        int[] light = new int[parts + 1];
        for (int i = 0; i <= parts; i++) {
            // the ends stay where they are tied, whatever the frame
            Vec3 at = i == 0 ? from : i == parts ? to : rope.bead(i, partial);
            light[i] = LevelRenderer.getLightCoords(level, BlockPos.containing(at.x, at.y + 0.03, at.z));
            line[i] = at.subtract(eye).toVector3f();
        }
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(ROPE), (last, buffer) -> {
            float half = 0.75F / 16.0F, v = 0.0F;
            Vector3f along = new Vector3f(), a = new Vector3f(), b = new Vector3f();
            for (int i = 0; i < parts; i++) {
                along.set(line[i + 1]).sub(line[i]);
                float step = along.length();
                if (step < 1.0E-4F) continue;
                along.div(step);
                a.set(along).cross(Math.abs(along.y) > 0.9F ? 1.0F : 0.0F, Math.abs(along.y) > 0.9F ? 0.0F : 1.0F, 0.0F).normalize(half);
                b.set(along).cross(a).normalize(half);
                for (Vector3f side : new Vector3f[] {a, b}) for (int back = 0; back < 2; back++) {
                    for (int k = 0; k < 4; k++) {
                        boolean end = k == 1 || k == 2, right = (k >= 2) ^ back == 1;
                        Vector3f p = line[end ? i + 1 : i];
                        float s = right ? 1.0F : -1.0F;
                        buffer.addVertex(last, p.x + side.x * s, p.y + side.y * s, p.z + side.z * s).setColor(-1).setUv(right ? 1.0F : 0.0F, v + (end ? step * 2.0F : 0.0F)).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(light[end ? i + 1 : i]).setNormal(last, 0.0F, 1.0F, 0.0F);
                    }
                }
                v += step * 2.0F;
            }
        });
    }
}
