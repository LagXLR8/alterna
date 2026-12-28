package com.huwng.alterna.block.frost;

import com.huwng.alterna.worldgen.FrostlaceShelf;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The storm that fills the cave of the Frostlace Shelf from its mouth to the summit. It gets worse with height, and every
 * few minutes it drops for a short while. The same numbers serve server and client.
 */
public final class Blizzard {
    /** The summit, above the water. */
    private static final float SUMMIT = 236;
    /** How strong it is down at the water; at the summit it is 1. */
    private static final float LEAST = 0.45F;
    /** A lull comes once in this many ticks and lasts this long, with as much again for the storm to drop and to rise. */
    private static final int LULL_EVERY = 3600, LULL = 400;
    /** What is left of the storm then. */
    private static final float LULL_LEFT = 0.15F;
    /** How much of it the trees of the side hall take out. */
    private static final float FOREST = 0.4F;
    /** How far overhead and upwind something has to be to give shelter, and how far away the walls of a room may be. */
    private static final int ROOF = 9, LEE = 4, ROOM = 14;

    private Blizzard() {}

    /** 0 at the water, 1 at the summit. */
    public static float height(double y) {
        return Mth.clamp((float) (y - FrostlaceShelf.WATER_Y) / SUMMIT, 0, 1);
    }

    /** How strong the storm is at this height when it blows, 0..1, for anyone out in it. */
    public static float strength(double y) {
        return LEAST + (1 - LEAST) * height(y);
    }

    /** The same right now. */
    public static float strength(double y, long time) {
        return strength(y) * (1 - (1 - LULL_LEFT) * calm(time));
    }

    /** 1 in the middle of a lull, 0 while the storm blows. */
    public static float calm(long time) {
        long round = Math.floorDiv(time, (long) LULL_EVERY);
        int ramp = LULL / 4, room = LULL_EVERY - LULL - 2 * ramp, at = (int) Math.floorMod(time, (long) LULL_EVERY);
        int start = room / 2 + (int) Math.floorMod(round * 7919L, (long) (room / 2)), in = at - start;
        float t = Mth.clamp(Math.min(in, LULL + 2 * ramp - in) / (float) ramp, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Which way the wind blows; it swings about slowly. */
    public static Vec3 wind(long time, float partial) {
        double a = 0.7 + 0.9 * Math.sin((time + partial) * 0.0011) + 0.35 * Math.sin((time + partial) * 0.0047);
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    /** Gusts: mostly near 0, swelling to 1 every ten to twenty seconds. */
    public static float gust(long time, float partial) {
        double t = time + partial, g = 0.5 + 0.5 * Math.sin(t * 0.021 + 1.7 * Math.sin(t * 0.0057));
        return (float) (g * g * g);
    }

    public static boolean inside(Level level, BlockPos pos) {
        return level.getNoiseBiome(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2).is(FrostlaceShelf.BIOME);
    }

    /** Whether anything at all is close overhead, so that no snow falls here. */
    public static boolean roofed(Level level, BlockPos head) {
        BlockPos.MutableBlockPos p = head.mutable();
        for (int i = 1; i <= ROOF; i++) if (closed(level.getBlockState(p.move(0, 1, 0)))) return true;
        return false;
    }

    /** Leaves are no roof. */
    private static boolean closed(BlockState state) {
        return state.blocksMotion() && !state.is(BlockTags.LEAVES);
    }

    /** Whether this is indoors: a roof close overhead and walls most of the way round. An overhang or a gap open to one side is not. */
    public static boolean covered(Level level, BlockPos head) {
        if (!roofed(level, head)) return false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int walls = 0;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            for (int far = 1; far <= ROOM; far++) {
                if (!level.getBlockState(p.set(head.getX() + Math.round(Math.cos(a) * far), head.getY(), head.getZ() + Math.round(Math.sin(a) * far))).blocksMotion()) continue;
                walls++;
                break;
            }
        }
        return walls >= 6;
    }

    /** Whether a wall stands close by on the side the wind comes from. */
    public static boolean inLee(Level level, Vec3 eye, Vec3 wind) {
        for (int i = 1; i <= LEE; i++) if (level.getBlockState(BlockPos.containing(eye.subtract(wind.scale(i)))).blocksMotion()) return true;
        return false;
    }

    /** What of the storm reaches this creature: nothing indoors, less behind a wall. */
    public static float exposure(Entity entity) {
        Level level = entity.level();
        if (entity.getEyeY() < FrostlaceShelf.WATER_Y || !inside(level, entity.blockPosition()) || covered(level, BlockPos.containing(entity.getEyePosition()))) return 0;
        long time = level.getGameTime();
        float s = strength(entity.getY(), time);
        if (entity instanceof Player player) s *= 1 - FOREST * StormCave.of(player).forest(player.getX(), player.getZ());
        return inLee(level, entity.getEyePosition(), wind(time, 0)) ? s * 0.55F : s;
    }
}
