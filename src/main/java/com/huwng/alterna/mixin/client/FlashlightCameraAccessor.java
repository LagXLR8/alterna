package com.huwng.alterna.mixin.client;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The field of view the hand is drawn with. */
@Mixin(Camera.class)
public interface FlashlightCameraAccessor {
    @Accessor("hudFov")
    float alterna$hudFov();
}
