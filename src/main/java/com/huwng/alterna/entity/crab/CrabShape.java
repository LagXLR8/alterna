package com.huwng.alterna.entity.crab;

import net.minecraft.world.phys.Vec3;

/** What the game has to know about a crab's model: how big it is drawn, and where its feet stand (x to its right, z ahead, in blocks). The numbers are in CrabShapes. */
public record CrabShape(String name, float size, Vec3... feet) {}
