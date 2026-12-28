package com.huwng.alterna.client.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.RadioItem;
import com.huwng.alterna.radio.RadioSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** The parts of the radio model that move or light up: both knobs, the screen and the lamp. In model pixels. */
public final class RadioDisplay implements SpecialModelRenderer<RadioDisplay.State> {
    /** bars: signal strength 0 to 5; lamp: 0 off, 1 receiving, 2 talking. */
    public record State(RadioSettings settings, int bars, int lamp, boolean tuning, boolean volume) {
    }

    private static final RenderType PARTS = RenderTypes.entityCutout(Alterna.id("textures/item/radio_parts.png"));
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static final int BACK_ON = 0xFF5A3C0E, BACK_OFF = 0xFF17160F, INK = 0xFFFFD070, FAINT = 0xFF7A5418;
    /** Digits three pixels wide and five high, rows from the top, left pixel highest. */
    private static final int[] DIGITS = {075557, 026227, 071747, 071717, 055711, 074717, 074757, 071111, 075757, 075717};
    private static final float PIXEL = 0.18F;
    private static final float FRONT = 9.51F;

    @Override
    public @Nullable State extractArgument(ItemStack stack) {
        RadioSettings settings = RadioItem.settings(stack);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return new State(settings, 0, 0, false, false);
        // the stack does not say who holds it, but there are never many it could be
        for (Player player : mc.level.players()) {
            if (player.getMainHandItem() != stack && player.getOffhandItem() != stack) continue;
            boolean talking = RadioItem.isSending(player) && player.getUseItem() == stack;
            RadioClient.Loudspeaker speaker = RadioClient.speakerOf(player);
            boolean receiving = speaker != null && !speaker.senders.isEmpty() && RadioItem.listeningTo(player) == stack;
            int bars = talking ? 5 : receiving ? Mth.clamp(1 + (int) (speaker.signal.margin / 4.0F), 1, 5) : 0;
            boolean tuning = player == mc.player && RadioClient.heldWhileSneaking(mc.player) != null;
            return new State(settings, bars, !settings.on() ? 0 : talking ? 2 : receiving ? 1 : 0, tuning, tuning && RadioClient.volumeKnob);
        }
        return new State(settings, 0, 0, false, false);
    }

    @Override
    public void submit(@Nullable State state, PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (state == null) return;
        poseStack.pushPose();
        poseStack.scale(0.0625F, 0.0625F, 0.0625F);
        RadioSettings settings = state.settings;
        knob(poseStack, collector, 8.5F, -settings.channel() * 14.0F, light, overlay);
        knob(poseStack, collector, 10.25F, 130.0F - settings.volume() * 26.0F, light, overlay);
        collector.submitCustomGeometry(poseStack, PARTS, (pose, buffer) -> new Painter(pose, buffer, light, overlay).screen(state));
        poseStack.popPose();
    }

    private static void knob(PoseStack poseStack, SubmitNodeCollector collector, float x, float degrees, int light, int overlay) {
        float half = 0.5F, height = 1.0F;
        poseStack.pushPose();
        poseStack.translate(x, 9.0F, 8.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(degrees));
        collector.submitCustomGeometry(poseStack, PARTS, (pose, buffer) -> {
            float u = 0.25F, v = 0.5F;
            for (int side = 0; side < 4; side++) {
                float nx = side == 0 ? 1.0F : side == 1 ? -1.0F : 0.0F, nz = side == 2 ? 1.0F : side == 3 ? -1.0F : 0.0F;
                // along the side, seen from outside from left to right
                float tx = nz, tz = -nx;
                vertex(pose, buffer, nx * half - tx * half, height, nz * half - tz * half, -1, u, 0.0F, nx, 0.0F, nz, light, overlay);
                vertex(pose, buffer, nx * half - tx * half, 0.0F, nz * half - tz * half, -1, u, 0.25F, nx, 0.0F, nz, light, overlay);
                vertex(pose, buffer, nx * half + tx * half, 0.0F, nz * half + tz * half, -1, v, 0.25F, nx, 0.0F, nz, light, overlay);
                vertex(pose, buffer, nx * half + tx * half, height, nz * half + tz * half, -1, v, 0.0F, nx, 0.0F, nz, light, overlay);
            }
            vertex(pose, buffer, -half, height, -half, -1, 0.5F, 0.0F, 0.0F, 1.0F, 0.0F, light, overlay);
            vertex(pose, buffer, -half, height, half, -1, 0.5F, 0.25F, 0.0F, 1.0F, 0.0F, light, overlay);
            vertex(pose, buffer, half, height, half, -1, 0.75F, 0.25F, 0.0F, 1.0F, 0.0F, light, overlay);
            vertex(pose, buffer, half, height, -half, -1, 0.75F, 0.0F, 0.0F, 1.0F, 0.0F, light, overlay);
        });
        poseStack.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, int color, float u, float v, float nx, float ny, float nz, int light, int overlay) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    private record Painter(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        private void box(float x0, float y0, float x1, float y1, float z, int color, boolean lit) {
            int light = lit ? FULL_BRIGHT : this.light;
            vertex(this.pose, this.buffer, x0, y1, z, color, 0.06F, 0.06F, 0.0F, 0.0F, 1.0F, light, this.overlay);
            vertex(this.pose, this.buffer, x0, y0, z, color, 0.06F, 0.19F, 0.0F, 0.0F, 1.0F, light, this.overlay);
            vertex(this.pose, this.buffer, x1, y0, z, color, 0.19F, 0.19F, 0.0F, 0.0F, 1.0F, light, this.overlay);
            vertex(this.pose, this.buffer, x1, y1, z, color, 0.19F, 0.06F, 0.0F, 0.0F, 1.0F, light, this.overlay);
        }

        /** The top left corner is at x, y. */
        private void digit(int digit, float x, float y, int color) {
            for (int row = 0; row < 5; row++) {
                int pixels = DIGITS[digit] >> 3 * (4 - row) & 7;
                for (int column = 0; column < 3; column++) if ((pixels >> 2 - column & 1) != 0) this.pixels(x, y, column, row, 1, 1, color);
            }
        }

        private void pixels(float x, float y, int column, int row, int wide, int high, int color) {
            this.box(x + column * PIXEL, y - (row + high) * PIXEL, x + (column + wide) * PIXEL, y - row * PIXEL, FRONT + 0.02F, color, true);
        }

        private void screen(State state) {
            RadioSettings settings = state.settings;
            boolean on = settings.on();
            int lamp = state.lamp == 2 ? 0xFFFF3B25 : state.lamp == 1 ? 0xFF5CFF5A : 0;
            if (lamp != 0) this.box(9.0F, 8.0F, 10.0F, 9.0F, FRONT, lamp, true);
            this.box(6.0F, 6.0F, 10.0F, 8.0F, FRONT, on ? BACK_ON : BACK_OFF, on);
            if (!on) return;
            // 22 by 11 pixels: the frequency, below it the signal on the left and the volume on the right
            float left = 5.93F, top = 8.0F;
            int ink = state.tuning && state.volume ? FAINT : INK, channel = settings.channel();
            for (int i = 0, unit = 10000, column = 1; i < 5; i++, unit /= 10, column += 4) {
                if (i == 3) {
                    this.pixels(left, top, column, 5, 1, 1, ink);
                    column += 2;
                }
                this.digit(channel / unit % 10, left + column * PIXEL, top - PIXEL, ink);
            }
            for (int i = 0; i < 5; i++) this.pixels(left, top, 1 + i * 2, 9 - i / 2, 1, 1 + i / 2, i < state.bars ? INK : FAINT);
            int level = state.tuning && !state.volume ? FAINT : INK;
            if (settings.volume() < 10) this.pixels(left, top, 11 + settings.volume(), 9, 10 - settings.volume(), 1, FAINT);
            if (settings.volume() > 0) this.pixels(left, top, 11, 8, settings.volume(), 2, level);
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(6.0F, 6.0F, 7.3F).div(16.0F));
        output.accept(new Vector3f(11.0F, 10.0F, 9.6F).div(16.0F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<State> {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<State> bake(SpecialModelRenderer.BakingContext context) {
            return new RadioDisplay();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
