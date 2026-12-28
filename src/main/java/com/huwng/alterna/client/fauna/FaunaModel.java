package com.huwng.alterna.client.fauna;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** A model whose bones are looked up by name. One copy draws the solid cubes, a second one only the see-through ones. */
abstract class FaunaModel<S extends LivingEntityRenderState> extends EntityModel<S> {
    private final Map<String, ModelPart> bones = new HashMap<>();
    private static final ModelPart NONE = new ModelPart(java.util.List.of(), Map.of());

    FaunaModel(ModelPart root, String[][] tree, Set<String> clear, boolean clearOnly) {
        super(root);
        for (String[] b : tree) {
            ModelPart part = (b[1].isEmpty() ? root : this.bones.get(b[1])).getChild(b[0]);
            part.skipDraw = clear.contains(b[0]) != clearOnly;
            this.bones.put(b[0], part);
        }
    }

    /** A missing bone is harmless: it moves something that is not drawn. */
    final ModelPart bone(String name) {
        return this.bones.getOrDefault(name, NONE);
    }

    final ModelPart[] bones(String... names) {
        ModelPart[] all = new ModelPart[names.length];
        for (int i = 0; i < names.length; i++) all[i] = this.bone(names[i]);
        return all;
    }

    static void scale(ModelPart part, float k) {
        part.xScale = part.yScale = part.zScale = k;
    }
}
