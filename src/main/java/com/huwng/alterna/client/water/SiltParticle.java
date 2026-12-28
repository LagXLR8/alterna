package com.huwng.alterna.client.water;

import com.huwng.alterna.client.cloud.RiftCloudPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * A bit of a {@link SiltClouds} cloud: a puff that swells, hangs in the water, drifts and slowly
 * settles, or a single grain, which is heavier and soon falls back to the bottom.
 */
final class SiltParticle extends SingleQuadParticle {
    private static SingleQuadParticle.@Nullable Layer layer;

    private final double floor;
    private final float full, strength, phase;
    private final boolean grain;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private float gone;
    private boolean inWater = true;
    private int light;

    SiltParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, double floor, float size, int color, boolean grain, SpriteSet sprites) {
        super(level, x, y, z, sprites.get(0, 1));
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.floor = floor;
        this.grain = grain;
        this.hasPhysics = false;
        int all = SiltClouds.PUFFS + SiltClouds.GRAINS - 1;
        this.setSprite(sprites.get(grain ? SiltClouds.PUFFS + this.random.nextInt(SiltClouds.GRAINS) : this.random.nextInt(SiltClouds.PUFFS), all));
        this.full = grain ? 0.05F + 0.04F * this.random.nextFloat() : (0.26F + 0.20F * this.random.nextFloat()) * size;
        this.strength = grain ? 1.0F : 0.78F + 0.20F * this.random.nextFloat();
        this.lifetime = grain ? 30 + this.random.nextInt(20) : (int) ((45 + this.random.nextInt(50)) * (0.75F + 0.35F * size));
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.roll = this.oRoll = grain ? 0.0F : this.random.nextInt(4) * Mth.HALF_PI;
        float shade = 0.90F + 0.18F * this.random.nextFloat();
        this.setColor(Math.min(1.0F, ARGB.redFloat(color) * shade), Math.min(1.0F, ARGB.greenFloat(color) * shade), Math.min(1.0F, ARGB.blueFloat(color) * shade));
        this.alpha = 0.0F;
        this.light = super.getLightCoords(0.0F);
        this.age = 0;
    }

    @Override
    public void tick() {
        SiltClouds.count();
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.age++;
        if (this.age >= this.lifetime || this.gone >= 1.0F) {
            this.remove();
            return;
        }
        if (this.grain) {
            this.yd -= 0.0052;
            this.xd *= 0.93;
            this.yd *= 0.95;
            this.zd *= 0.93;
        } else {
            // water stops it at once, after that it only curls and sinks
            float turn = this.phase + this.age * 0.09F;
            this.xd = this.xd * 0.90 + 0.0007 * Mth.sin(turn);
            this.yd = this.yd * 0.92 - 0.00045;
            this.zd = this.zd * 0.90 + 0.0007 * Mth.cos(turn * 0.83F);
        }
        double low = this.floor + (this.grain ? 0.02 : 0.42 * this.quadSizeAt(this.age));
        this.x += this.xd + (this.grain ? 0.0 : SiltClouds.currentX);
        this.y += this.yd;
        this.z += this.zd + (this.grain ? 0.0 : SiltClouds.currentZ);
        if (this.y < low) {
            // spreads along the ground rather than into it
            this.y = this.grain ? low : Math.min(low, this.y + 0.02);
            this.yd = Math.max(this.yd, 0.0);
            if (this.grain) {
                this.xd *= 0.5;
                this.zd *= 0.5;
                this.age += 2;
            }
        }
        if (this.age % 8 == 0) {
            this.inWater = this.level.getFluidState(this.pos.set(this.x, this.y + 0.2, this.z)).is(FluidTags.WATER);
            this.light = super.getLightCoords(0.0F);
        }
        if (!this.inWater) this.gone += 0.2F;

        float t = this.age / (float) this.lifetime;
        double away = Math.sqrt(Minecraft.getInstance().gameRenderer.getMainCamera().position().distanceToSqr(this.x, this.y, this.z));
        float shown = Math.min(1.0F, this.age * (this.grain ? 1.0F : 0.34F)) * (1.0F - t * t * (this.grain ? t : 1.0F));
        this.alpha = this.strength * shown * (1.0F - this.gone) * (float) Mth.clamp((away - 0.35) * 1.3, 0.0, 1.0);
    }

    private float quadSizeAt(float age) {
        return this.grain ? this.full : this.full * (1.0F - 0.72F * (float) Math.exp(-age / 9.0F) + 0.35F * age / this.lifetime);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return this.quadSizeAt(this.age + partialTick);
    }

    /** Looked up now and then; it hardly moves. */
    @Override
    protected int getLightCoords(float partialTick) {
        return this.light;
    }

    /** Does not write depth, so puffs blend. Made late: the pipeline is registered after class loading. */
    @Override
    protected SingleQuadParticle.Layer getLayer() {
        if (layer == null) layer = new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, RiftCloudPipelines.RIFT_MIST_PARTICLE);
        return layer;
    }
}
