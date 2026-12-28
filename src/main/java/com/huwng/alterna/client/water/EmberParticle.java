package com.huwng.alterna.client.water;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A glowing speck of ash that climbs in the warm water and goes out. */
public class EmberParticle extends SingleQuadParticle {
    private final float size, swing;

    private EmberParticle(ClientLevel level, double x, double y, double z, double yd, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.xd = (this.random.nextDouble() - 0.5) * 0.03;
        this.yd = yd;
        this.zd = (this.random.nextDouble() - 0.5) * 0.03;
        this.friction = 0.99F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 60 + this.random.nextInt(90);
        this.size = 0.05F + this.random.nextFloat() * 0.07F;
        this.swing = this.random.nextFloat() * Mth.TWO_PI;
    }

    @Override
    public void tick() {
        this.xd += 0.0012 * Math.sin(this.swing + this.age * 0.13);
        this.zd += 0.0012 * Math.cos(this.swing * 1.7 + this.age * 0.11);
        super.tick();
        float left = 1.0F - this.age / (float) this.lifetime;
        this.setColor(1.0F, 0.35F + 0.5F * left, 0.10F + 0.35F * left * left);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = (this.age + partialTick) / this.lifetime;
        return this.size * Mth.clamp(t * 12.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - t) * 3.0F, 0.0F, 1.0F) * (0.85F + 0.15F * Mth.sin(this.age * 0.8F + this.swing));
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return 15728880;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random) {
            return new EmberParticle(level, x, y, z, yd, this.sprites.get(random));
        }
    }
}
