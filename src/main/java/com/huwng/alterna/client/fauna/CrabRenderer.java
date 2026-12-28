package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.client.ModModelLayers;
import com.huwng.alterna.entity.crab.CrabEntity;
import com.huwng.alterna.entity.crab.CrabShape;
import com.huwng.alterna.entity.crab.CrabShapes;
import com.huwng.alterna.entity.crab.HermitCrabEntity;
import com.huwng.alterna.entity.wild.CinderhuskEntity;
import com.huwng.alterna.entity.wild.LobsterEntity;
import com.huwng.alterna.entity.wild.WaterStriderEntity;
import java.util.function.Function;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CrabRenderer<T extends CrabEntity> extends FaunaRenderer<T, CrabRenderState, CrabModel> {
    private static final Identifier[] SHELLS = coats("hermit_crab"), LOBSTERS = coats("lobster");
    private final float size;
    private @Nullable Young young;

    private record Young(CrabModel grown, CrabModel model, Identifier texture, RenderType grownGlow, RenderType glow, float size) {}

    private static Identifier[] coats(String name) {
        return new Identifier[]{Alterna.id("textures/entity/" + name + "/" + name + ".png"), Alterna.id("textures/entity/" + name + "/" + name + "_1.png"), Alterna.id("textures/entity/" + name + "/" + name + "_2.png")};
    }

    private CrabRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, Function<ModelPart, CrabModel> model, CrabShape shape, float shadow) {
        super(context, layer, (root, clear) -> model.apply(root), shape.name(), shadow, shape.size(), false, false);
        this.size = shape.size();
    }

    /** Gives the young of this kind their own model. */
    private CrabRenderer<T> young(EntityRendererProvider.Context c, String[][] bones, CrabShape shape) {
        String path = "textures/entity/" + shape.name() + "/" + shape.name();
        this.young = new Young(this.model, new BabyCrabModel(c.bakeLayer(BabyCrabModel.layer(shape)), bones, shape.feet().length / 2), Alterna.id(path + ".png"), this.glow, RenderTypes.eyes(Alterna.id(path + "_glow.png")), shape.size());
        return this;
    }

    @Override
    public void submit(CrabRenderState s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (this.young != null) {
            this.model = s.isBaby ? this.young.model : this.young.grown;
            this.glow = s.isBaby ? this.young.glow : this.young.grownGlow;
        }
        super.submit(s, pose, out, camera);
    }

    private float size(boolean baby) {
        return baby && this.young != null ? this.young.size : this.size;
    }

    @Override
    protected void scale(CrabRenderState s, PoseStack pose) {
        float k = this.size(s.isBaby);
        pose.scale(k, k, k);
    }

    @Override
    protected float getShadowRadius(CrabRenderState s) {
        return super.getShadowRadius(s) * (s.isBaby && this.young != null ? Math.max(0.36F, 0.36F / this.shadowRadius) : 1.0F);
    }

    public static <E extends CrabEntity> CrabRenderer<E> rimeclaw(EntityRendererProvider.Context c) {
        return new CrabRenderer<E>(c, ModModelLayers.RIMECLAW, CrabModel.Rimeclaw::new, CrabShapes.RIMECLAW, 2.6F).young(c, RimeclawBabyGeometry.BONES, CrabShapes.RIMECLAW_BABY);
    }

    public static <E extends CrabEntity> CrabRenderer<E> stonelodger(EntityRendererProvider.Context c) {
        return new CrabRenderer<E>(c, ModModelLayers.STONELODGER, CrabModel.Stonelodger::new, CrabShapes.STONELODGER, 1.1F).young(c, StonelodgerBabyGeometry.BONES, CrabShapes.STONELODGER_BABY);
    }

    public static <E extends CrabEntity> CrabRenderer<E> marbleback(EntityRendererProvider.Context c) {
        return new CrabRenderer<E>(c, ModModelLayers.MARBLEBACK, CrabModel.Marbleback::new, CrabShapes.MARBLEBACK, 1.5F).young(c, MarblebackBabyGeometry.BONES, CrabShapes.MARBLEBACK_BABY);
    }

    public static <E extends CrabEntity> CrabRenderer<E> stiltcrab(EntityRendererProvider.Context c) {
        return new CrabRenderer<E>(c, ModModelLayers.STILTCRAB, CrabModel.Stiltcrab::new, CrabShapes.STILTCRAB, 1.0F).young(c, StiltcrabBabyGeometry.BONES, CrabShapes.STILTCRAB_BABY);
    }

    public static <E extends CrabEntity> CrabRenderer<E> hermit(EntityRendererProvider.Context c) {
        return new CrabRenderer<>(c, ModModelLayers.HERMIT_CRAB, CrabModel.HermitCrab::new, CrabShapes.HERMIT_CRAB, 0.35F);
    }

    public static <E extends CrabEntity> CrabRenderer<E> cinderhusk(EntityRendererProvider.Context c) {
        return new CrabRenderer<E>(c, ModModelLayers.CINDERHUSK, WildModels.Cinderhusk::new, CrabShapes.CINDERHUSK, 0.8F).young(c, CinderhuskBabyGeometry.BONES, CrabShapes.CINDERHUSK_BABY);
    }

    public static <E extends CrabEntity> CrabRenderer<E> strider(EntityRendererProvider.Context c) {
        return new CrabRenderer<>(c, ModModelLayers.WATER_STRIDER, WildModels.Strider::new, CrabShapes.WATER_STRIDER, 0.5F);
    }

    public static <E extends CrabEntity> CrabRenderer<E> lobster(EntityRendererProvider.Context c) {
        return new CrabRenderer<>(c, ModModelLayers.LOBSTER, WildModels.Lobster::new, CrabShapes.LOBSTER, 0.3F);
    }

    public static <E extends CrabEntity> CrabRenderer<E> frondling(EntityRendererProvider.Context c) {
        return new CrabRenderer<>(c, ModModelLayers.FRONDLING, WildModels.Frondling::new, CrabShapes.FRONDLING, 0.5F);
    }

    @Override
    public CrabRenderState createRenderState() {
        return new CrabRenderState();
    }

    @Override
    public void extractRenderState(T e, CrabRenderState s, float partial) {
        super.extractRenderState(e, s, partial);
        float facing = e.facing(partial);
        s.yRot = Mth.wrapDegrees(s.yRot + s.bodyRot - facing);
        s.bodyRot = facing;
        s.hide = e.hideAnim.get(partial);
        s.aggro = e.aggroAnim.get(partial);
        s.flinch = e.flinchAnim.get(partial);
        s.act = e.shownAct();
        s.actTime = e.shownTicks(partial);
        s.coat = e instanceof HermitCrabEntity h ? SHELLS[h.shell()] : e instanceof LobsterEntity l ? LOBSTERS[l.coat()] : null;
        s.busy = e instanceof CinderhuskEntity c ? c.cookAnim.get(partial) : 0.0F;
        s.afloat = e instanceof WaterStriderEntity w && w.isAfloat();
        int n = e.gait.ready() ? e.gait.legs() : 0;
        if (s.feet.length != n * 3) s.feet = new float[n * 3];
        double a = facing * Mth.DEG_TO_RAD, sin = Math.sin(a), cos = Math.cos(a), k = 16.0 / (this.size(e.isBaby()) * s.scale);
        for (int i = 0; i < n; i++) {
            Vec3 f = e.gait.foot(i, partial);
            double x = f.x - s.x, y = f.y - s.y, z = f.z - s.z;
            s.feet[i * 3] = (float) ((x * cos + z * sin) * k);
            s.feet[i * 3 + 1] = (float) (24.0 - y * k);
            s.feet[i * 3 + 2] = (float) ((x * sin - z * cos) * k);
        }
    }

    @Override
    public Identifier getTextureLocation(CrabRenderState state) {
        if (state.isBaby && this.young != null) return this.young.texture;
        return state.coat == null ? super.getTextureLocation(state) : state.coat;
    }

    /** Legs and claws reach far beyond the hitbox. */
    @Override
    protected AABB getBoundingBoxForCulling(T entity) {
        return super.getBoundingBoxForCulling(entity).inflate(this.size * 4.0, this.size, this.size * 4.0);
    }
}
