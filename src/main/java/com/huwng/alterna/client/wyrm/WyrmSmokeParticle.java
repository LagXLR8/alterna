package com.huwng.alterna.client.wyrm;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** A heavy, dirty-green puff that swells and hangs in the air. Uses the campfire smoke sprites. */
public class WyrmSmokeParticle extends SingleQuadParticle {
    private static SingleQuadParticle.Layer smokeLayer;

    /** Does not write depth, so puffs blend instead of cutting holes in each other. Made late: the pipeline is registered after class loading. */
    private static SingleQuadParticle.Layer layer() {
        if (smokeLayer == null) smokeLayer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return smokeLayer;
    }

    private final float full;
    private final float spin;

    private WyrmSmokeParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.friction = 0.93F;
        this.gravity = -0.002F;
        this.hasPhysics = false;
        this.lifetime = 38 + this.random.nextInt(26);
        this.full = 0.85F + this.random.nextFloat() * 0.75F;
        this.quadSize = this.full * 0.35F;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.03F;
        float shade = 0.40F + this.random.nextFloat() * 0.32F;
        this.setColor(shade * 0.96F, shade, shade * 0.84F);
        this.alpha = 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spin;
        float t = this.age / (float) this.lifetime;
        this.alpha = 0.85F * Mth.clamp(t / 0.08F, 0.0F, 1.0F) * Mth.clamp((1.0F - t) / 0.4F, 0.0F, 1.0F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        float t = Mth.clamp((this.age + partialTick) / 12.0F, 0.0F, 1.0F);
        return this.full * (0.35F + 0.65F * t * (2.0F - t));
    }

    /** Puffs half sunk into the ground take the light from above it instead of turning black. */
    @Override
    protected int getLightCoords(float partialTick) {
        BlockPos at = BlockPos.containing(this.x, this.y, this.z);
        for (int i = 0; i < 3 && this.level.getBlockState(at).isSolidRender(); i++) at = at.above();
        return LevelRenderer.getLightCoords(this.level, at);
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
            return new WyrmSmokeParticle(level, x, y, z, xd, yd, zd, this.sprites.get(random));
        }
    }
}
