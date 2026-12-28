package com.huwng.alterna.client.crab;

import com.huwng.alterna.entity.crab.RaftShape;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Every crab worth drawing this frame: where it is, how it is turned and how it is lit. */
public class ScuttleraftRenderState extends EntityRenderState {
    /** Per crab: position relative to the raft, up, forward, size, legs, brightness, how lit its eyes are. */
    static final int STRIDE = 13;

    final float[] crab = new float[RaftShape.COUNT * STRIDE];
    final int[] index = new int[RaftShape.COUNT], light = new int[RaftShape.COUNT];
    final boolean[] flash = new boolean[RaftShape.COUNT], legs = new boolean[RaftShape.COUNT];
    int count;
    float awake, scan;
}
