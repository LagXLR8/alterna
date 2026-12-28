package com.huwng.alterna.client.flashlight;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** One lit flashlight, ready to be drawn. */
final class Flashlight {
    /** Tangent of half the opening angle of the cone. */
    static final float SPREAD = 0.50F;
    static final float RANGE = 36.0F;
    static final float NEAR = 0.12F;
    /** Linear colour of the bulb at full power: a small incandescent one, about 3400 K. */
    static final float RED = 1.0F, GREEN = 0.64F, BLUE = 0.33F;
    static final float POWER = 21.0F;
    /** Under water it shines like a diver's lamp instead: the blue white that carries furthest there. */
    static final float WET_RED = 0.78F, WET_GREEN = 0.93F, WET_BLUE = 1.0F, WET_POWER = 30.0F;

    /** Who holds it, and where that is: nobody throws a shadow in the light of their own lamp. */
    int holder;
    double holderX, holderY, holderZ;

    double x, y, z;
    final Vector3f direction = new Vector3f(), side = new Vector3f();
    /** 0 off, 1 fully lit; the filament takes a moment. */
    float glow;
    /** 1 with the lens under water. */
    float wet;
    /** The eye behind the lamp gets used to a bright wall in front of it. */
    float exposure = 1.0F;

    /** The lit spot, which lights up its surroundings in turn. */
    double bounceX, bounceY, bounceZ;
    final Vector3f bounceNormal = new Vector3f(), bounceColor = new Vector3f();
    float bounceRadius;

    // set while drawing, relative to the camera
    final Matrix4f view = new Matrix4f(), projection = new Matrix4f(), toShadow = new Matrix4f();
    int tileX, tileY, tileSize;

    /** Whether a ball touches the cone. */
    boolean reaches(double px, double py, double pz, double radius) {
        double dx = px - x, dy = py - y, dz = pz - z;
        double dist2 = dx * dx + dy * dy + dz * dz;
        double far = RANGE + radius;
        if (dist2 > far * far) return false;
        double along = dx * direction.x + dy * direction.y + dz * direction.z;
        if (along < -radius) return false;
        double off = Math.sqrt(Math.max(dist2 - along * along, 0.0));
        double cos = 1.0 / Math.sqrt(1.0 + SPREAD * SPREAD);
        return (off - Math.max(along, 0.0) * SPREAD) * cos <= radius;
    }
}
