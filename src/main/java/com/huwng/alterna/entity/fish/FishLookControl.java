package com.huwng.alterna.entity.fish;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;

/** Look control that leaves the body pitch alone (the move control steers it), so fish can dive and climb smoothly. */
public class FishLookControl extends LookControl {
    public FishLookControl(Mob mob) {
        super(mob);
    }

    @Override
    protected boolean resetXRotOnTick() {
        return false;
    }
}
