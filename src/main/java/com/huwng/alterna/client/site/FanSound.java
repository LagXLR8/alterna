package com.huwng.alterna.client.site;

import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.fan.FanBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** The hum of one fan, for as long as it turns. */
final class FanSound extends AbstractTickableSoundInstance {
    private static final double NEAR = 18.0;
    private final FanBlockEntity fan;

    private FanSound(FanBlockEntity fan) {
        super(SiteSounds.FAN.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.fan = fan;
        this.x = fan.getBlockPos().getX() + 0.5;
        this.y = fan.getBlockPos().getY() + 0.5;
        this.z = fan.getBlockPos().getZ() + 0.5;
        this.looping = true;
        this.delay = 0;
        this.adjust();
    }

    static void keepUp(FanBlockEntity fan) {
        Minecraft mc = Minecraft.getInstance();
        if (fan.sound instanceof FanSound sound && !sound.isStopped() || mc.player == null || (fan.getBlockPos().asLong() + mc.player.tickCount) % 10 != 0) return;
        if (mc.player.distanceToSqr(Vec3.atCenterOf(fan.getBlockPos())) > NEAR * NEAR) return;
        FanSound sound = new FanSound(fan);
        fan.sound = sound;
        mc.getSoundManager().queueTickingSound(sound);
    }

    private void adjust() {
        float speed = this.fan.speed();
        this.volume = speed * (0.16F + 0.12F * this.fan.size());
        this.pitch = (1.45F - 0.25F * this.fan.size()) * (0.55F + 0.45F * speed);
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (this.fan.isRemoved() || this.fan.speed() <= 0.0F || mc.player == null || mc.player.distanceToSqr(this.x, this.y, this.z) > (NEAR + 6.0) * (NEAR + 6.0)) {
            this.stop();
            this.fan.sound = null;
        } else this.adjust();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }
}
