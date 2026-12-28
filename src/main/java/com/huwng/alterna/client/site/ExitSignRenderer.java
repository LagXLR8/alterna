package com.huwng.alterna.client.site;

import com.huwng.alterna.site.block.ExitSignBlock;
import com.huwng.alterna.site.block.ExitSignBlockEntity;
import com.huwng.alterna.site.block.SignPlateBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** The glow round a sign that is lit. The sign itself is part of the terrain. */
final class ExitSignRenderer implements BlockEntityRenderer<ExitSignBlockEntity, BlockEntityRenderState> {
    private static final int COLOR = 0x3CF08C;

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void extractRenderState(ExitSignBlockEntity sign, BlockEntityRenderState state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderState.extractBase(sign, state, cracks);
        if (!sign.getBlockState().getValue(ExitSignBlock.LIT)) return;
        Direction front = ExitSignBlock.front(sign.getBlockState());
        Vector3f out = front.getUnitVec3f().get(new Vector3f()), middle = Vec3.atCenterOf(sign.getBlockPos()).subtract(camera).toVector3f().fma(-0.375F, out);
        float away = middle.length(), seen = Mth.clamp((64.0F - away) / 20.0F, 0.0F, 1.0F);
        if (seen <= 0.0F || middle.dot(out) > 0.0F) return;
        Vector3f up = (front.getAxis().isVertical() ? sign.getBlockState().getValue(SignPlateBlock.FACING) : Direction.UP).getUnitVec3f().get(new Vector3f()), right = new Vector3f(up).cross(out);
        // flat in front of the wall, like that of the strip lights: a tight one round the edge and a wide one
        spot(middle, right, up, 0.80F, 0.60F, 0.30F * seen);
        spot(middle, right, up, 1.55F, 1.30F, 0.20F * seen);
        // what hangs in the air before it, a little nearer so that it shows from the side as well
        spot(new Vector3f(middle).fma(0.12F, out), right, up, 1.0F, 0.8F, 0.08F * seen);
    }

    private static void spot(Vector3f at, Vector3f right, Vector3f up, float wide, float high, float strength) {
        Halo.spot(at.x, at.y, at.z, new Vector3f(right).mul(wide), new Vector3f(up).mul(high), COLOR, strength);
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
    }

    @Override
    public AABB getRenderBoundingBox(ExitSignBlockEntity sign) {
        return new AABB(sign.getBlockPos()).inflate(1.5);
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
