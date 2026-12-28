package com.huwng.alterna.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The game draws only as many sections up and down as the render distance goes sideways: with 12 chunks everything more than
 * 192 blocks above or below is gone. The rift is far deeper than that, and those sections are loaded anyway.
 */
@Mixin(SectionOcclusionGraph.class)
public class TallViewMixin {
    /** In sections: enough from the rim down to the bottom of the sea. */
    private static final int ALTERNA$TALL = 40;

    @ModifyExpressionValue(method = "getRelativeFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ViewArea;getViewDistance()I"))
    private int alterna$seeTheWholeRift(int distance) {
        return Math.max(distance, ALTERNA$TALL);
    }
}
