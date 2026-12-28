package com.huwng.alterna.client.fauna;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.block.SnailBlock;
import com.huwng.alterna.block.entity.SnailBlockEntity;
import com.huwng.alterna.client.ModModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** Snails: the shell rocks, the head looks about, the eyes feel around, and it draws itself in and out. */
public class SnailRenderer implements BlockEntityRenderer<SnailBlockEntity, SnailRenderer.State> {
    public static class State extends BlockEntityRenderState {
        float time, tuck;
        int color;
        final Quaternionf turn = new Quaternionf();
    }

    private static final RenderType[] SKINS = new RenderType[SnailBlock.Color.values().length];

    static {
        for (SnailBlock.Color c : SnailBlock.Color.values()) SKINS[c.ordinal()] = RenderTypes.entityCutout(Alterna.id("textures/entity/snail/" + c.getSerializedName() + ".png"));
    }

    private final Shape shape;

    public SnailRenderer(BlockEntityRendererProvider.Context context) {
        this.shape = new Shape(context.bakeLayer(ModModelLayers.SNAIL));
    }

    public static LayerDefinition createBodyLayer() {
        return SnailGeometry.create();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }

    @Override
    public void extractRenderState(SnailBlockEntity snail, State s, float partial, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(snail, s, partial, camera, cracks);
        BlockState state = snail.getBlockState();
        double now = (snail.getLevel() == null ? 0L : snail.getLevel().getGameTime() % 240000L) + (double) partial, passed = Mth.clamp(now - snail.seen, 0.0, 10.0);
        float goal = state.getValue(SnailBlock.HIDDEN) ? 1.0F : 0.0F;
        // in with a jerk, out again slowly
        if (snail.tucked < 0.0F) snail.tucked = goal;
        else snail.tucked = goal > snail.tucked ? Math.min(goal, snail.tucked + (float) passed * 0.22F) : Math.max(goal, snail.tucked - (float) passed * 0.03F);
        snail.seen = now;
        s.tuck = snail.tucked * snail.tucked * (3.0F - 2.0F * snail.tucked);
        s.time = (float) now + (Mth.getSeed(snail.getBlockPos()) >>> 20 & 1023L);
        s.color = state.getValue(SnailBlock.COLOR).ordinal();
        Direction up = state.getValue(SnailBlock.ON).getOpposite(), back = SnailBlock.heading(state).getOpposite();
        int ux = up.getStepX(), uy = up.getStepY(), uz = up.getStepZ(), bx = back.getStepX(), by = back.getStepY(), bz = back.getStepZ();
        s.turn.setFromNormalized(new Matrix3f(uy * bz - uz * by, uz * bx - ux * bz, ux * by - uy * bx, ux, uy, uz, bx, by, bz));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.mulPose(s.turn);
        pose.translate(0.0F, -0.5F, 0.0F);
        pose.scale(-1.5F, -1.5F, 1.5F);
        pose.translate(0.0F, -1.5F, 0.0F);
        out.submitModel(this.shape, s, pose, SKINS[s.color], s.lightCoords, OverlayTexture.NO_OVERLAY, 0, s.breakProgress);
        pose.popPose();
    }

    private static final class Shape extends Model<State> {
        private final ModelPart snail, body, head, right, left, shell;

        Shape(ModelPart root) {
            super(root, RenderTypes::entityCutout);
            this.snail = root.getChild("snail");
            this.body = this.snail.getChild("body");
            this.head = this.snail.getChild("head");
            this.right = this.head.getChild("right_eye");
            this.left = this.head.getChild("left_eye");
            this.shell = this.snail.getChild("shell");
        }

        @Override
        public void setupAnim(State s) {
            super.setupAnim(s);
            float t = s.time, in = s.tuck, out = 1.0F - in;
            // the slow push of the foot: long, short, long
            float push = Mth.sin(t * 0.075F), look = Mth.sin(t * 0.031F) * 0.6F + Mth.sin(t * 0.0173F) * 0.4F;
            this.snail.z += push * 0.22F * out;
            this.body.zScale = Math.max(0.05F, 1.0F + push * 0.05F * out - in * 0.7F);
            this.body.yScale = 1.0F - in * 0.6F;
            this.head.z += -push * 0.18F * out + in * 2.6F;
            this.head.yRot += look * 0.42F * out;
            this.head.xRot += (Mth.sin(t * 0.043F + 1.0F) * 0.10F - 0.03F) * out;
            this.head.visible = in < 0.85F;
            float shrink = Math.max(0.05F, 1.0F - in * 1.6F);
            for (int i = 0; i < 2; i++) {
                ModelPart eye = i == 0 ? this.right : this.left;
                eye.xRot += Mth.sin(t * 0.10F + i * 1.9F) * 0.22F;
                eye.yRot += (i == 0 ? 1.0F : -1.0F) * (0.12F + Mth.sin(t * 0.067F + i * 2.6F) * 0.16F);
                eye.yScale = eye.zScale = shrink;
            }
            // the shell lags behind the foot and tips from side to side; tucked in, it sits down flat
            this.shell.zRot += Mth.sin(t * 0.052F) * 0.075F * out;
            this.shell.xRot += Mth.sin(t * 0.075F - 0.9F) * 0.05F * out - in * 0.22F;
            this.shell.y += in * 1.07F;
        }
    }

    /** Snails from worlds older than this drawing have nothing to draw them with yet. */
    @EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
    public static final class Older {
        private Older() {}

        @SubscribeEvent
        public static void onChunk(ChunkEvent.Load event) {
            if (!event.getLevel().isClientSide() || !(event.getChunk() instanceof LevelChunk chunk)) return;
            LevelChunkSection[] sections = chunk.getSections();
            for (int i = 0; i < sections.length; i++) {
                if (sections[i].hasOnlyAir() || !sections[i].maybeHas(b -> b.is(ModBlocks.SNAIL.get()))) continue;
                int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
                for (int k = 0; k < 4096; k++) {
                    if (sections[i].getBlockState(k & 15, k >> 8, k >> 4 & 15).is(ModBlocks.SNAIL.get()))
                        chunk.getBlockEntity(new BlockPos(chunk.getPos().getMinBlockX() + (k & 15), y0 + (k >> 8), chunk.getPos().getMinBlockZ() + (k >> 4 & 15)), LevelChunk.EntityCreationType.IMMEDIATE);
                }
            }
        }
    }
}
