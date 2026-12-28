package com.huwng.alterna.worldgen.sea;

/**
 * Gradient noise for the deep sea. GiantCrackParams.hashNoise() barely changes along the world's Z axis,
 * which drew the old sea floor as straight stripes; nothing under the sea uses it any more.
 */
final class SeaNoise {
    private SeaNoise() {}

    static long mix(long z) {
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    static long hash(int x, int y, int z, long seed) {
        return mix(seed ^ (x * 0x632BE59BD9B4E019L) ^ mix((y * 0x9E3779B97F4A7C15L) ^ ((long) z * 0x85157AF5L << 20)));
    }

    /** 0..1, different for every block. */
    static float at(int x, int y, int z, long seed) {
        return (hash(x, y, z, seed) >>> 40) / (float) 0x1000000;
    }

    private static double grad3(int x, int y, int z, long seed, double fx, double fy, double fz) {
        return switch ((int) (hash(x, y, z, seed) >>> 60)) {
            case 0, 12 -> fx + fy;
            case 1, 13 -> -fx + fy;
            case 2 -> fx - fy;
            case 3 -> -fx - fy;
            case 4 -> fx + fz;
            case 5 -> -fx + fz;
            case 6 -> fx - fz;
            case 7 -> -fx - fz;
            case 8 -> fy + fz;
            case 9, 14 -> -fy + fz;
            case 10 -> fy - fz;
            default -> -fy - fz;
        };
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Smooth 3D noise, about -0.8..0.8. */
    static double noise(double x, double y, double z, long seed, double scale) {
        x /= scale;
        y /= scale;
        z /= scale;
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double a = x - x0, b = y - y0, c = z - z0, u = fade(a), v = fade(b), w = fade(c);
        double low = lerp(lerp(grad3(x0, y0, z0, seed, a, b, c), grad3(x0 + 1, y0, z0, seed, a - 1, b, c), u),
                lerp(grad3(x0, y0 + 1, z0, seed, a, b - 1, c), grad3(x0 + 1, y0 + 1, z0, seed, a - 1, b - 1, c), u), v);
        double high = lerp(lerp(grad3(x0, y0, z0 + 1, seed, a, b, c - 1), grad3(x0 + 1, y0, z0 + 1, seed, a - 1, b, c - 1), u),
                lerp(grad3(x0, y0 + 1, z0 + 1, seed, a, b - 1, c - 1), grad3(x0 + 1, y0 + 1, z0 + 1, seed, a - 1, b - 1, c - 1), u), v);
        return lerp(low, high, w);
    }

    private static double grad2(int x, int z, long seed, double fx, double fz) {
        long h = mix(mix(seed ^ (x * 0x632BE59BD9B4E019L)) ^ (z * 0x85157AF5L));
        return switch ((int) (h >>> 61)) {
            case 0 -> fx;
            case 1 -> -fx;
            case 2 -> fz;
            case 3 -> -fz;
            case 4 -> 0.7071 * (fx + fz);
            case 5 -> 0.7071 * (fx - fz);
            case 6 -> 0.7071 * (-fx + fz);
            default -> 0.7071 * (-fx - fz);
        };
    }

    /** Smooth 2D noise, about -0.9..0.9. */
    static double noise(double x, double z, long seed, double scale) {
        x /= scale;
        z /= scale;
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double a = x - x0, c = z - z0, u = fade(a), w = fade(c);
        return lerp(lerp(grad2(x0, z0, seed, a, c), grad2(x0 + 1, z0, seed, a - 1, c), u),
                lerp(grad2(x0, z0 + 1, seed, a, c - 1), grad2(x0 + 1, z0 + 1, seed, a - 1, c - 1), u), w) * 1.5;
    }

    /** Three octaves of the 2D noise. */
    static double fbm(double x, double z, long seed, double scale) {
        return noise(x, z, seed, scale) * 0.6 + noise(x, z, seed + 1, scale * 0.5) * 0.28 + noise(x, z, seed + 2, scale * 0.24) * 0.14;
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    static double smooth(double e0, double e1, double v) {
        double t = clamp((v - e0) / (e1 - e0), 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double sq(double v) {
        return v * v;
    }
}
