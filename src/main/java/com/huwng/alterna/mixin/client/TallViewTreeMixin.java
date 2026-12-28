package com.huwng.alterna.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Sections are sorted into a cube around the camera, sized by the render distance; what lies above or below it is never drawn.
 * This makes it as large as the world is high. Goes with {@link TallViewMixin}.
 */
@Mixin(targets = "net.minecraft.client.renderer.SectionOcclusionGraph$GraphStorage")
public class TallViewTreeMixin {
    @ModifyArgs(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Octree;<init>(Lnet/minecraft/core/SectionPos;III)V"))
    private void alterna$wholeHeight(Args args) {
        int distance = args.get(1), sections = args.get(2);
        args.set(1, Math.max(distance, sections / 2));
    }
}
