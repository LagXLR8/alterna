package com.huwng.alterna.client.fauna;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class DragonflyRenderState extends LivingEntityRenderState {
    /** 1 sitting still, 0 on the wing. */
    public float perch;
    /** Nose down when it dashes, and leaning into turns; radians. */
    public float pitch, roll;
    /** How full the egg sac is, 0..1. */
    public float eggs;
    public float buzz;
}
