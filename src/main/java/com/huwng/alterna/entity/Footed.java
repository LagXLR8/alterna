package com.huwng.alterna.entity;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * An animal whose feet stand in the world one by one and stay where they were set down while the body moves on.
 * Whatever has to do with footfalls can go by where they really are, instead of guessing from the body.
 */
public interface Footed {
    /** Null while they are not known. On the client; whether the server knows them too is up to the animal. */
    @Nullable Feet feet();

    interface Feet {
        int legs();

        /** Where the underside of a foot is now. */
        Vec3 foot(int i);

        /** Whether it carries weight now, rather than hanging or being lifted over to its next place. */
        boolean stands(int i);

        /** How wide a foot is, in blocks. */
        double width();
    }
}
