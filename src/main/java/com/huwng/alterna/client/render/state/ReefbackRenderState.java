package com.huwng.alterna.client.render.state;

import com.huwng.alterna.entity.ReefbackEntity;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ReefbackRenderState extends LivingEntityRenderState {
    // ---- procedural legs (from ReefbackLegs): planted feet in model space (authored px)
    public boolean legsActive;
    public final float[] footX = new float[4], footY = new float[4], footZ = new float[4];
    public float bodyPitch, bodyRoll, bodyDrop, stepBob, stepSway;
    /** 0 awake .. 1 lying down asleep. */
    public float sleep;
    /** Trembling while it wakes (0..1), side-to-side heave throwing riders off (0..1). */
    public float shake, buck;
    /** -1 rearing up .. 1 slammed down (stomp). */
    public float stomp;
    /** Front-limb slap per side (0 right, 1 left): how far the limb is raised, and how far into the strike. */
    public final float[] slap = new float[2], slapHit = new float[2];
    public float jaw;
    /** Vein / eye glow 0..1. */
    public float glow;
    // ---- harvestable nodes on its back: block model + position relative to the entity (blocks)
    public final BlockModelRenderState[] nodes = new BlockModelRenderState[ReefbackEntity.NODE_SLOTS];
    public final float[] nodeX = new float[ReefbackEntity.NODE_SLOTS], nodeY = new float[ReefbackEntity.NODE_SLOTS],
            nodeZ = new float[ReefbackEntity.NODE_SLOTS], nodeScale = new float[ReefbackEntity.NODE_SLOTS];

    public ReefbackRenderState() {
        for (int i = 0; i < this.nodes.length; i++) this.nodes[i] = new BlockModelRenderState();
    }
}
