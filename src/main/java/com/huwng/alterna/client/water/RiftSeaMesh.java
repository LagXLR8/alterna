package com.huwng.alterna.client.water;

import com.huwng.alterna.worldgen.FungiteBay;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Where the open surface of the rift sea is around the camera, read from the blocks a few chunks
 * at a time, together with the light that falls on it. Only a true surface counts, so shores,
 * islands and dry shafts dug below sea level stay out.
 */
final class RiftSeaMesh {
    interface Sink {
        /** One corner, relative to the origin; light 0..240 each. */
        void vertex(float x, float z, int blockLight, int skyLight);
    }

    private static final int Y = FungiteBay.WATER_Y;
    private static final int SCANS_PER_TICK = 24;

    /** rows[z] bit x = open water; light at every fourth block, 5 x 5 corners, block | sky << 8. */
    private record Tile(short[] rows, int[] light, int count) {
        boolean same(Tile o) {
            return o != null && this.count == o.count && Arrays.equals(this.rows, o.rows) && Arrays.equals(this.light, o.light);
        }
    }

    private static final Tile NOTHING = new Tile(new short[16], new int[25], 0);

    private final Long2ObjectOpenHashMap<Tile> tiles = new Long2ObjectOpenHashMap<>();
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private int radius, centerX, centerZ, cursor;
    private long lastTick = Long.MIN_VALUE;
    private boolean fresh = true;
    boolean dirty;
    int originX, originZ;

    void clear() {
        this.tiles.clear();
        this.fresh = true;
        this.dirty = true;
    }

    /** Reads on around the camera, at most once a tick; the very first look is taken in full. */
    void update(ClientLevel level, double camX, double camZ, int radius) {
        long tick = level.getGameTime();
        if (tick == this.lastTick) return;
        boolean away = Math.abs(tick - this.lastTick) > 100;
        this.lastTick = tick;
        int cx = (int) Math.floor(camX) >> 4, cz = (int) Math.floor(camZ) >> 4;
        if (away || Math.abs(cx - this.centerX) > 4 || Math.abs(cz - this.centerZ) > 4) this.fresh = true;
        if (cx != this.centerX || cz != this.centerZ || radius != this.radius) {
            this.centerX = cx;
            this.centerZ = cz;
            this.radius = radius;
            this.dirty = true;
            this.tiles.long2ObjectEntrySet().removeIf(e -> Math.abs(ChunkPos.getX(e.getLongKey()) - cx) > radius || Math.abs(ChunkPos.getZ(e.getLongKey()) - cz) > radius);
        }
        int side = radius * 2 + 1, all = side * side;
        for (int n = this.fresh ? all : Math.min(all, SCANS_PER_TICK); n > 0; n--) {
            this.cursor = (this.cursor + 1) % all;
            int x = cx - radius + this.cursor % side, z = cz - radius + this.cursor / side;
            long key = ChunkPos.pack(x, z);
            Tile now = this.scan(level, x, z);
            if (!now.same(this.tiles.get(key))) {
                this.tiles.put(key, now);
                this.dirty = true;
            }
        }
        this.fresh = false;
    }

    private Tile scan(ClientLevel level, int cx, int cz) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null) return NOTHING;
        int index = chunk.getSectionIndex(Y);
        if (index < 0 || index >= chunk.getSectionsCount()) return NOTHING;
        LevelChunkSection section = chunk.getSection(index);
        if (section.hasOnlyAir() || !section.maybeHas(s -> s.getFluidState().is(FluidTags.WATER))) return NOTHING;
        short[] rows = new short[16];
        int count = 0;
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                if (!section.getBlockState(x, Y & 15, z).getFluidState().is(FluidTags.WATER)) continue;
                BlockState above = section.getBlockState(x, (Y & 15) + 1, z);
                // where a waterfall comes down there is more water on top, which is fine
                if (above.canOcclude() && above.getFluidState().isEmpty()) continue;
                rows[z] |= (short) (1 << x);
                count++;
            }
        }
        if (count == 0) return NOTHING;
        int[] light = new int[25];
        for (int k = 0; k < 25; k++) {
            int block = 0, sky = 0;
            for (int d = 0; d < 4; d++) { // the brightest of the four blocks at the corner: rock beside the shore is dark
                this.pos.set((cx << 4) + k % 5 * 4 - (d & 1), Y + 1, (cz << 4) + k / 5 * 4 - (d >> 1));
                block = Math.max(block, level.getBrightness(LightLayer.BLOCK, this.pos));
                sky = Math.max(sky, level.getBrightness(LightLayer.SKY, this.pos));
            }
            light[k] = block << 4 | sky << 12;
        }
        return new Tile(rows, light, count);
    }

    /** Hands out all quads, four corners each, and returns how many there are. */
    int build(Sink sink) {
        this.dirty = false;
        this.originX = this.centerX << 4;
        this.originZ = this.centerZ << 4;
        int quads = 0;
        for (var e : this.tiles.long2ObjectEntrySet()) {
            Tile t = e.getValue();
            if (t.count == 0) continue;
            int bx = (ChunkPos.getX(e.getLongKey()) << 4) - this.originX, bz = (ChunkPos.getZ(e.getLongKey()) << 4) - this.originZ;
            if (t.count == 256 && uniform(t.light)) {
                quads += quad(sink, t, bx, bz, 0, 0, 16, 16);
                continue;
            }
            for (int cz = 0; cz < 16; cz += 4) {
                for (int cx = 0; cx < 16; cx += 4) {
                    int full = 0xF << cx;
                    if ((t.rows[cz] & t.rows[cz + 1] & t.rows[cz + 2] & t.rows[cz + 3] & full) == full) {
                        quads += quad(sink, t, bx, bz, cx, cz, 4, 4);
                        continue;
                    }
                    for (int z = cz; z < cz + 4; z++) {
                        for (int x = cx; x < cx + 4; x++) {
                            int from = x;
                            while (x < cx + 4 && (t.rows[z] >> x & 1) != 0) x++;
                            if (x > from) quads += quad(sink, t, bx, bz, from, z, x - from, 1);
                        }
                    }
                }
            }
        }
        return quads;
    }

    private static boolean uniform(int[] light) {
        for (int k = 1; k < light.length; k++) if (light[k] != light[0]) return false;
        return true;
    }

    private static int quad(Sink sink, Tile t, int bx, int bz, int x, int z, int w, int l) {
        corner(sink, t, bx, bz, x, z);
        corner(sink, t, bx, bz, x, z + l);
        corner(sink, t, bx, bz, x + w, z + l);
        corner(sink, t, bx, bz, x + w, z);
        return 1;
    }

    private static void corner(Sink sink, Tile t, int bx, int bz, int x, int z) {
        int i = Math.min(3, x >> 2), j = Math.min(3, z >> 2), fx = x - i * 4, fz = z - j * 4, k = j * 5 + i;
        int block = 0, sky = 0;
        for (int d = 0; d < 4; d++) {
            int weight = ((d & 1) == 0 ? 4 - fx : fx) * ((d >> 1) == 0 ? 4 - fz : fz), l = t.light[k + (d & 1) + (d >> 1) * 5];
            block += (l & 0xFF) * weight;
            sky += (l >> 8 & 0xFF) * weight;
        }
        sink.vertex(bx + x, bz + z, block >> 4, sky >> 4);
    }
}
