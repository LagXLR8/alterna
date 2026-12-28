package com.huwng.alterna.client.fauna;

import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.wild.SilkmawEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SilkmawRenderer extends FaunaRenderer<SilkmawEntity, SilkmawRenderState, SilkmawModel> {
    public SilkmawRenderer(EntityRendererProvider.Context context) {
        super(context, ModModelLayers.SILKMAW, SilkmawModel::new, "silkmaw", 0.0F, SilkmawEntity.SIZE, false, false);
    }

    @Override
    public SilkmawRenderState createRenderState() {
        return new SilkmawRenderState();
    }

    @Override
    public void extractRenderState(SilkmawEntity e, SilkmawRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.bodyRot = 0.0F;
        s.jaws = e.jaws.get(partial);
        s.flinch = e.flinch.get(partial);
        double plane = e.plane(partial) * Mth.DEG_TO_RAD, px = Math.sin(plane), pz = Math.cos(plane);
        put(s, 0, e.head(partial), e.look(partial), px, pz);
        Vec3[] line = e.line(partial);
        for (int i = 0; i < SilkmawEntity.RINGS; i++) put(s, i + 1, line[i], line[i].subtract(line[i + 1]).normalize(), px, pz);
    }

    /** @param front where the front end of the piece is  @param way where it points  px, pz: the direction the body leans in */
    private static void put(SilkmawRenderState s, int i, Vec3 front, Vec3 way, double px, double pz) {
        float k = 16.0F / (SilkmawEntity.SIZE * s.scale);
        int o = i * 5;
        s.at[o] = (float) (front.x - s.x) * k;
        s.at[o + 1] = 24.0F - (float) (front.y - s.y) * k;
        s.at[o + 2] = (float) -(front.z - s.z) * k;
        // measured within the plane the body bends in, so that a ring pointing straight up does not spin about itself
        double along = way.x * px + way.z * pz, across = way.x * pz - way.z * px, flat = Math.hypot(way.x, way.z);
        double yaw = Math.atan2(px, pz), pitch = Math.atan2(way.y, along);
        if (Math.abs(across) > 0.25 && flat > 0.5) {
            yaw = Math.atan2(way.x, way.z);
            pitch = Math.atan2(way.y, flat);
        }
        s.at[o + 3] = (float) -pitch;
        s.at[o + 4] = (float) -yaw;
    }

    @Override
    protected boolean affectedByCulling(SilkmawEntity e) {
        return true;
    }

    @Override
    protected AABB getBoundingBoxForCulling(SilkmawEntity entity) {
        return super.getBoundingBoxForCulling(entity).inflate(9.0);
    }
}
