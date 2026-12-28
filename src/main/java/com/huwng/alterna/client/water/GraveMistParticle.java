package com.huwng.alterna.client.water;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/**
 * A sheet of blue mist drifting just over the ground. It lies flat, so that it never cuts into the floor;
 * many of them on top of each other make the layer. It fades where the camera comes close to it.
 */
public class GraveMistParticle extends SingleQuadParticle {
    private static SingleQuadParticle.Layer mistLayer;

    private static SingleQuadParticle.Layer layer() {
        if (mistLayer == null) mistLayer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return mistLayer;
    }

    private final float peak, spin;
    /** Seen from the side the flat ones all but vanish, so some of them stand. */
    private final boolean flat;

    private GraveMistParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.flat = this.random.nextFloat() < 0.6F;
        this.lifetime = 170 + this.random.nextInt(130);
        this.quadSize = this.flat ? 4.0F + this.random.nextFloat() * 3.0F : 1.5F + this.random.nextFloat() * 1.1F;
        this.peak = this.flat ? 0.42F + this.random.nextFloat() * 0.18F : 0.30F + this.random.nextFloat() * 0.12F;
        this.friction = 1.0F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.xd = 0.010 + (this.random.nextDouble() - 0.5) * 0.012;
        this.yd = 0.0;
        this.zd = 0.006 + (this.random.nextDouble() - 0.5) * 0.012;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.003F;
        float tint = this.random.nextFloat();
        this.setColor(0.16F + 0.10F * tint, 0.50F + 0.22F * tint, 0.98F);
        this.alpha = 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        this.roll += this.spin;
        float t = this.age / (float) this.lifetime;
        this.alpha = this.peak * Mth.clamp(t / 0.25F, 0.0F, 1.0F) * Mth.clamp((1.0F - t) / 0.35F, 0.0F, 1.0F);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        float full = this.alpha, near = (float) camera.position().distanceTo(new net.minecraft.world.phys.Vec3(this.x, this.y, this.z));
        this.alpha *= Mth.clamp((near - 1.0F) / 5.0F, 0.0F, 1.0F);
        if (this.flat) {
            Quaternionf rotation = new Quaternionf().rotateX(camera.position().y < this.y ? Mth.HALF_PI : -Mth.HALF_PI).rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
            this.extractRotatedQuad(state, camera, rotation, partialTick);
        } else super.extract(state, camera, partialTick);
        this.alpha = full;
    }

    /** It has a faint light of its own. */
    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.lightCoordsWithEmission(super.getLightCoords(partialTick), 12);
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return layer();
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random) {
            return new GraveMistParticle(level, x, y, z, this.sprites.get(random));
        }
    }
}
