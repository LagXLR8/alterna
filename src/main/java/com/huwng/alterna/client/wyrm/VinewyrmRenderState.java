package com.huwng.alterna.client.wyrm;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class VinewyrmRenderState extends LivingEntityRenderState {
    public final VinewyrmPose wyrm = new VinewyrmPose();
    /** 0 = fins folded along the back, 1 = spread. */
    public float fins;
    public float jaw;
    /** How far the throat is blown up, and how strongly it shines. */
    public float sac, glow;
    public boolean clinging;
}
