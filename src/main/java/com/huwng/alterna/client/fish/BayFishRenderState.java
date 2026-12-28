package com.huwng.alterna.client.fish;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class BayFishRenderState extends LivingEntityRenderState {
    /** Smooth swim-cycle phase (radians-ish), from SwimAnim. */
    public float swim;
    /** Turning rate, smoothed (degrees/tick, signed): models curve the body into the turn. */
    public float bend;
    /** Body pitch in degrees, smoothed. */
    public float pitch;
    /** Starglider: wings spread for gliding. */
    public boolean gliding;
    /** Starglider spots / Lanternmaw lure lit. */
    public boolean glowing;
    /** Lanternmaw jaw open amount 0..1. */
    public float jaw;
    /** Spinehorn puff 0..1 (crest raised, body swollen). */
    public float puff;
}
