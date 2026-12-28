package com.huwng.alterna.mixin;

import com.huwng.alterna.climb.ClimbServer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Someone on ice axes or on a rope is not flying. */
@Mixin(ServerGamePacketListenerImpl.class)
public class ClimbServerPacketMixin {
    @ModifyReturnValue(method = "noBlocksAround", at = @At("RETURN"))
    private boolean alterna$hangs(boolean nothing, Entity entity) {
        return nothing && !ClimbServer.supported(entity);
    }
}
