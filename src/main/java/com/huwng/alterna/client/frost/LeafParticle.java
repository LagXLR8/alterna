package com.huwng.alterna.client.frost;

import com.huwng.alterna.block.frost.Blizzard;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A leaf of the two trees of the ice cave: tumbles down in curves, is carried off by the storm and lies on the ground for a moment. */
final class LeafParticle extends SingleQuadParticle {
    private final float swing, pace, spin;
    private final boolean stormy;
    private int lying;

    LeafParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.lifetime = 260 + this.random.nextInt(80);
        this.quadSize = 0.11F + 0.06F * this.random.nextFloat();
        this.setSize(0.08F, 0.08F);
        this.gravity = 0;
        this.friction = 1;
        this.swing = this.random.nextFloat() * Mth.TWO_PI;
        this.pace = 0.09F + 0.07F * this.random.nextFloat();
        this.spin = (this.random.nextFloat() - 0.5F) * 0.22F;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.stormy = Blizzard.inside(level, BlockPos.containing(x, y, z));
        this.xd = this.yd = this.zd = 0;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime || this.lying > 40) {
            this.remove();
            return;
        }
        if (this.onGround || this.lying > 0) {
            this.lying++;
            this.alpha = Mth.clamp((40 - this.lying) / 15F, 0, 1);
            return;
        }
        double way = this.swing + this.age * this.pace, x = Math.cos(way) * 0.05, z = Math.sin(way * 0.7) * 0.05;
        if (this.stormy) {
            long time = this.level.getGameTime();
            Vec3 wind = Blizzard.wind(time, 0);
            double blow = (0.07 + 0.22 * Blizzard.gust(time, 0)) * (1 - 0.7 * Blizzard.calm(time));
            x += wind.x * blow;
            z += wind.z * blow;
        }
        this.xd += (x - this.xd) * 0.12;
        this.zd += (z - this.zd) * 0.12;
        this.yd += (-0.055 + 0.03 * Math.sin(way * 2) - this.yd) * 0.15;
        this.roll += this.spin + (float) Math.sin(way) * 0.05F;
        this.move(this.xd, this.yd, this.zd);
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
