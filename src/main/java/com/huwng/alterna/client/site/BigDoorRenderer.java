package com.huwng.alterna.client.site;

import com.huwng.alterna.site.door.BigDoorBlock;
import com.huwng.alterna.site.door.BigDoorBlockEntity;
import com.huwng.alterna.site.door.DoorKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class BigDoorRenderer implements BlockEntityRenderer<BigDoorBlockEntity, BigDoorRenderer.State> {
    static final class State extends BlockEntityRenderState {
        DoorKind kind = DoorKind.STEEL;
        Direction facing = Direction.NORTH;
        float opened, strain;
        boolean turned, moving, open;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BigDoorBlockEntity door, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderState.extractBase(door, state, cracks);
        state.kind = door.kind();
        state.facing = door.getBlockState().getValue(BigDoorBlock.FACING);
        state.turned = door.getBlockState().getValue(BigDoorBlock.TURNED);
        state.open = door.getBlockState().getValue(BigDoorBlock.OPEN);
        state.opened = door.opened(partial);
        state.moving = door.moving();
        state.strain = state.open ? 0.0F : door.strain(partial);
        if (door.getLevel() == null) return;
        // no light gets into a closed door: it is lit from the side it is looked at
        BlockPos pos = door.getBlockPos();
        Direction side = camera.subtract(Vec3.atCenterOf(pos)).dot(Vec3.atLowerCornerOf(state.facing.getUnitVec3i())) > 0.0 ? state.facing : state.facing.getOpposite();
        int light = 0, sky = 0;
        for (int i = -1; i <= 1; i++) {
            int there = LevelRenderer.getLightCoords(door.getLevel(), pos.relative(side).relative(side.getClockWise(), i));
            light = Math.max(light, LightCoordsUtil.block(there));
            sky = Math.max(sky, LightCoordsUtil.sky(there));
        }
        state.lightCoords = LightCoordsUtil.pack(light, sky);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(switch (state.facing) {
            case WEST -> 90.0F;
            case SOUTH -> 180.0F;
            case EAST -> 270.0F;
            default -> 0.0F;
        }));
        pose.translate(-0.5F, 0.0F, -0.5F);
        String id = state.kind.id;
        ModelParts.submit(pose, collector, ModelParts.quads(id + "_khung"), state.lightCoords, -1);
        if (state.kind == DoorKind.LAB) {
            int lamp = state.moving ? 0xFFFFB02E : state.open ? 0xFF48F07A : 0xFFFF4A3C;
            ModelParts.submit(pose, collector, ModelParts.quads(id + "_den"), 15728880, lamp);
        }
        for (DoorKind.Leaf leaf : state.kind.leaves) {
            var quads = ModelParts.quads(id + "_" + leaf.part());
            if (state.kind.slides()) {
                float edge = (float) DoorKind.POCKET / 16.0F;
                if (state.opened > 0.0F || state.strain > 0.0F) quads = ModelParts.cut(quads, (float) (leaf.way() * (state.opened * DoorKind.SLIDES + state.strain * 0.5) / 16.0), -edge, 1.0F + edge);
                ModelParts.submit(pose, collector, quads, state.lightCoords, -1);
                continue;
            }
            float x = (float) leaf.pinX() / 16.0F, z = (float) (state.turned ? 16.0 - leaf.pinZ() : leaf.pinZ()) / 16.0F;
            pose.pushPose();
            pose.translate(x, 0.0F, z);
            pose.mulPose(Axis.YP.rotationDegrees((state.opened * 90.0F + state.strain) * leaf.way() * (state.turned ? -1 : 1)));
            pose.translate(-x, 0.0F, -z);
            ModelParts.submit(pose, collector, quads, state.lightCoords, -1);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(BigDoorBlockEntity door) {
        return new AABB(door.getBlockPos()).inflate(2.0);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
