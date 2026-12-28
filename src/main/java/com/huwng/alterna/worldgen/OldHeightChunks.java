package com.huwng.alterna.worldgen;

import java.util.Arrays;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.LevelHeightAccessor;

/**
 * Chunks remember the world's lowest section ("yPos") they were saved with, and
 * some of their data is stored relative to it. When the world's min_y changes,
 * vanilla reads that data at the wrong height: heightmaps turn to garbage and
 * post-processing marks can run past the end of the section array, which makes
 * the chunk fail to load. This shifts everything to the new range first.
 *
 * Chunks saved with the current height are left alone, so this costs one lookup.
 */
public final class OldHeightChunks {
    private static final int CARVING_LONGS_PER_SECTION = 16 * 256 / 64;

    private OldHeightChunks() {
    }

    public static void upgrade(LevelHeightAccessor level, CompoundTag chunk) {
        int newMin = level.getMinSectionY();
        int oldMin = chunk.getIntOr("yPos", newMin);
        if (oldMin == newMin) {
            return;
        }
        int shift = newMin - oldMin;

        // Vanilla rebuilds missing heightmaps from the blocks.
        chunk.remove("Heightmaps");

        ListTag oldMarks = chunk.getListOrEmpty("PostProcessing");
        if (!oldMarks.isEmpty()) {
            ListTag marks = new ListTag();
            for (int i = 0; i < level.getSectionsCount(); i++) {
                int old = i + shift;
                marks.add(old >= 0 && old < oldMarks.size() ? oldMarks.getListOrEmpty(old) : new ListTag());
            }
            chunk.put("PostProcessing", marks);
        }

        chunk.getLongArray("carving_mask").ifPresent(mask -> {
            int offset = shift * CARVING_LONGS_PER_SECTION;
            if (offset >= mask.length) {
                chunk.putLongArray("carving_mask", new long[0]);
            } else if (offset > 0) {
                chunk.putLongArray("carving_mask", Arrays.copyOfRange(mask, offset, mask.length));
            } else {
                long[] moved = new long[mask.length - offset];
                System.arraycopy(mask, 0, moved, -offset, mask.length);
                chunk.putLongArray("carving_mask", moved);
            }
        });

        // Blocks out of range are skipped by vanilla, but their light and block entities are not.
        ListTag sections = chunk.getListOrEmpty("sections");
        sections.removeIf(tag -> tag instanceof CompoundTag section
                && (section.getByteOr("Y", (byte) 0) < newMin - 1 || section.getByteOr("Y", (byte) 0) > level.getMaxSectionY() + 1));
        ListTag blockEntities = chunk.getListOrEmpty("block_entities");
        blockEntities.removeIf(tag -> tag instanceof CompoundTag entity && (level.isOutsideBuildHeight(entity.getIntOr("y", level.getMinY()))
                || entity.getStringOr("id", "").equals("alterna:giant_kelp_bulb"))); // the giant kelp is gone, and would only fill the log

        chunk.putInt("yPos", newMin);
    }
}
