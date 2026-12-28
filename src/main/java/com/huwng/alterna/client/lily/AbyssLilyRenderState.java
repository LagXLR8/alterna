package com.huwng.alterna.client.lily;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.phys.Vec3;

public class AbyssLilyRenderState extends EntityRenderState {
    /** Rings of the stalk from the ground up, relative to the entity. */
    final Vec3[] stalk = new Vec3[AbyssLilyMesh.RINGS + 1];
    float scale, open, stir, time, hurt, dying, scan;
    int seed, ambient;
}
