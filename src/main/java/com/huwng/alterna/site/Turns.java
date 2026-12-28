package com.huwng.alterna.site;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/** Shapes of things that can stand any way round. In the model they look north, with their top up. */
public final class Turns {
    /** Turns one box, in pixels, so that north becomes front and up becomes top. */
    public static VoxelShape box(Direction front, Direction top, double x0, double y0, double z0, double x1, double y1, double z1) {
        Vector3i z = new Vector3i(front.getUnitVec3i().getX(), front.getUnitVec3i().getY(), front.getUnitVec3i().getZ()).negate();
        Vector3i y = new Vector3i(top.getUnitVec3i().getX(), top.getUnitVec3i().getY(), top.getUnitVec3i().getZ());
        Vector3i x = new Vector3i(y.y * z.z - y.z * z.y, y.z * z.x - y.x * z.z, y.x * z.y - y.y * z.x);
        double[] a = turn(x, y, z, x0 - 8.0, y0 - 8.0, z0 - 8.0), b = turn(x, y, z, x1 - 8.0, y1 - 8.0, z1 - 8.0);
        return Shapes.create(Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]), Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2]));
    }

    private static double[] turn(Vector3ic x, Vector3ic y, Vector3ic z, double a, double b, double c) {
        return new double[] {(x.x() * a + y.x() * b + z.x() * c + 8.0) / 16.0, (x.y() * a + y.y() * b + z.y() * c + 8.0) / 16.0, (x.z() * a + y.z() * b + z.z() * c + 8.0) / 16.0};
    }

    private Turns() {
    }
}
