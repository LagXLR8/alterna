package com.huwng.alterna.mixin;

import com.huwng.alterna.site.physics.PhysicsSpace;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Someone on top of a pile of boxes is not flying. */
@Mixin(ServerGamePacketListenerImpl.class)
public class StandingOnBoxMixin {
    @ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
    private boolean alterna$onABox(boolean nothing, Entity entity) {
        return nothing && !PhysicsSpace.standsOnOne(entity);
    }
}
