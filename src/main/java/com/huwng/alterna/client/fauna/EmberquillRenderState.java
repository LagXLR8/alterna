package com.huwng.alterna.client.fauna;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class EmberquillRenderState extends LivingEntityRenderState {
    /** All 0..1, except turn (-1..1). */
    public float mane, call, crouch, leap, bite, turn, sit;
    /** How far the ground under the right and left foot lies above the entity's own height, in blocks. */
    public float groundRight, groundLeft;
    /** ridden: somebody sits on it; ownView: and looks out over its head, so nothing may stand in the way. */
    public boolean leader, ridden, ownView;
}
