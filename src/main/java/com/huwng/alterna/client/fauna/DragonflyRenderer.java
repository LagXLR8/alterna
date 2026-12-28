package com.huwng.alterna.client.fauna;

import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.fly.DragonflyEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class DragonflyRenderer extends FaunaRenderer<DragonflyEntity, DragonflyRenderState, DragonflyModel> {
    private DragonflyRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, java.util.function.BiFunction<ModelPart, Boolean, DragonflyModel> model, String name, float shadow, float size) {
        super(context, layer, model, name, shadow, size, true, false);
    }

    public static DragonflyRenderer darter(EntityRendererProvider.Context context) {
        return new DragonflyRenderer(context, ModModelLayers.RIFT_DARTER, DragonflyModel::darter, "rift_darter", 0.2F, 0.42F);
    }

    public static DragonflyRenderer mother(EntityRendererProvider.Context context) {
        return new DragonflyRenderer(context, ModModelLayers.ATOMIC_DRAGONFLY, DragonflyModel::mother, "atomic_dragonfly", 0.6F, 0.6F);
    }

    @Override
    public DragonflyRenderState createRenderState() {
        return new DragonflyRenderState();
    }

    @Override
    public void extractRenderState(DragonflyEntity e, DragonflyRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        s.perch = e.perchAnim.get(partial);
        s.pitch = e.pitchAnim.get(partial);
        s.roll = e.rollAnim.get(partial);
        s.eggs = e.eggAnim.get(partial);
        s.buzz = s.ageInTicks * e.wingSpeed();
    }
}
