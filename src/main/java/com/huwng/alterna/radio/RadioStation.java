package com.huwng.alterna.radio;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A radio without a player, set up with /radio to try things out alone. An echo station says back what
 * it heard; a beacon just keys its name in Morse. Gone when the world closes.
 */
final class RadioStation {
    private static final int LONGEST = 50 * 20;

    final UUID id = UUID.randomUUID();
    final ServerLevel level;
    final Vec3 pos;
    final int channel;
    final boolean echo;
    volatile boolean sending;
    volatile @Nullable UUID hears;
    boolean tone;
    private int timer;
    private List<byte[]> recorded = new ArrayList<>();

    RadioStation(ServerLevel level, Vec3 pos, int channel, boolean echo) {
        this.level = level;
        this.pos = pos;
        this.channel = channel;
        this.echo = echo;
        this.tone = !echo;
    }

    synchronized void record(byte[] opus) {
        if (opus.length > 0 && this.recorded.size() < LONGEST) this.recorded.add(opus);
    }

    /** heard: who comes in on the channel, or nobody. */
    void tick(@Nullable UUID heard) {
        this.timer++;
        if (!this.echo) {
            this.sending = this.timer % 260 < 200;
            return;
        }
        if (this.sending) {
            if (this.tone && this.timer > 40) this.sending = false;
            return;
        }
        if (heard != null) {
            this.hears = heard;
            this.timer = 0;
        } else if (this.hears != null && this.timer > 14) {
            this.hears = null;
            this.timer = 0;
            List<byte[]> said;
            synchronized (this) {
                said = this.recorded;
                this.recorded = new ArrayList<>();
            }
            RadioNetwork.Voice voice = RadioNetwork.voice;
            this.tone = voice == null || said.isEmpty();
            this.sending = true;
            if (!this.tone) voice.play(this.id, said, () -> this.sending = false);
        }
    }
}
