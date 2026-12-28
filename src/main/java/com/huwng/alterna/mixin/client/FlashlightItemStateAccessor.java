package com.huwng.alterna.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface FlashlightItemStateAccessor {
    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] alterna$layers();
}
