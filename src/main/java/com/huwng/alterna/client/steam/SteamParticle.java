package com.huwng.alterna.client.steam;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * A soft white puff that rises, swells and thins out. Rising speed picks the kind: still ones are the low haze
 * lying on the pools, fast ones the plume of a vent.
 */
public class SteamParticle extends SingleQuadParticle {
    private static SingleQuadParticle.Layer steamLayer;

    private static SingleQuadParticle.Layer layer() {
        if (steamLayer == null) steamLayer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return steamLayer;
    }

    private final float full, peak, spin;

    private SteamParticle(ClientLevel level, double x, double y, double z, double yd, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        boolean haze = yd < 0.02;
        this.xd = (this.random.nextDouble() - 0.5) * 0.016;
        this.yd = yd * (0.8 + this.random.nextDouble() * 0.4);
        this.zd = (this.random.nextDouble() - 0.5) * 0.016;
        this.friction = haze ? 1.0F : 0.985F;
        this.gravity = 0;
        this.hasPhysics = false;
        this.lifetime = haze ? 160 + this.random.nextInt(140) : 80 + this.random.nextInt(60);
        this.full = haze ? 3.2F + this.random.nextFloat() * 3.8F : 1.3F + this.random.nextFloat() * 1.1F + (float) yd * 7;
        this.peak = haze ? 0.17F + this.random.nextFloat() * 0.13F : 0.55F + this.random.nextFloat() * 0.25F;
        this.quadSize = this.full;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.008F;
        this.setColor(0.95F, 0.98F, 1.0F);
        this.alpha = 0;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spin;
        float t = this.age / (float) this.lifetime;
        this.alpha = this.peak * Mth.clamp(t / 0.18F, 0, 1) * Mth.clamp((1 - t) / 0.6F, 0, 1);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / this.lifetime, 0, 1);
        return this.full * (0.4F + 0.6F * t * (2 - t));
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return layer();
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                       double xd, double yd, double zd, RandomSource random) {
            return new SteamParticle(level, x, y, z, yd, this.sprites.get(random));
        }
    }
}
