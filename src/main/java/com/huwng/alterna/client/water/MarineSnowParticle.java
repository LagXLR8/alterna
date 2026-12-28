package com.huwng.alterna.client.water;

import com.huwng.alterna.client.flashlight.Flashlights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/** One flake of {@link MarineSnow}. It never dies of age, only when the diver leaves the water or there are too many. */
final class MarineSnowParticle extends SingleQuadParticle {
    /** The least light a flake shows in, so that the snow can still be seen where it is all but black. */
    private static final float DIMMEST = 0.42F;
    /** Within this distance a passing diver stirs the flakes. */
    private static final double STIRRED = 2.5;

    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final float sink, phase, strength, rank;
    private float present, shown, blockLight;
    private boolean inWater, leaving;

    MarineSnowParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        float size = this.random.nextFloat();
        // Mostly dust and a few big flakes; the big ones sink faster.
        this.quadSize = 0.045F + 0.085F * size * size * size;
        this.sink = 0.006F + 0.012F * size + 0.004F * this.random.nextFloat();
        this.strength = 0.65F + 0.35F * this.random.nextFloat();
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        this.rank = this.random.nextFloat();
        this.roll = this.oRoll = this.random.nextInt(4) * Mth.HALF_PI;
        this.hasPhysics = false;
        this.alpha = 0.0F;
        this.age = this.random.nextInt(20);
        this.look();
    }

    @Override
    public void tick() {
        if (!MarineSnow.snowing || !this.leaving && !MarineSnow.stays()) this.leaving = true;
        this.present = Mth.clamp(this.present + (this.leaving ? -0.06F : 0.04F), 0.0F, 1.0F);
        if (this.leaving && this.present <= 0.0F) {
            this.remove();
            return;
        }
        this.age++;
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().position();

        double dx = this.x - cam.x, dy = this.y - cam.y, dz = this.z - cam.z;
        double near = 1.0 - Math.sqrt(dx * dx + dy * dy + dz * dz) / STIRRED;
        if (near > 0.0) {
            double pull = 0.10 * near;
            this.xd += MarineSnow.wake.x * pull;
            this.yd += MarineSnow.wake.y * pull;
            this.zd += MarineSnow.wake.z * pull;
        }
        this.xd *= 0.93;
        this.yd *= 0.93;
        this.zd *= 0.93;
        float sway = this.age * 0.035F + this.phase;
        double nx = this.x + this.xd + MarineSnow.currentX + Mth.sin(sway) * 0.0035;
        double ny = this.y + this.yd - this.sink * (1.0 + 0.35 * Mth.sin(sway * 0.61F));
        double nz = this.z + this.zd + MarineSnow.currentZ + Mth.cos(sway * 0.83F) * 0.0035;

        // Left behind on one side, back in on the other.
        double wx = wrap(nx - cam.x), wy = wrap(ny - cam.y), wz = wrap(nz - cam.z);
        boolean moved = wx != 0.0 || wy != 0.0 || wz != 0.0;
        if (!this.inWater && this.shown <= 0.0F && this.age % 10 == 0) {
            // Settled on the bottom or drifted into rock: start over somewhere else.
            nx = cam.x + MarineSnow.spread();
            ny = cam.y + MarineSnow.spread();
            nz = cam.z + MarineSnow.spread();
            wx = nx - this.x;
            wy = ny - this.y;
            wz = nz - this.z;
            moved = true;
        } else {
            nx += wx;
            ny += wy;
            nz += wz;
        }
        this.xo += wx;
        this.yo += wy;
        this.zo += wz;
        this.x = nx;
        this.y = ny;
        this.z = nz;

        if (moved || this.age % 10 == 0) this.look();
        this.shown = moved ? 0.0F : Mth.clamp(this.shown + (!this.inWater ? -0.34F : MarineSnow.share(ny) > this.rank ? 0.1F : -0.1F), 0.0F, 1.0F);

        dx = nx - cam.x;
        dy = ny - cam.y;
        dz = nz - cam.z;
        float away = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float edge = (float) Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) / MarineSnow.reach;
        this.alpha = this.strength * this.present * this.shown * Mth.clamp((away - 0.5F) * 0.8F, 0.0F, 1.0F) * Mth.clamp((1.0F - edge) * 5.0F, 0.0F, 1.0F);

        // Where no light falls on them they are not there at all, rather than black specks in front of what is lit.
        float day = Math.max(DIMMEST * RiftSea.lightLeft(ny), RiftSea.brightness(ny)), lamp = this.blockLight * this.blockLight;
        this.alpha *= Mth.clamp(day * 3.0F + lamp * 2.0F + Flashlights.beamAt(nx, ny, nz), 0.0F, 1.0F);
        // Never quite nothing: the last trace of colour is what a flashlight goes by (flashlit_particle.vsh).
        float sea = Math.max(day, RiftSea.faintest());
        this.setColor(Math.min(1.0F, 0.74F * sea + 0.80F * lamp), Math.min(1.0F, 0.92F * sea + 0.66F * lamp), Math.min(1.0F, 0.90F * sea + 0.48F * lamp));
    }

    private static double wrap(double offset) {
        return offset > MarineSnow.reach ? -2.0 * MarineSnow.reach : offset < -MarineSnow.reach ? 2.0 * MarineSnow.reach : 0.0;
    }

    /** Looks at the block it is in; not every tick, flakes are slow. */
    private void look() {
        this.pos.set(this.x, this.y, this.z);
        this.inWater = MarineSnow.fallsAt(this.level, this.pos);
        this.blockLight = this.inWater ? this.level.getBrightness(LightLayer.BLOCK, this.pos) / 15.0F : 0.0F;
    }

    /** The colour already holds the light. */
    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
