package com.huwng.alterna.client.fauna;

import com.huwng.alterna.entity.wild.SilkmawEntity;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SilkmawRenderState extends LivingEntityRenderState {
    /** x, y, z in pixels of the model and xRot, yRot, for the head and then every ring. */
    public final float[] at = new float[(SilkmawEntity.RINGS + 1) * 5];
    public float jaws, flinch;
}
