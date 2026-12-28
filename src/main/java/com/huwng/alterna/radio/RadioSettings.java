package com.huwng.alterna.radio;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/** Where the two knobs of a radio stand: channel in steps of 10 kHz, volume 0 to 10. All the way down is off. */
public record RadioSettings(int channel, int volume) {
    /** 136.00 to 174.00 MHz, the band real hand-held sets of this kind use. */
    public static final int LOWEST = 13600, HIGHEST = 17400, MAX_VOLUME = 10;
    public static final RadioSettings DEFAULT = new RadioSettings(14550, 6);

    public static final Codec<RadioSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(LOWEST, HIGHEST).fieldOf("channel").forGetter(RadioSettings::channel),
            Codec.intRange(0, MAX_VOLUME).fieldOf("volume").forGetter(RadioSettings::volume)
    ).apply(i, RadioSettings::new));
    public static final StreamCodec<ByteBuf, RadioSettings> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RadioSettings::channel, ByteBufCodecs.VAR_INT, RadioSettings::volume, RadioSettings::new);

    public boolean on() {
        return this.volume > 0;
    }

    /** Whatever a client sent, within what the knobs can do. */
    public RadioSettings valid() {
        return new RadioSettings(Mth.clamp(this.channel, LOWEST, HIGHEST), Mth.clamp(this.volume, 0, MAX_VOLUME));
    }

    /** The frequency knob has no stop and goes round. */
    public RadioSettings turnChannel(int steps) {
        return new RadioSettings(LOWEST + Math.floorMod(this.channel - LOWEST + steps, HIGHEST - LOWEST + 1), this.volume);
    }

    public RadioSettings turnVolume(int steps) {
        return new RadioSettings(this.channel, Mth.clamp(this.volume + steps, 0, MAX_VOLUME));
    }

    public String frequency() {
        return frequency(this.channel);
    }

    public static String frequency(int channel) {
        return String.format(Locale.ROOT, "%d.%02d", channel / 100, channel % 100);
    }
}
