package com.huwng.alterna.client.site;

import com.huwng.alterna.site.fan.FanBlock;
import com.huwng.alterna.site.fan.FanBlockEntity;
import com.huwng.alterna.site.pipe.PipeValveBlock;
import com.huwng.alterna.site.pipe.PipeValveBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** What turns: the blades of fans and the wheels of valves. */
abstract class SpinningRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, SpinningRenderer.State> {
    static final class State extends BlockEntityRenderState {
        final Quaternionf turn = new Quaternionf();
        String id = "";
        float angle;
        int size = 1;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** Turns a model that looks north with its top up, see {@link com.huwng.alterna.site.Turns}. */
    static Quaternionf turned(Direction front, Direction top, Quaternionf into) {
        Vector3f z = front.getUnitVec3f().get(new Vector3f()).negate(), y = top.getUnitVec3f().get(new Vector3f()), x = new Vector3f(y).cross(z);
        return into.setFromNormalized(new Matrix3f(x, y, z));
    }

    static void place(PoseStack pose, State state) {
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(state.turn);
        pose.translate(-0.5F, -0.5F, -0.5F);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    static final class Fans extends SpinningRenderer<FanBlockEntity> {
        private static final int BLADES = 5;
        private static final float PITCH = 30.0F;

        @Override
        public void extractRenderState(FanBlockEntity fan, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
            BlockEntityRenderState.extractBase(fan, state, cracks);
            Direction facing = fan.getBlockState().getValue(FanBlock.FACING);
            turned(facing, FanBlock.up(facing), state.turn);
            state.size = fan.size();
            state.id = "fan_" + state.size + "x" + state.size;
            state.angle = fan.angle(partial);
            if (fan.getLevel() != null) state.lightCoords = LevelRenderer.getLightCoords(fan.getLevel(), fan.getBlockPos());
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            place(pose, state);
            ModelParts.submit(pose, collector, ModelParts.quads(state.id + "_khung"), state.lightCoords, -1);
            // two blocks wide: the axle is where the four of them meet
            float middle = state.size == 2 ? 0.0F : 0.5F;
            for (int i = 0; i <= BLADES; i++) {
                pose.pushPose();
                pose.translate(middle, middle, 0.40625F);
                pose.mulPose(Axis.ZP.rotationDegrees(state.angle + i * 360.0F / BLADES));
                if (i < BLADES) pose.mulPose(Axis.YP.rotationDegrees(PITCH));
                pose.translate(-middle, -middle, -0.40625F);
                ModelParts.submit(pose, collector, ModelParts.quads(state.id + (i < BLADES ? "_canh_quat" : "_truc")), state.lightCoords, -1);
                pose.popPose();
            }
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(FanBlockEntity fan) {
            return new AABB(fan.getBlockPos()).inflate(1.1);
        }
    }

    static final class Valves extends SpinningRenderer<PipeValveBlockEntity> {
        @Override
        public void extractRenderState(PipeValveBlockEntity valve, State state, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
            BlockEntityRenderState.extractBase(valve, state, cracks);
            turned(Direction.fromAxisAndDirection(valve.getBlockState().getValue(PipeValveBlock.AXIS), Direction.AxisDirection.NEGATIVE), valve.getBlockState().getValue(PipeValveBlock.FACING), state.turn);
            state.id = BuiltInRegistries.BLOCK.getKey(valve.getBlockState().getBlock()).getPath();
            state.angle = valve.opened(partial) * 405.0F;
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            place(pose, state);
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(state.angle));
            pose.translate(-0.5F, 0.0F, -0.5F);
            ModelParts.submit(pose, collector, ModelParts.quads(state.id + "_banh_xe"), state.lightCoords, -1);
            pose.popPose();
        }
    }
}
