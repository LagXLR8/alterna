package com.huwng.alterna.entity;

import net.minecraft.util.Mth;

/** A value that glides towards where it should be; stepped once a tick, read in between. */
public final class Ease {
    private float now, old;

    public void to(float goal, float rate) {
        this.old = this.now;
        this.now += (goal - this.now) * rate;
    }

    public void snap(float value) {
        this.old = this.now = value;
    }

    public float get(float partial) {
        return Mth.lerp(partial, this.old, this.now);
    }
}
