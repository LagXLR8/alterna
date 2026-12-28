package com.huwng.alterna.client.fauna;

import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.spider.SilkSpider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class SilkSpiderRenderer extends FaunaRenderer<SilkSpider, SilkSpiderRenderState, SilkbackModel> {
    /** How much larger than drawn a grown one stands. */
    private static final float SCALE = 1.25F;
    private final float size;

    private SilkSpiderRenderer(EntityRendererProvider.Context context, String name, float shadow, float size) {
        super(context, ModModelLayers.SILKBACK, SilkbackModel::new, name, shadow, size, false, false);
        this.size = size;
    }

    public static SilkSpiderRenderer grown(EntityRendererProvider.Context context) {
        return new SilkSpiderRenderer(context, "silkback", 1.5F, SCALE);
    }

    public static SilkSpiderRenderer young(EntityRendererProvider.Context context) {
        return new SilkSpiderRenderer(context, "silkback_spiderling", 0.55F, SCALE * 0.42F);
    }

    @Override
    protected float getFlipDegrees() {
        return 180.0F;
    }

    @Override
    public SilkSpiderRenderState createRenderState() {
        return new SilkSpiderRenderState();
    }

    @Override
    public void extractRenderState(SilkSpider e, SilkSpiderRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.climb = e.climbAnim.get(partial);
        s.spit = e.spitAnim.get(partial);
        s.crouch = e.crouchAnim.get(partial);
        s.leap = e.leapAnim.get(partial);
        s.lay = e.layAnim.get(partial);
        s.bite = e.biteAnim.get(partial);
        s.pitch = e.legs.pitch(partial);
        s.roll = e.legs.roll(partial);
        s.dying = Math.min(1.0F, s.deathTime / 12.0F);
        s.planted = e.legs.ready();
        if (!s.planted) return;
        float yaw = s.bodyRot * Mth.DEG_TO_RAD, sin = Mth.sin(yaw), cos = Mth.cos(yaw), k = 16.0F / (this.size * s.scale);
        for (int i = 0; i < 8; i++) {
            Vec3 f = e.legs.foot(i, partial);
            double x = f.x - s.x, y = f.y - s.y, z = f.z - s.z;
            s.feet[i * 3] = (float) (x * cos + z * sin) * k;
            s.feet[i * 3 + 1] = 24.0F - (float) y * k;
            s.feet[i * 3 + 2] = (float) (x * sin - z * cos) * k;
        }
    }
}
