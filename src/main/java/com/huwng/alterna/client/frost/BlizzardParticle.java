package com.huwng.alterna.client.frost;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Snow in the storm: single flakes that shoot past, and wide soft clouds of it. A cloud is told its size through yd. */
final class BlizzardParticle extends SingleQuadParticle {
    private static SingleQuadParticle.Layer cloudLayer;

    private static SingleQuadParticle.Layer cloudLayer() {
        if (cloudLayer == null) cloudLayer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return cloudLayer;
    }

    private final boolean cloud;
    private final float full, peak, spin, sway;

    BlizzardParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, boolean cloud, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.cloud = cloud;
        double v = 0.8 + this.random.nextDouble() * 0.4;
        this.xd = xd * v;
        this.yd = cloud ? (this.random.nextDouble() - 0.6) * 0.03 : yd;
        this.zd = zd * v;
        this.friction = 1;
        this.gravity = 0;
        this.hasPhysics = false;
        this.lifetime = cloud ? 45 + this.random.nextInt(35) : 26 + this.random.nextInt(14);
        this.full = cloud ? (float) yd * (2.4F + this.random.nextFloat() * 2.2F) : 0.035F + 0.05F * this.random.nextFloat() * this.random.nextFloat();
        this.peak = cloud ? 0.16F + this.random.nextFloat() * 0.16F : 0.75F + this.random.nextFloat() * 0.25F;
        this.quadSize = this.full;
        this.roll = this.oRoll = cloud ? this.random.nextFloat() * Mth.TWO_PI : this.random.nextInt(4) * Mth.HALF_PI;
        this.spin = cloud ? (this.random.nextFloat() - 0.5F) * 0.03F : 0;
        this.sway = this.random.nextFloat() * Mth.TWO_PI;
        this.setColor(0.93F, 0.97F, 1.0F);
        this.alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spin;
        if (!this.cloud) {
            this.y += Mth.sin(this.sway + this.age * 0.45F) * 0.045;
            if (this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).blocksMotion()) this.remove();
        }
        float t = this.age / (float) this.lifetime;
        this.alpha = this.peak * Mth.clamp(t / 0.2F, 0, 1) * Mth.clamp((1 - t) / (this.cloud ? 0.55F : 0.2F), 0, 1);
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return this.cloud ? cloudLayer() : SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
