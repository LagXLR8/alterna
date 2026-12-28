package com.huwng.alterna.mixin.client;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LevelRenderer.class)
public interface FlashlightLevelRendererAccessor {
    @Accessor("viewArea")
    @Nullable ViewArea alterna$viewArea();

    @Accessor("sectionRenderDispatcher")
    @Nullable SectionRenderDispatcher alterna$sectionRenderDispatcher();
}
