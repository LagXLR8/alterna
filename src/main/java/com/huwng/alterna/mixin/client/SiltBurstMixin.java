package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.water.SiltClouds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animals that break out of the sea floor or dig into it throw up bits of the block. Under water that raises silt too. */
@Mixin(ClientPacketListener.class)
public class SiltBurstMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleParticleEvent", at = @At("TAIL"))
    private void alterna$raiseSilt(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        if (packet.getParticle() instanceof BlockParticleOption block && block.getType() == ParticleTypes.BLOCK) {
            SiltClouds.burst(this.level, block.getState(), packet.getX(), packet.getY(), packet.getZ(), packet.getCount(), Math.max(packet.getXDist(), packet.getZDist()));
        }
    }
}
