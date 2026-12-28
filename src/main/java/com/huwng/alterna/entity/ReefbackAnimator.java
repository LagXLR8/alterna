package com.huwng.alterna.entity;

import com.huwng.alterna.client.render.state.ReefbackRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Client-only: turns the Reefback's state, procedural legs and attack events into the pose numbers
 * its model needs, and resolves the block models of the nodes growing on its back.
 */
public final class ReefbackAnimator {
    private ReefbackAnimator() {}

    public static void extract(ReefbackEntity r, ReefbackRenderState state, float partial, BlockModelResolver resolver, BlockDisplayContext context) {
        double px = state.x, py = state.y, pz = state.z;
        float yaw = state.bodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
        float s = 16.0F / ReefbackEntity.SCALE;

        ReefbackLegs legs = r.legs();
        state.legsActive = legs != null && legs.ready();
        if (legs != null && state.legsActive) {
            for (int i = 0; i < 4; i++) {
                Vec3 f = legs.foot(i, partial);
                double dx = f.x - px, dy = f.y - py, dz = f.z - pz;
                state.footX[i] = (float) (-(dx * rx + dz * rz) * s);
                state.footY[i] = (float) (24.0 - dy * s);
                state.footZ[i] = (float) (-(dx * fx + dz * fz) * s);
            }
            state.bodyPitch = Mth.lerp(partial, legs.pitchO, legs.pitch);
            state.bodyRoll = Mth.lerp(partial, legs.rollO, legs.roll);
            state.bodyDrop = -Mth.lerp(partial, legs.dropO, legs.drop) * s;
            state.stepBob = Mth.lerp(partial, legs.bobO, legs.bob) * s * 0.35F;
            state.stepSway = Mth.lerp(partial, legs.swayO, legs.sway);
        }
        state.sleep = Mth.clamp(Mth.lerp(partial, r.sleepAmtO, r.sleepAmt), 0.0F, 1.0F);
        int st = r.state();
        state.shake = st == ReefbackEntity.WAKING ? 0.7F + 0.3F * Mth.sin(state.ageInTicks * 0.3F) : 0.0F;
        state.buck = envelope(r.clBuck, ReefbackEntity.BUCK_TIME, partial, 6.0F);
        state.glow = Mth.lerp(partial, r.glowO, r.glow);
        if (r.deathTime > 0) state.glow *= Math.max(0.0F, 1.0F - (r.deathTime + partial) / 40.0F);

        // ---- stomp: rear up, slam down, settle
        state.stomp = 0.0F;
        if (r.clStomp > 0) {
            float age = ReefbackEntity.STOMP_TIME - (r.clStomp - partial);
            int hit = ReefbackEntity.STOMP_HIT;
            if (age < hit - 3) {
                float k = age / (hit - 3);
                state.stomp = -1.0F * k * k * (3.0F - 2.0F * k);
            } else if (age < hit) {
                state.stomp = Mth.lerp((age - (hit - 3)) / 3.0F, -1.0F, 0.8F);
            } else {
                state.stomp = 0.8F * Mth.clamp(1.0F - (age - hit) / 12.0F, 0.0F, 1.0F);
            }
        }
        // ---- slap: heave the limb up and out, smash it down ahead, pull it back
        for (int i = 0; i < 2; i++) {
            state.slap[i] = 0.0F;
            state.slapHit[i] = 0.0F;
            if (r.clSlap[i] <= 0) continue;
            float age = ReefbackEntity.SLAP_TIME - (r.clSlap[i] - partial);
            int hit = ReefbackEntity.SLAP_HIT;
            float raise = Mth.clamp(age / (hit - 5.0F), 0.0F, 1.0F);
            float back = Mth.clamp((ReefbackEntity.SLAP_TIME - age) / 8.0F, 0.0F, 1.0F);
            state.slap[i] = smooth(raise) * back;
            float strike = Mth.clamp((age - (hit - 5.0F)) / 5.0F, 0.0F, 1.0F);
            state.slapHit[i] = strike * strike;
        }
        // ---- jaw
        float roar = envelope(r.clRoar, ReefbackEntity.ROAR_TIME, partial, 6.0F);
        state.jaw = Math.max(roar, Math.max(state.slap[0], state.slap[1]) * 0.5F);
        state.jaw = Math.max(state.jaw, Math.max(0.0F, -state.stomp) * 0.6F);
        if (st == ReefbackEntity.WAKING) state.jaw = Math.max(state.jaw, 0.2F + 0.1F * Mth.sin(state.ageInTicks * 0.2F));

        // ---- nodes on its back
        for (int i = 0; i < ReefbackEntity.NODE_SLOTS; i++) {
            ReefbackNode node = r.nodeAt(i);
            if (node == ReefbackNode.EMPTY) {
                state.nodes[i].clear();
                state.nodeScale[i] = 0.0F;
                continue;
            }
            resolver.update(state.nodes[i], node.blockState(), context);
            Vec3 p = r.nodePos(i).subtract(r.position());
            state.nodeX[i] = (float) p.x;
            state.nodeY[i] = (float) p.y;
            state.nodeZ[i] = (float) p.z;
            state.nodeScale[i] = node.scale;
        }
    }

    private static float smooth(float k) {
        return k * k * (3.0F - 2.0F * k);
    }

    private static float envelope(int ticks, int total, float partial, float fade) {
        if (ticks <= 0) return 0.0F;
        float t = ticks - partial;
        return Math.min(Mth.clamp((total - t) / fade, 0.0F, 1.0F), Mth.clamp(t / fade, 0.0F, 1.0F));
    }
}
