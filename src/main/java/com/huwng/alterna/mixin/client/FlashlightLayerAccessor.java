package com.huwng.alterna.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How the item model says it is held. */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface FlashlightLayerAccessor {
    @Accessor("itemTransform")
    ItemTransform alterna$transform();
}
