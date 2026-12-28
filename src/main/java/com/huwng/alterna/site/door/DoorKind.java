package com.huwng.alterna.site.door;

import com.huwng.alterna.site.SiteSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

/**
 * The big doors. Everything is measured on the model, in pixels: x to the right of someone standing in
 * front of it, z towards them, with the block that holds the block entity from 0 to 16 on each axis.
 */
public enum DoorKind {
    STEEL("steel_door", 2, 2, 15, SiteSounds.STEEL_DOOR_OPEN, SiteSounds.STEEL_DOOR_CLOSE,
            new Leaf[] {new Leaf("canh", -16, 8, 6, 10, -16, 6, 1)},
            new int[][] {{8, 0, 6, 16, 32, 10}}),
    BUNKER("bunker_door", 3, 3, 34, SiteSounds.BUNKER_DOOR_OPEN, SiteSounds.BUNKER_DOOR_CLOSE,
            new Leaf[] {new Leaf("canh_trai", -13, 8, 6, 10, -13, 5, 1), new Leaf("canh_phai", 8, 29, 6, 10, 29, 5, -1)},
            new int[][] {{-16, -16, 5, -13, 32, 11}, {29, -16, 5, 32, 32, 11}}),
    LAB("lab_door", 3, 3, 20, SiteSounds.LAB_DOOR_OPEN, SiteSounds.LAB_DOOR_CLOSE,
            new Leaf[] {new Leaf("canh_trai", -12, 8, 6, 10, 0, 0, -1), new Leaf("canh_phai", 8, 28, 6, 10, 0, 0, 1)},
            new int[][] {{-16, -16, 4, -12, 32, 12}, {28, -16, 4, 32, 32, 12}, {-16, 28, 4, 32, 32, 12}});

    /** How far the halves of the lab door slide into the wall; the rubber edge stays in sight. */
    public static final double SLIDES = 18.0;
    /** Where they vanish into the posts. */
    public static final double POCKET = 14.0;

    /** One wing: from x0 to x1 and z0 to z1, turning about a pin, or sliding if this is a sliding door. */
    public record Leaf(String part, double x0, double x1, double z0, double z1, double pinX, double pinZ, int way) {
    }

    public final String id;
    public final int width, height, ticks;
    public final Supplier<SoundEvent> open, close;
    public final Leaf[] leaves;
    final int[][] frame;

    DoorKind(String id, int width, int height, int ticks, Supplier<SoundEvent> open, Supplier<SoundEvent> close, Leaf[] leaves, int[][] frame) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.ticks = ticks;
        this.open = open;
        this.close = close;
        this.leaves = leaves;
        this.frame = frame;
    }

    public boolean slides() {
        return this == LAB;
    }

    /** Lowest pixel of the model. */
    public int bottom() {
        return this.height == 3 ? -16 : 0;
    }

    /** From how far the drive has run, 0..1, to how far the door is open. */
    public float eased(float run) {
        return switch (this) {
            // swings freely once it is moving
            case STEEL -> run * run * (3.0F - 2.0F * run);
            // heavy: the bolts are drawn first, then it takes a long time to get going
            case BUNKER -> {
                float t = Mth.clamp((run - 0.14F) / 0.86F, 0.0F, 1.0F);
                yield t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
            }
            // a short hiss, then off it goes
            case LAB -> {
                float t = Mth.clamp((run - 0.16F) / 0.84F, 0.0F, 1.0F);
                yield 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t * 0.4F);
            }
        };
    }
}
