package com.huwng.alterna.mixin.client;

import com.huwng.alterna.client.radio.RadioClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The talk button of a radio opens the microphone of Simple Voice Chat, so nobody has to hold two
 * buttons. There is nothing in its API for that. Without that mod, or if it changes, this does nothing.
 */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.MicrophoneProcessor", remap = false)
public class RadioPushToTalkMixin {
    @Inject(method = "isPttButtonDown", at = @At("HEAD"), cancellable = true, require = 0)
    private void alterna$radioButton(CallbackInfoReturnable<Boolean> cir) {
        if (RadioClient.isTalking()) cir.setReturnValue(true);
    }
}
