package com.huwng.alterna.client.radio;

import com.huwng.alterna.sound.ModSounds;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.lwjgl.BufferUtils;

/** The noise of one radio, made up as it plays so that it follows the signal. */
final class RadioNoise extends AbstractTickableSoundInstance {
    /** The game keeps four of these queued: long enough to ride out a slow tick, short enough to follow the signal. */
    private static final int CHUNK = RadioDsp.RATE * 60 / 1000;

    private final RadioDsp.Signal signal;
    private final @Nullable Entity holder;

    /** holder is null for the player's own radio. */
    RadioNoise(RadioDsp.Signal signal, @Nullable Entity holder) {
        super(ModSounds.RADIO_STATIC.get(), SoundSource.PLAYERS, RandomSource.create());
        this.signal = signal;
        this.holder = holder;
        this.looping = true;
        if (holder == null) {
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        } else {
            this.tick();
        }
    }

    @Override
    public void tick() {
        if (this.holder == null) return;
        if (this.holder.isRemoved()) {
            this.stop();
            return;
        }
        this.x = this.holder.getX();
        this.y = this.holder.getEyeY();
        this.z = this.holder.getZ();
    }

    void end() {
        this.stop();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        return CompletableFuture.completedFuture(new Stream(this.signal));
    }

    private static final class Stream implements AudioStream {
        private static final AudioFormat FORMAT = new AudioFormat(RadioDsp.RATE, 16, 1, true, false);
        private final RadioDsp.Bed bed = new RadioDsp.Bed();
        private final RadioDsp.Signal signal;
        private final short[] samples = new short[CHUNK];

        private Stream(RadioDsp.Signal signal) {
            this.signal = signal;
        }

        @Override
        public AudioFormat getFormat() {
            return FORMAT;
        }

        @Override
        public ByteBuffer read(int expectedSize) {
            this.bed.run(this.samples, CHUNK, this.signal);
            ByteBuffer buffer = BufferUtils.createByteBuffer(CHUNK * 2).order(ByteOrder.nativeOrder());
            buffer.asShortBuffer().put(this.samples);
            return buffer;
        }

        @Override
        public void close() {
        }
    }
}
