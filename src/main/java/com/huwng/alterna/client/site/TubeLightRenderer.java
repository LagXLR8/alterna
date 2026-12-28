package com.huwng.alterna.client.site;

import com.huwng.alterna.site.block.TubeLightBlock;
import com.huwng.alterna.site.block.TubeLightBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** The bloom round a strip light. The strip itself is part of the terrain. */
final class TubeLightRenderer implements BlockEntityRenderer<TubeLightBlockEntity, BlockEntityRenderState> {
    private static final int COLOR = 0xCDF4F2;
    /** Half as wide as the glow on the ceiling is, from the inside out, and how strong. */
    private static final float[] WIDTHS = {0.42F, 1.15F}, STRENGTHS = {0.42F, 0.17F};
    private static final float AIR = 0.2F;

    @Override
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    /** Once a frame for every strip in view, so this is where its glow is put down; there is nothing to draw later. */
    @Override
    public void extractRenderState(TubeLightBlockEntity light, BlockEntityRenderState state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderState.extractBase(light, state, cracks);
        if (!light.getBlockState().getValue(TubeLightBlock.LIT)) return;
        Direction facing = light.getBlockState().getValue(TubeLightBlock.FACING);
        Direction.Axis axis = light.getBlockState().getValue(TubeLightBlock.AXIS);
        if (axis == facing.getAxis()) axis = axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
        Vector3f out = facing.getUnitVec3f().get(new Vector3f()), middle = Vec3.atCenterOf(light.getBlockPos()).subtract(camera).toVector3f().fma(-0.365F, out);
        float away = middle.length(), seen = Mth.clamp((64.0F - away) / 20.0F, 0.0F, 1.0F);
        // from behind there is nothing to see of it
        if (seen <= 0.0F || middle.dot(out) > 0.0F) return;
        Vector3f along = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).getUnitVec3f().get(new Vector3f()), side = new Vector3f(out).cross(along);
        Vector3f from = new Vector3f(middle).fma(-0.5F, along), to = new Vector3f(middle).fma(0.5F, along);
        boolean first = !goesOn(light, axis, -1), last = !goesOn(light, axis, 1);
        // flat on what it hangs on, so that nothing cuts through it, and in one piece along the whole row
        for (int i = 0; i < WIDTHS.length; i++) {
            Vector3f wide = new Vector3f(side).mul(WIDTHS[i]), on = new Vector3f(along).mul(WIDTHS[i]);
            float strength = STRENGTHS[i] * seen;
            Halo.band(from, wide, to, wide, COLOR, strength, strength);
            if (first) Halo.end(from, wide, new Vector3f(on).negate(), COLOR, strength);
            if (last) Halo.end(to, wide, on, COLOR, strength);
        }
        // and what the air and the eye make of it, always turned to the viewer
        Vector3f sideA = new Vector3f(along).cross(from), sideB = new Vector3f(along).cross(to);
        float slantA = sideA.length() / Math.max(from.length(), 0.01F), slantB = sideB.length() / Math.max(to.length(), 0.01F);
        if (slantA < 0.02F || slantB < 0.02F) return;
        sideA.normalize(AIR);
        sideB.normalize(AIR);
        Halo.band(new Vector3f(from).fma(0.02F, out), sideA, new Vector3f(to).fma(0.02F, out), sideB, COLOR, 0.16F * seen * Math.min(slantA * 3.0F, 1.0F), 0.16F * seen * Math.min(slantB * 3.0F, 1.0F));
    }

    private static boolean goesOn(TubeLightBlockEntity light, Direction.Axis axis, int way) {
        if (light.getLevel() == null) return false;
        BlockState own = light.getBlockState(), next = light.getLevel().getBlockState(light.getBlockPos().relative(axis, way));
        return next.is(own.getBlock()) && next.getValue(TubeLightBlock.LIT) && next.getValue(TubeLightBlock.FACING) == own.getValue(TubeLightBlock.FACING) && next.getValue(TubeLightBlock.AXIS) == own.getValue(TubeLightBlock.AXIS);
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
    }

    @Override
    public AABB getRenderBoundingBox(TubeLightBlockEntity light) {
        return new AABB(light.getBlockPos()).inflate(2.5);
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
