package com.huwng.alterna.site.crate;

import com.huwng.alterna.site.SiteSounds;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

/** The boxes there are. Sizes are those of the models, in pixels. */
public enum CrateKind {
    CARDBOARD("cardboard_box", 12, 10, 10, 0.55, SiteSounds.CARDBOARD_HIT),
    BLUE("blue_crate", 10, 8, 8, 0.8, SiteSounds.PLASTIC_HIT),
    RED("red_crate", 10, 8, 8, 0.8, SiteSounds.PLASTIC_HIT),
    GREEN("green_crate", 10, 8, 8, 0.8, SiteSounds.PLASTIC_HIT),
    AMMO("ammo_crate", 12, 8, 8, 1.3, SiteSounds.METAL_HIT),
    BLACK("black_case", 10, 7, 8, 1.0, SiteSounds.PLASTIC_HIT),
    STRAPPED("strapped_box", 9, 9, 9, 0.9, SiteSounds.CARDBOARD_HIT),
    STEEL("steel_case", 12, 7, 8, 1.4, SiteSounds.METAL_HIT),
    WOODEN("wooden_crate", 14, 12, 12, 0.7, SiteSounds.WOOD_HIT),
    PARCEL("small_parcel", 8, 6, 6, 0.55, SiteSounds.CARDBOARD_HIT),
    MEDICAL("medical_case", 11, 8, 7, 0.8, SiteSounds.PLASTIC_HIT),
    TOOLS("tool_box", 12, 7, 7, 1.4, SiteSounds.METAL_HIT),
    HAZARD("hazard_crate", 12, 10, 10, 0.9, SiteSounds.PLASTIC_HIT),
    COOLER("cooler_box", 12, 9, 8, 0.7, SiteSounds.PLASTIC_HIT);

    public final String id;
    public final Vec3 size;
    public final double mass;
    /** How many kinds of things fit in: more in a bigger box, one row at most. */
    public final int slots;
    public final Supplier<SoundEvent> hit;

    /** Height of the lid, in blocks. */
    public float lid() {
        return switch (this) {
            case COOLER -> 3.0F;
            case CARDBOARD, BLUE, RED, GREEN, AMMO, BLACK, STRAPPED, STEEL -> this.size.y > 0.4 ? 3.0F : 2.0F;
            default -> 2.0F;
        } / 16.0F;
    }

    CrateKind(String id, int width, int height, int depth, double density, Supplier<SoundEvent> hit) {
        this.id = id;
        this.size = new Vec3(width / 16.0, height / 16.0, depth / 16.0);
        this.mass = width * height * depth / 700.0 * density;
        this.slots = (int) Math.clamp(Math.round(Math.sqrt(width * height * depth) / 5.0), 1L, (long) CrateEntity.SLOTS);
        this.hit = hit;
    }
}
