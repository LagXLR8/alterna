package com.huwng.alterna.client.site;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.site.crate.CrateKind;
import com.huwng.alterna.site.door.DoorKind;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The moving parts of doors and boxes: ordinary block models, each of them one group in Blockbench. */
final class ModelParts {
    private static final Map<String, StandaloneModelKey<QuadCollection>> KEYS = new LinkedHashMap<>();

    static {
        for (DoorKind kind : DoorKind.values()) {
            add(kind.id + "_khung");
            for (DoorKind.Leaf leaf : kind.leaves) add(kind.id + "_" + leaf.part());
        }
        add("lab_door_den");
        for (CrateKind kind : CrateKind.values()) {
            add(kind.id + "_than");
            add(kind.id + "_nap");
        }
        for (int i = 1; i <= 3; i++) for (String part : new String[] {"_khung", "_truc", "_canh_quat"}) add("fan_" + i + "x" + i + part);
        for (String pipe : com.huwng.alterna.site.Site.PIPES) add(pipe + "_pipe_valve_banh_xe");
        for (DyeColor color : DyeColor.values()) KEYS.put(color.getName(), new StandaloneModelKey<>(() -> "alterna:glow cube " + color.getName()));
    }

    private static void add(String name) {
        KEYS.put(name, new StandaloneModelKey<>(() -> "alterna:" + name));
    }

    static void register(ModelEvent.RegisterStandalone event) {
        KEYS.forEach((name, key) -> event.register(key, SimpleUnbakedStandaloneModel.quadCollection(Alterna.id(DyeColor.byName(name, null) == null ? "block/" + name : "item/" + name + "_glow_cube"))));
    }

    static List<BakedQuad> quads(String name) {
        QuadCollection model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(name));
        return model == null ? List.of() : model.getAll();
    }

    /**
     * Drawn like a creature and not like an item: Iris 1.11 stops the game over items in the world. What
     * glows by itself is not shaded from the side either.
     */
    static void submit(PoseStack pose, SubmitNodeCollector collector, List<BakedQuad> quads, int light, int tint) {
        if (quads.isEmpty()) return;
        var atlas = quads.getFirst().materialInfo().sprite().atlasLocation();
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(atlas), (last, out) -> {
            Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
            for (BakedQuad quad : quads) {
                boolean glows = quad.materialInfo().lightEmission() > 0;
                Vector3f normal = glows ? up : last.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
                int color = quad.materialInfo().isTinted() ? tint : -1, lit = glows ? 15728880 : light;
                for (int i = 0; i < 4; i++) {
                    Vector3fc at = quad.position(i);
                    long uv = quad.packedUV(i);
                    out.addVertex(last, at.x(), at.y(), at.z()).setColor(color).setUv(UVPair.unpackU(uv), UVPair.unpackV(uv)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit).setNormal(normal.x, normal.y, normal.z);
                }
            }
        });
    }

    /** What is left of a part between two places along x, after it was moved along x. For wings that vanish into a post. */
    static List<BakedQuad> cut(List<BakedQuad> quads, float shift, float low, float high) {
        List<BakedQuad> left = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            Vector3f[] at = new Vector3f[4];
            float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                at[i] = new Vector3f(quad.position(i)).add(shift, 0.0F, 0.0F);
                min = Math.min(min, at[i].x);
                max = Math.max(max, at[i].x);
            }
            if (min > high || max < low) continue;
            long[] uv = new long[4];
            for (int i = 0; i < 4; i++) {
                uv[i] = quad.packedUV(i);
                float x = Mth.clamp(at[i].x, low, high);
                if (x == at[i].x || max - min < 1.0E-5F) continue;
                // the corner next to it, straight across
                for (int k = 0; k < 4; k++) {
                    if (k == i || Math.abs(at[k].y - at[i].y) + Math.abs(at[k].z - at[i].z) > 1.0E-4F || Math.abs(quadX(quad, k) + shift - (quadX(quad, i) + shift)) < 1.0E-5F) continue;
                    float share = (x - quadX(quad, i) - shift) / (quadX(quad, k) - quadX(quad, i));
                    uv[i] = UVPair.pack(Mth.lerp(share, UVPair.unpackU(quad.packedUV(i)), UVPair.unpackU(quad.packedUV(k))), Mth.lerp(share, UVPair.unpackV(quad.packedUV(i)), UVPair.unpackV(quad.packedUV(k))));
                    break;
                }
            }
            for (int i = 0; i < 4; i++) at[i].x = Mth.clamp(at[i].x, low, high);
            left.add(new BakedQuad(at[0], at[1], at[2], at[3], uv[0], uv[1], uv[2], uv[3], quad.direction(), quad.materialInfo(), quad.bakedNormals(), quad.bakedColors()));
        }
        return left;
    }

    private static float quadX(BakedQuad quad, int corner) {
        Vector3fc at = quad.position(corner);
        return at.x();
    }

    private ModelParts() {
    }
}
