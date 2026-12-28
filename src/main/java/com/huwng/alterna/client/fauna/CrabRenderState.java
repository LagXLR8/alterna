package com.huwng.alterna.client.fauna;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public class CrabRenderState extends LivingEntityRenderState {
    /** Where the feet stand, in pixels of the model: x, y, z for each leg. Empty before the first tick. */
    public float[] feet = new float[0];
    public float hide, aggro, flinch;
    /** The move being made (see CrabEntity) and how many ticks ago it began. */
    public int act;
    public float actTime;
    /** Another texture than the usual one, or null. */
    public @Nullable Identifier coat;
    /** Cinderhusk: 1 while it has something on the fire. */
    public float busy;
    /** Water Strider: standing on water. */
    public boolean afloat;
}
