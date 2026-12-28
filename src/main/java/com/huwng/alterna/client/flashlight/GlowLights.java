package com.huwng.alterna.client.flashlight;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Small coloured lights that shine to all sides, drawn along with the flashlights. What they can see is
 * worked out per block on the processor, one little cube of blocks for each light, so their light stays
 * in the room they lie in.
 */
public final class GlowLights {
    static final int MAX = 24;
    /** Blocks along each side of the cube round a light, and how the cubes are laid out in the picture. */
    private static final int SIDE = 20, ACROSS = 5, DOWN = 4, TILE_W = SIDE * ACROSS, TILE_H = SIDE * DOWN, TILES_ACROSS = 6;
    private static final int LOOK_AGAIN = 10, LOOKS_PER_FRAME = 6;

    private static final class Light {
        final int id;
        double x, y, z;
        float red, green, blue, range, strength;
        boolean blocked, seen;
        int tile = -1, originX, originY, originZ;
        double lookedX = Double.NaN, lookedY, lookedZ;
        long lookedAt;

        Light(int id) {
            this.id = id;
        }
    }

    private static final Int2ObjectMap<Light> LIGHTS = new Int2ObjectOpenHashMap<>();
    private static final List<Light> SHINING = new ArrayList<>();
    private static final boolean[] TAKEN = new boolean[MAX];
    private static @Nullable GpuTexture texture;
    private static @Nullable GpuTextureView view;
    private static @Nullable ByteBuffer pixels;
    private static @Nullable ClientLevel level;

    private GlowLights() {
    }

    static void addSize(Std140SizeCalculator size) {
        size.putVec4();
        for (int i = 0; i < MAX * 3; i++) size.putVec4();
    }

    /** To be called for every light, every frame. Something small and short-lived does without shadows. */
    public static void add(int id, Vec3 at, int rgb, float strength, float range, boolean shadows) {
        Light light = LIGHTS.get(id);
        if (light == null) LIGHTS.put(id, light = new Light(id));
        light.seen = true;
        light.x = at.x;
        light.y = at.y;
        light.z = at.z;
        float r = (rgb >> 16 & 255) / 255.0F, g = (rgb >> 8 & 255) / 255.0F, b = (rgb & 255) / 255.0F;
        light.red = r * r;
        light.green = g * g;
        light.blue = b * b;
        light.strength = strength;
        light.range = range;
        light.blocked = shadows;
    }

    static boolean any() {
        return !SHINING.isEmpty();
    }

    static float brightest() {
        return SHINING.isEmpty() ? 0.0F : 1.0F;
    }

    /** With all lights of the frame known: picks the nearest, and looks round from those that moved. */
    static void choose(ClientLevel now, Vec3 eye) {
        if (now != level) {
            level = now;
            LIGHTS.clear();
            java.util.Arrays.fill(TAKEN, false);
        }
        SHINING.clear();
        LIGHTS.values().removeIf(light -> {
            boolean gone = !light.seen;
            light.seen = false;
            if (gone && light.tile >= 0) TAKEN[light.tile] = false;
            return gone;
        });
        SHINING.addAll(LIGHTS.values());
        if (SHINING.size() > MAX) {
            SHINING.sort(Comparator.comparingDouble(light -> eye.distanceToSqr(light.x, light.y, light.z)));
            for (Light light : SHINING.subList(MAX, SHINING.size())) {
                if (light.tile >= 0) TAKEN[light.tile] = false;
                light.tile = -1;
                light.lookedX = Double.NaN;
            }
            SHINING.subList(MAX, SHINING.size()).clear();
        }
        int looks = 0;
        for (Light light : SHINING) {
            if (!light.blocked) continue;
            if (light.tile < 0) {
                for (int i = 0; i < MAX; i++) {
                    if (TAKEN[i]) continue;
                    TAKEN[i] = true;
                    light.tile = i;
                    break;
                }
                light.lookedX = Double.NaN;
            }
            boolean blind = Double.isNaN(light.lookedX);
            double moved = blind ? 9.0 : Mth.square(light.x - light.lookedX) + Mth.square(light.y - light.lookedY) + Mth.square(light.z - light.lookedZ);
            if (!blind && (moved < 0.02 && now.getGameTime() - light.lookedAt < LOOK_AGAIN + light.tile % 5 || looks >= LOOKS_PER_FRAME)) continue;
            looks++;
            look(now, light);
        }
    }

    private static final boolean[] SOLID = new boolean[SIDE * SIDE * SIDE];

    private static int cell(int x, int y, int z) {
        return (y * SIDE + z) * SIDE + x;
    }

    /** Which blocks a light can see. Red is what it sees, green where there is air at all, so that walls do not count as dark. */
    private static void look(ClientLevel level, Light light) {
        light.lookedX = light.x;
        light.lookedY = light.y;
        light.lookedZ = light.z;
        light.lookedAt = level.getGameTime();
        int half = SIDE / 2;
        light.originX = Mth.floor(light.x) - half;
        light.originY = Mth.floor(light.y) - half;
        light.originZ = Mth.floor(light.z) - half;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y < SIDE; y++) {
            for (int z = 0; z < SIDE; z++) {
                for (int x = 0; x < SIDE; x++) {
                    BlockState state = level.getBlockState(at.set(light.originX + x, light.originY + y, light.originZ + z));
                    SOLID[cell(x, y, z)] = !state.isAir() && state.getLightDampening() >= 15;
                }
            }
        }
        if (pixels == null) pixels = ByteBuffer.allocateDirect(TILE_W * TILE_H * 4).order(ByteOrder.nativeOrder());
        double lx = light.x - light.originX, ly = light.y - light.originY, lz = light.z - light.originZ;
        double reach = Mth.square(light.range + 1.5);
        for (int y = 0; y < SIDE; y++) {
            int tileX = y % ACROSS * SIDE, tileY = y / ACROSS * SIDE;
            for (int z = 0; z < SIDE; z++) {
                for (int x = 0; x < SIDE; x++) {
                    boolean air = !SOLID[cell(x, y, z)];
                    double dx = x + 0.5 - lx, dy = y + 0.5 - ly, dz = z + 0.5 - lz;
                    boolean lit = air && dx * dx + dy * dy + dz * dz < reach && free(lx, ly, lz, x + 0.5, y + 0.5, z + 0.5);
                    pixels.putInt(((tileY + z) * TILE_W + tileX + x) * 4, 0xFF000000 | (air ? 0xFF00 : 0) | (lit ? 0xFF : 0));
                }
            }
        }
        if (texture == null) {
            texture = RenderSystem.getDevice().createTexture("Alterna Glow Lights", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, TextureFormat.RGBA8,
                    TILE_W * TILES_ACROSS, TILE_H * ((MAX + TILES_ACROSS - 1) / TILES_ACROSS), 1, 1);
            view = RenderSystem.getDevice().createTextureView(texture);
        }
        pixels.clear();
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, pixels, NativeImage.Format.RGBA, 0, 0, light.tile % TILES_ACROSS * TILE_W, light.tile / TILES_ACROSS * TILE_H, TILE_W, TILE_H);
    }

    /** Walks from block to block between two places; the first and the last do not count. */
    private static boolean free(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        int x = Mth.floor(fromX), y = Mth.floor(fromY), z = Mth.floor(fromZ), endX = Mth.floor(toX), endY = Mth.floor(toY), endZ = Mth.floor(toZ);
        double dx = toX - fromX, dy = toY - fromY, dz = toZ - fromZ;
        int sx = dx > 0.0 ? 1 : -1, sy = dy > 0.0 ? 1 : -1, sz = dz > 0.0 ? 1 : -1;
        double stepX = dx == 0.0 ? 1.0E9 : Math.abs(1.0 / dx), stepY = dy == 0.0 ? 1.0E9 : Math.abs(1.0 / dy), stepZ = dz == 0.0 ? 1.0E9 : Math.abs(1.0 / dz);
        double nextX = stepX * (dx > 0.0 ? x + 1 - fromX : fromX - x), nextY = stepY * (dy > 0.0 ? y + 1 - fromY : fromY - y), nextZ = stepZ * (dz > 0.0 ? z + 1 - fromZ : fromZ - z);
        for (int i = 0; i < SIDE * 3; i++) {
            if (x == endX && y == endY && z == endZ) return true;
            if (i > 0 && SOLID[cell(x, y, z)]) return false;
            if (nextX < nextY && nextX < nextZ) {
                x += sx;
                nextX += stepX;
            } else if (nextY < nextZ) {
                y += sy;
                nextY += stepY;
            } else {
                z += sz;
                nextZ += stepZ;
            }
            if ((x | y | z) < 0 || x >= SIDE || y >= SIDE || z >= SIDE) return true;
        }
        return true;
    }

    static GpuTextureView view(GpuTextureView otherwise) {
        return view == null ? otherwise : view;
    }

    static void write(Std140Builder out, Vec3 eye) {
        out.putVec4(SHINING.size(), SIDE, 0.0F, 0.0F);
        for (int i = 0; i < MAX; i++) {
            if (i >= SHINING.size()) {
                for (int k = 0; k < 3; k++) out.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
                continue;
            }
            Light light = SHINING.get(i);
            out.putVec4((float) (light.x - eye.x), (float) (light.y - eye.y), (float) (light.z - eye.z), light.range);
            out.putVec4(light.red * light.strength, light.green * light.strength, light.blue * light.strength, light.blocked ? light.tile : -1.0F);
            out.putVec4((float) (light.originX - eye.x), (float) (light.originY - eye.y), (float) (light.originZ - eye.z), 0.0F);
        }
    }
}
