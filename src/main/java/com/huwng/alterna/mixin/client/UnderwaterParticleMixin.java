package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.water.MarineSnow;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SuspendedParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game's own specks in the water are lit like blocks, so in the dark deep sea they are black squares. Marine snow takes their place there. */
@Mixin(SuspendedParticle.UnderwaterProvider.class)
public class UnderwaterParticleMixin {
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/util/RandomSource;)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void alterna$snowInstead(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random, CallbackInfoReturnable<Particle> cir) {
        if (MarineSnow.replacesSpecks()) cir.setReturnValue(null);
    }
}
