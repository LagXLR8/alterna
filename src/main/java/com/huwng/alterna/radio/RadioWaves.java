package com.huwng.alterna.radio;

import com.huwng.alterna.Config;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * How well a radio at one place is heard at another, in decibels above what the receiver needs. The
 * signal thins out with distance, loses some in every block it has to go through, and takes whichever
 * way costs least: straight on, or bent over a hill or round a corner.
 */
public final class RadioWaves {
    /** Strength at one block. With 25 dB lost per tenfold distance that is about 1200 blocks in the open. */
    private static final float BUDGET = 77.0F;
    private static final float WATER = 8.0F, BEND = 6.0F;
    /** Under water sets only reach each other close by: strength at zero, and what each block takes. */
    private static final float WET_BUDGET = 25.0F, WET_LOSS = 0.42F;
    private static final int SAMPLES = 80;
    /** Blocks nobody has loaded are guessed: rock under the ground, air above. */
    private static final float GUESSED_ROCK = 1.1F;
    public static final float NOTHING = -99.0F;

    private static final Map<BlockState, Float> LOSS = new IdentityHashMap<>();

    /** Runs on the server thread only, for the sake of the cache. */
    public static float margin(ServerLevel level, Vec3 from, Vec3 to, int offset) {
        double distance = Math.max(1.0, from.distanceTo(to));
        float budget = BUDGET + 25.0F * (float) Math.log10(Config.RADIO_RANGE.get());
        if (level.dimension() == Level.NETHER) budget -= 10.0F; // everything there glows and hums
        if (offset > 0) budget -= offset == 1 ? 5.0F : 12.0F;
        if (budget - spread(distance) < -4.0F) return NOTHING;
        boolean wet = underWater(level, from) && underWater(level, to);

        float best = NOTHING;
        if (wet) {
            float strength = WET_BUDGET - WET_LOSS * (float) distance - (offset > 0 ? 5.0F * offset : 0.0F);
            best = strength - blocked(level, from, to, true, strength + 6.0F);
        }
        best = Math.max(best, way(level, budget, best, from, to));
        if (best < budget - spread(distance) - 1.0F) { // something is in the way
            Vec3 middle = from.lerp(to, 0.5);
            double top = Math.max(from.y, to.y);
            best = Math.max(best, way(level, budget, best, from, new Vec3(middle.x, top + 10.0, middle.z), to));
            best = Math.max(best, way(level, budget, best, from, new Vec3(middle.x, top + 32.0, middle.z), to));
            best = Math.max(best, way(level, budget, best, from, new Vec3(from.x, top + 24.0, from.z), new Vec3(to.x, top + 24.0, to.z), to));
            // up a shaft and along, or along and down one
            best = Math.max(best, way(level, budget, best, from, new Vec3(to.x, from.y, to.z), to));
            best = Math.max(best, way(level, budget, best, from, new Vec3(from.x, to.y, from.z), to));
            best = Math.max(best, way(level, budget, best, from, new Vec3(to.x, middle.y, from.z), to));
            best = Math.max(best, way(level, budget, best, from, new Vec3(from.x, middle.y, to.z), to));
        }
        if (!wet) {
            if (level.isThundering()) best -= 4.0F;
            else if (level.isRaining()) best -= 2.0F;
        }
        // Waves that arrive by several ways add up or cancel out, a step to the side can change it.
        return best + 2.6F * patches(from.scale(0.45)) * patches(to.scale(0.45).add(31.0, 7.0, 13.0)) * 2.0F;
    }

    public static boolean underWater(Level level, Vec3 pos) {
        return level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER);
    }

    private static float spread(double distance) {
        return 25.0F * (float) Math.log10(Math.max(1.0, distance));
    }

    private static float way(ServerLevel level, float budget, float best, Vec3... points) {
        double length = 0.0;
        for (int i = 1; i < points.length; i++) length += points[i - 1].distanceTo(points[i]);
        float left = budget - spread(length) - BEND * (points.length - 2);
        for (int i = 1; i < points.length && left > best; i++) left -= blocked(level, points[i - 1], points[i], false, left - best);
        return left;
    }

    /** What the blocks between two points take away; gives up once that is more than enough. */
    private static float blocked(ServerLevel level, Vec3 from, Vec3 to, boolean freeWater, float enough) {
        double length = from.distanceTo(to);
        int count = Mth.clamp(Mth.ceil(length), 1, SAMPLES);
        float each = (float) (length / count), sum = 0.0F;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunk chunk = null;
        int cx = 0, cz = 0;
        boolean known = false;
        for (int i = 0; i < count && sum < enough; i++) {
            double t = (i + 0.5) / count;
            pos.set(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z));
            int x = pos.getX() >> 4, z = pos.getZ() >> 4;
            if (!known || x != cx || z != cz) {
                chunk = level.getChunkSource().getChunkNow(x, z);
                cx = x;
                cz = z;
                known = true;
            }
            if (chunk == null) {
                if (pos.getY() < level.getSeaLevel() - 4) sum += GUESSED_ROCK * each;
            } else if (!level.isOutsideBuildHeight(pos)) {
                BlockState state = chunk.getBlockState(pos);
                if (!state.isAir() && !(freeWater && state.getFluidState().is(FluidTags.WATER) && !state.canOcclude())) sum += LOSS.computeIfAbsent(state, RadioWaves::loss) * each;
            }
        }
        return sum;
    }

    private static float loss(BlockState state) {
        float loss = 0.05F;
        SoundType sound = state.getSoundType();
        if (state.getBlock() instanceof LeavesBlock) loss = 0.12F;
        else if (state.canOcclude()) {
            if (sound == SoundType.METAL || sound == SoundType.COPPER || sound == SoundType.NETHERITE_BLOCK || sound == SoundType.ANVIL || sound == SoundType.IRON) loss = 9.0F;
            else if (sound == SoundType.WOOL || sound == SoundType.SNOW) loss = 0.15F;
            else if (sound == SoundType.WOOD || sound == SoundType.BAMBOO_WOOD || sound == SoundType.CHERRY_WOOD || sound == SoundType.NETHER_WOOD) loss = 0.35F;
            else if (sound == SoundType.GRASS || sound == SoundType.GRAVEL || sound == SoundType.SAND) loss = 0.8F;
            else if (sound == SoundType.GLASS) loss = 0.15F;
            else if (sound == SoundType.DEEPSLATE || sound == SoundType.DEEPSLATE_BRICKS || sound == SoundType.DEEPSLATE_TILES) loss = 1.4F;
            else loss = 1.15F;
        }
        if (state.getFluidState().is(FluidTags.WATER)) loss = Math.max(loss, WATER);
        else if (state.getFluidState().is(FluidTags.LAVA)) loss = 6.0F;
        return loss;
    }

    /** Smooth noise, -1 to 1. */
    private static float patches(Vec3 p) {
        int x = Mth.floor(p.x), y = Mth.floor(p.y), z = Mth.floor(p.z);
        float fx = (float) Mth.smoothstep(p.x - x), fy = (float) Mth.smoothstep(p.y - y), fz = (float) Mth.smoothstep(p.z - z), sum = 0.0F;
        for (int i = 0; i < 8; i++) {
            int dx = i & 1, dy = i >> 1 & 1, dz = i >> 2;
            long h = Mth.getSeed(x + dx, y + dy, z + dz);
            sum += ((h >> 16 & 255) / 127.5F - 1.0F) * (dx == 0 ? 1.0F - fx : fx) * (dy == 0 ? 1.0F - fy : fy) * (dz == 0 ? 1.0F - fz : fz);
        }
        return sum;
    }

    private RadioWaves() {
    }
}
