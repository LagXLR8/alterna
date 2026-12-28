package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.flashlight.DroppedFlashlights;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class FlashlightItemEntityStateMixin implements DroppedFlashlights.Carrier {
    @Unique
    private DroppedFlashlights.@Nullable Lying alterna$lying;

    @Override
    public void alterna$setLying(DroppedFlashlights.@Nullable Lying lying) {
        this.alterna$lying = lying;
    }

    @Override
    public DroppedFlashlights.@Nullable Lying alterna$lying() {
        return this.alterna$lying;
    }
}
