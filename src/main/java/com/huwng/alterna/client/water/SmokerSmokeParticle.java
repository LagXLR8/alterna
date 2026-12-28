package com.huwng.alterna.client.water;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Smoke of a deep-sea chimney: a pale column that widens and drifts apart as it climbs. Uses the campfire smoke sprites. */
public class SmokerSmokeParticle extends SingleQuadParticle {
    private static SingleQuadParticle.Layer smokeLayer;

    /** Does not write depth, so puffs blend. Made late: the pipeline is registered after class loading. */
    private static SingleQuadParticle.Layer layer() {
        if (smokeLayer == null) smokeLayer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return smokeLayer;
    }

    private final float full, spin, swing;

    private SmokerSmokeParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.friction = 0.994F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 110 + this.random.nextInt(60);
        this.full = 2.1F + this.random.nextFloat() * 1.4F;
        this.quadSize = 0.5F;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.02F;
        this.swing = this.random.nextFloat() * Mth.TWO_PI;
        float shade = 0.62F + this.random.nextFloat() * 0.36F;
        this.setColor(shade * 0.90F, shade * 0.97F, shade);
        this.alpha = 0.0F;
    }

    @Override
    public void tick() {
        // the current in the hall bends every column the same way
        double time = this.level.getGameTime() * 0.004;
        this.xd += 0.0004 * Math.sin(time + this.y * 0.05) + 0.0005 * Math.sin(this.swing + this.age * 0.09);
        this.zd += 0.0004 * Math.cos(time * 0.8 + this.y * 0.04) + 0.0005 * Math.cos(this.swing + this.age * 0.08);
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spin;
        float t = this.age / (float) this.lifetime;
        this.alpha = 0.72F * Mth.clamp(t / 0.04F, 0.0F, 1.0F) * Mth.clamp((1.0F - t) / 0.55F, 0.0F, 1.0F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0.0F, 1.0F);
        return this.full * (0.2F + 0.8F * Mth.sqrt(t));
    }

    /** The smoke carries some of the glow of the vent with it; the water around is all but dark. */
    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.lightCoordsWithEmission(super.getLightCoords(partialTick), 12);
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return layer();
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new SmokerSmokeParticle(level, x, y, z, xd, yd, zd, this.sprites.get(random));
        }
    }
}
