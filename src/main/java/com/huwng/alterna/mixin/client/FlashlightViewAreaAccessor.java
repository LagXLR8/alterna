package com.huwng.alterna.mixin.client;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ViewArea.class)
public interface FlashlightViewAreaAccessor {
    @Invoker("getRenderSection")
    SectionRenderDispatcher.@Nullable RenderSection alterna$section(long section);
}
