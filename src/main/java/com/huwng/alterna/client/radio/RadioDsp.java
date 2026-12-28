package com.huwng.alterna.client.radio;

import java.util.Random;

/**
 * What an FM set does to sound, 48000 samples a second, one channel. Knows nothing of the game, so it
 * can be listened to without it.
 * <p>
 * The one number that matters is the margin: how far, in decibels, the signal is above what the set
 * needs. FM is all or nothing: well above it there is hardly any noise, close to it the noise starts to
 * crackle, and below it swallows the voice within a few decibels.
 */
final class RadioDsp {
    static final int RATE = 48000;

    /** What one set receives right now. Written by the game, read by the sound threads. */
    static final class Signal {
        /** A carrier is there, or the owner is turning the knob and the squelch is held open. */
        volatile boolean open;
        volatile float margin = -20.0F;
        /** Steps between what the set is tuned to and what is being sent, 0 to 2. */
        volatile int offset;
        /** Second sender on the same channel: 0 none, 1 as strong as the first. */
        volatile float jam;
        volatile boolean underWater;
        /** A sender without a voice that only keys a tone. */
        volatile boolean tone;
        /** The volume knob, 0 to 1. */
        volatile float gain = 0.5F;
        /** Counts lightning strikes; every change is a crack. */
        volatile int cracks;
        volatile float crackSize;
    }

    /** How much of the sound is noise, 0 to 1. */
    static float noise(float margin) {
        return 1.0F / (1.0F + (float) Math.exp((margin - 5.0F) / 2.1F));
    }

    /** Second order filter, the usual cookbook ones. */
    static final class Filter {
        private final double b0, b1, b2, a1, a2;
        private double x1, x2, y1, y2;

        Filter(boolean low, double frequency, double q) {
            double w = 2.0 * Math.PI * frequency / RATE, cos = Math.cos(w), alpha = Math.sin(w) / (2.0 * q), a0 = 1.0 + alpha;
            double edge = low ? 1.0 - cos : 1.0 + cos;
            this.b0 = edge / 2.0 / a0;
            this.b1 = (low ? edge : -edge) / a0;
            this.b2 = this.b0;
            this.a1 = -2.0 * cos / a0;
            this.a2 = (1.0 - alpha) / a0;
        }

        double run(double x) {
            double y = this.b0 * x + this.b1 * this.x1 + this.b2 * this.x2 - this.a1 * this.y1 - this.a2 * this.y2;
            this.x2 = this.x1;
            this.x1 = x;
            this.y2 = this.y1;
            this.y1 = y + 1.0E-20;
            return y;
        }
    }

    /** The small loudspeaker: nothing below 350 Hz, little above 3000, and a honk of its own. */
    private static final class Speaker {
        private final Filter high = new Filter(false, 380.0, 0.8), high2 = new Filter(false, 300.0, 0.7);
        private final Filter low = new Filter(true, 3000.0, 1.1), low2 = new Filter(true, 3400.0, 0.7);
        private final Filter honk = new Filter(true, 1500.0, 2.2), honkLow = new Filter(false, 1100.0, 0.7);
        private final Filter wet = new Filter(true, 620.0, 0.8), wet2 = new Filter(true, 800.0, 0.7);
        private double muffled;

        double run(double x, boolean underWater) {
            double y = this.low2.run(this.low.run(this.high2.run(this.high.run(x))));
            y += 0.35 * this.honkLow.run(this.honk.run(y));
            this.muffled += ((underWater ? 1.0 : 0.0) - this.muffled) * 0.0005;
            double dull = this.wet2.run(this.wet.run(y)) * 1.9;
            return y + (dull - y) * this.muffled;
        }
    }

    private static short clip(double x) {
        // soft up to full scale, so that nothing ever clicks for the wrong reason
        return (short) Math.round(32000.0 * Math.tanh(x));
    }

    /** One voice on its way through one set. */
    static final class Voice {
        private final Speaker speaker = new Speaker();
        private final Filter body = new Filter(false, 260.0, 0.7), top = new Filter(true, 3200.0, 0.7), treble = new Filter(false, 1200.0, 0.6);
        private final Random random = new Random();
        private double level = 0.02, gate = 1.0, phase, wobble;
        private boolean lost;
        private int untilChange;

        short[] run(short[] in, Signal signal) {
            short[] out = new short[in.length];
            float margin = signal.margin;
            double noise = noise(margin), kept = Math.pow(1.0 - noise, 0.8);
            int offset = signal.offset;
            double jam = signal.jam;
            // chance that a syllable is gone altogether
            double loss = Math.clamp((5.0 - margin) / 9.0, 0.0, 0.85) + jam * 0.35;
            boolean underWater = signal.underWater;
            for (int i = 0; i < in.length; i++) {
                double x = in[i] / 32768.0;
                x = this.top.run(this.body.run(x));
                // the microphone turns itself up for a quiet voice, and slowly
                double loud = Math.abs(x);
                this.level += (loud - this.level) * (loud > this.level ? 0.004 : 0.00003);
                x *= Math.min(0.42 / Math.max(this.level, 0.004), 14.0);
                // FM sends treble louder, and the sender cuts off what is too loud
                x = Math.tanh(1.5 * (x + 0.6 * this.treble.run(x))) * 0.8;
                if (offset > 0) {
                    // next to the channel: one side of every swing falls out of the receiver
                    double edge = offset == 1 ? 0.34 : 0.13;
                    x = x > edge ? edge - (x - edge) * 0.9 : x;
                    x = Math.tanh(x * (offset == 1 ? 1.7 : 3.2));
                    x += this.random.nextGaussian() * Math.abs(x) * (offset == 1 ? 0.22 : 0.75);
                }
                if (jam > 0.0) {
                    this.phase += 2.0 * Math.PI * (430.0 + 90.0 * Math.sin(this.wobble * 5.0)) / RATE;
                    x *= 1.0 - jam * 0.5 * (1.0 + Math.sin(this.phase));
                }
                this.wobble += 2.0 * Math.PI * 0.7 / RATE;
                if (underWater) x *= 0.8 + 0.2 * Math.sin(this.wobble) * Math.sin(this.wobble * 2.7);
                if (--this.untilChange <= 0) {
                    this.lost = this.random.nextDouble() < loss;
                    this.untilChange = (int) (RATE * (0.02 + 0.09 * this.random.nextDouble()));
                }
                this.gate += ((this.lost ? 0.03 : 1.0) - this.gate) * 0.006;
                out[i] = clip(this.speaker.run(x, underWater) * kept * this.gate * 1.3 * signal.gain);
            }
            return out;
        }
    }

    /** Everything a set gives off besides the voice: hiss, crackle, whistles, thunder. */
    static final class Bed {
        private static final String MORSE = ".- .-.. - . .-. -. .-   ";
        private final Speaker speaker = new Speaker();
        private final Random random = new Random();
        private double shown, margin = -20.0, spike, flutter, flutterTo, whistle, beat, tone, key, crack, crackle;
        private int untilFlutter, cracks = -1;
        private long time;

        void run(short[] out, int length, Signal signal) {
            boolean open = signal.open;
            float target = signal.margin;
            if (!open && this.shown < 0.0005) this.margin = target; // no memory of the last call
            double jam = signal.jam;
            int offset = signal.offset;
            if (this.cracks != signal.cracks) {
                if (this.cracks >= 0) this.crack = signal.crackSize;
                this.cracks = signal.cracks;
            }
            for (int i = 0; i < length; i++) {
                this.shown += ((open ? 1.0 : 0.0) - this.shown) * (open ? 0.004 : 0.002);
                this.margin += (target - this.margin) * 0.0006;
                if (--this.untilFlutter <= 0) {
                    this.flutterTo = this.random.nextGaussian() * 1.7;
                    this.untilFlutter = (int) (RATE * (0.03 + 0.12 * this.random.nextDouble()));
                }
                this.flutter += (this.flutterTo - this.flutter) * 0.0009;
                double here = this.margin + this.flutter, noise = noise((float) here);
                double x = this.random.nextGaussian() * (0.011 + 0.36 * noise + 0.05 * offset);
                // around the threshold the noise comes in single clicks
                double clicks = 34.0 * Math.exp(-(here - 6.5) * (here - 6.5) / 22.0) + offset * 14.0;
                if (this.random.nextDouble() < clicks / RATE) this.spike = (this.random.nextBoolean() ? 1.0 : -1.0) * (0.7 + 1.3 * this.random.nextDouble());
                x += this.spike;
                this.spike *= 0.93;
                if (jam > 0.0) {
                    // two carriers beat against each other
                    this.beat += 2.0 * Math.PI * 0.13 / RATE;
                    this.whistle += 2.0 * Math.PI * (930.0 + 260.0 * Math.sin(this.beat) + 40.0 * this.flutter) / RATE;
                    x += jam * (0.16 * Math.sin(this.whistle) + 0.05 * Math.sin(2.0 * this.whistle));
                }
                if (signal.tone) {
                    boolean down = keyed(this.time);
                    this.key += ((down ? 1.0 : 0.0) - this.key) * 0.006;
                    this.tone += 2.0 * Math.PI * 760.0 / RATE;
                    x += this.key * 0.34 * Math.sin(this.tone) * (1.0 - noise);
                }
                this.time++;
                x *= this.shown;
                // lightning gets through even a closed squelch
                if (this.crack > 0.001) {
                    if (this.random.nextDouble() < 0.012) this.crackle = this.random.nextGaussian() * 2.6;
                    this.crackle *= 0.985;
                    x += (this.crackle + this.random.nextGaussian() * 0.5) * this.crack;
                    this.crack *= 0.99990;
                }
                out[i] = clip(this.speaker.run(x, signal.underWater) * 0.8 * signal.gain);
            }
        }

        private static boolean keyed(long time) {
            int dot = (int) (0.085 * RATE), length = 0;
            for (int i = 0; i < MORSE.length(); i++) length += units(MORSE.charAt(i));
            int at = (int) (time / dot % length);
            for (int i = 0; i < MORSE.length(); i++) {
                char c = MORSE.charAt(i);
                int units = units(c);
                if (at < units) return c != ' ' && at < units - 1;
                at -= units;
            }
            return false;
        }

        private static int units(char c) {
            return c == '.' ? 2 : c == '-' ? 4 : 2;
        }
    }

    private RadioDsp() {
    }
}
