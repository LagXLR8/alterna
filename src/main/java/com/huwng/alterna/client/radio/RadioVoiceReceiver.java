package com.huwng.alterna.client.radio;

import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import java.util.UUID;

/** Runs the voices that come out of a radio through what the waves did to them. Only loaded with Simple Voice Chat. */
public final class RadioVoiceReceiver {
    public static void register(EventRegistration registration) {
        registration.registerEvent(ClientReceiveSoundEvent.StaticSound.class, RadioVoiceReceiver::onSound);
        registration.registerEvent(ClientReceiveSoundEvent.EntitySound.class, RadioVoiceReceiver::onSound);
    }

    private static void onSound(ClientReceiveSoundEvent event) {
        UUID channel = event.getId();
        short[] audio = event.getRawAudio();
        if (audio == null || audio.length == 0) return;
        short[] received = RadioClient.receive(channel, audio);
        if (received != null) event.setRawAudio(received);
    }

    private RadioVoiceReceiver() {
    }
}
