package com.huwng.alterna.climb;

import com.huwng.alterna.Alterna;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** What a pick finds in the different kinds of ice. */
public enum IceGrip {
    /** Old blue ice: takes two good blows, then it holds anything. */
    HARD("hard", 1.6F, 1.0F, 0, 1.0F, 1.25F, 0.0F),
    /** Packed ice and frozen waterfalls: what one wants to climb on. */
    FIRM("firm", 0.9F, 0.92F, 14, 0.9F, 1.0F, 0.0F),
    /** Clear, thin ice: easy to get into, and easy to break off. */
    BRITTLE("brittle", 0.5F, 0.6F, 4, 0.35F, 0.9F, 0.0F),
    /** Snow: the pick goes in at once and slowly comes down again. */
    SOFT("soft", 0.3F, 0.45F, 0, 0.12F, 0.9F, 0.011F),
    /** Ground frozen for good: three blows, and each of them is felt in the arms. */
    FROZEN("frozen", 2.5F, 0.9F, 0, 0.8F, 1.9F, 0.0F);

    public final TagKey<Block> tag;
    public final String id;
    /** How much has to be put into it before the pick holds; a full blow is worth 1. */
    public final float depth;
    /** How well a pick sits, 0..1. */
    public final float hold;
    /** Blows until a piece of it breaks off. 0: never. */
    public final int breaks;
    /** How hard a fall an ice screw in it stops, compared with the best. */
    public final float screw;
    /** What a blow costs. */
    public final float effort;
    /** Blocks a tick a loaded pick slides down. */
    public final float creep;

    IceGrip(String id, float depth, float hold, int breaks, float screw, float effort, float creep) {
        this.id = id;
        this.tag = TagKey.create(Registries.BLOCK, Alterna.id("climb/" + id));
        this.depth = depth;
        this.hold = hold;
        this.breaks = breaks;
        this.screw = screw;
        this.effort = effort;
        this.creep = creep;
    }

    public static @Nullable IceGrip of(BlockState state) {
        for (IceGrip grip : values()) if (state.is(grip.tag)) return grip;
        return null;
    }
}
