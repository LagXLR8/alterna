package com.huwng.alterna.client.fauna;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SilkSpiderRenderState extends LivingEntityRenderState {
    public float climb, spit, crouch, leap, lay, bite, pitch, roll, dying;
    /** Where the feet stand, in the model's own pixels; three numbers a foot. */
    public final float[] feet = new float[24];
    public boolean planted;
}
