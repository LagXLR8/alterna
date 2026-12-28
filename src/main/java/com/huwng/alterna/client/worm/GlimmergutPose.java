package com.huwng.alterna.client.worm;

import com.huwng.alterna.entity.worm.GlimmergutEntity;
import com.huwng.alterna.entity.worm.WormSpine;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Everything needed to draw one Glimmergut for one frame, relative to its entity position. */
public final class GlimmergutPose {
    /** Rings along the body, front to back, with the frame of each. */
    public int rings;
    public Vec3[] at = new Vec3[0], right = new Vec3[0], up = new Vec3[0];
    public float[] radius = new float[0], gut = new float[0], gutLight = new float[0], v = new float[0];
    public int[] light = new int[0];

    public Vec3 neck = Vec3.ZERO, look = Vec3.ZERO, headRight = Vec3.ZERO, headUp = Vec3.ZERO;
    public int headLight;
    public float scale = 1.0F, time, mouth, glow, splay, alpha = 1.0F, hurt;
    public int seed;

    // one body segment = half a block: a groove, then the swollen part
    private static final double SEGMENT = 0.5;
    private static final double[] STEP = {0.0, 0.07, 0.43};
    private static final float[] SWELL = {0.86F, 1.0F, 1.0F};

    public void extract(GlimmergutEntity worm, float partialTick, Vec3 origin) {
        WormSpine spine = worm.spine(partialTick);
        float s = this.scale = worm.bodyScale();
        this.time = worm.tickCount + partialTick;
        this.seed = worm.getId();
        this.mouth = worm.mouthOpen(partialTick);
        this.glow = worm.glow(partialTick);
        this.splay = worm.splay(partialTick);
        float dying = worm.deathTime > 0 ? worm.deathTime + partialTick : 0.0F;
        this.alpha = 1.0F - Mth.clamp((dying - 20.0F) / 9.0F, 0.0F, 1.0F);
        this.hurt = worm.hurtTime > 0 || dying > 0 ? 1.0F : 0.0F;

        // only as much of the tail as one could see down the hole
        double length = Math.min(GlimmergutEntity.LENGTH * s, spine.outside() + 2.4);
        int segments = Math.max(2, (int) Math.ceil(length / (SEGMENT * s)));
        int n = segments * STEP.length + 1;
        if (this.at.length < n) {
            this.at = new Vec3[n];
            this.right = new Vec3[n];
            this.up = new Vec3[n];
            this.radius = new float[n];
            this.gut = new float[n];
            this.gutLight = new float[n];
            this.v = new float[n];
            this.light = new int[n];
        }
        this.rings = n;

        BlockPos front = BlockPos.containing(worm.mouthOfBurrow().add(spineOut(worm).scale(0.5)));
        int shade = LevelRenderer.getLightCoords(worm.level(), front);
        double full = GlimmergutEntity.LENGTH * s;
        for (int i = 0; i < n; i++) {
            int seg = i / STEP.length, k = i % STEP.length;
            double d = (seg + STEP[k]) * SEGMENT * s;
            Vec3 p = spine.at(d);
            this.at[i] = p.subtract(origin);
            float body = (float) (0.29 + 0.05 * Math.sin(Math.min(1.0, d / (2.2 * s)) * Math.PI * 0.5));
            float taper = (float) Mth.clamp((full - d) / (1.4 * s), 0.12, 1.0);
            // slow squeeze running down the body
            float squeeze = 1.0F + 0.05F * Mth.sin((float) (this.time * 0.16 - d * 2.4));
            this.radius[i] = body * SWELL[k] * taper * squeeze * s;
            // lumps of light travelling back from the mouth
            float pulse = Mth.sin((float) (this.time * (0.10 + 0.14 * this.glow) + d * 2.6 + this.seed));
            pulse = Math.max(0.0F, pulse);
            pulse *= pulse;
            this.gut[i] = (0.10F + 0.075F * pulse) * Math.min(1.0F, taper * 1.3F) * s;
            this.gutLight[i] = Mth.clamp(this.glow * (0.45F + 0.75F * pulse), 0.0F, 1.0F);
            this.v[i] = (float) (seg + STEP[k] / SEGMENT);
            this.light[i] = d < spine.outside() && i % STEP.length == 0
                    ? LevelRenderer.getLightCoords(worm.level(), BlockPos.containing(p)) : i > 0 && d < spine.outside() ? this.light[i - 1] : shade;
        }
        // frames: carried along from the hole to the head so the body never twists
        Vec3 u = null;
        for (int i = n - 1; i >= 0; i--) {
            Vec3 f = this.at[Math.max(0, i - 1)].subtract(this.at[Math.min(n - 1, i + 1)]).normalize();
            u = carry(u, f);
            this.up[i] = u;
            this.right[i] = f.cross(u);
        }
        this.look = spine.look();
        this.neck = spine.at(0.0).subtract(origin);
        this.headUp = carry(u, this.look);
        this.headRight = this.look.cross(this.headUp);
        this.headLight = spine.outside() > 0.0 ? LevelRenderer.getLightCoords(worm.level(), BlockPos.containing(spine.at(0.0).add(this.look.scale(0.4)))) : shade;
    }

    private static Vec3 spineOut(GlimmergutEntity worm) {
        var d = worm.facing();
        return new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
    }

    private static Vec3 carry(Vec3 up, Vec3 forward) {
        if (up == null) up = Math.abs(forward.y) > 0.9 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 u = up.subtract(forward.scale(up.dot(forward)));
        if (u.lengthSqr() < 1.0E-5) u = new Vec3(1, 0, 0).subtract(forward.scale(forward.x));
        return u.normalize();
    }
}
