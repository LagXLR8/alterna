package com.huwng.alterna.client.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.ModItems;
import com.huwng.alterna.item.RadioItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** In first person: up to the mouth to talk, and in front of the eyes to turn the knobs. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class RadioInHand implements IClientItemExtensions {
    private final float[] talk = new float[2], tune = new float[2];
    private final long[] last = new long[2];

    @SubscribeEvent
    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new RadioInHand(), ModItems.RADIO.get());
    }

    @SubscribeEvent
    static void registerDisplay(RegisterSpecialModelRendererEvent event) {
        event.register(Alterna.id("radio_display"), RadioDisplay.Unbaked.CODEC);
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partialTick, float equip, float swing) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        int i = hand.ordinal(), side = arm == HumanoidArm.RIGHT ? 1 : -1;
        long now = System.nanoTime();
        float seconds = Math.min((now - this.last[i]) / 1.0E9F, 0.1F);
        this.last[i] = now;
        boolean talking = RadioItem.isSending(player) && player.getUsedItemHand() == hand;
        this.talk[i] += ((talking ? 1.0F : 0.0F) - this.talk[i]) * (1.0F - (float) Math.exp(-seconds / 0.065F));
        this.tune[i] += ((RadioClient.heldWhileSneaking(player) == hand ? 1.0F : 0.0F) - this.tune[i]) * (1.0F - (float) Math.exp(-seconds / 0.09F));
        float talk = this.talk[i], tune = this.tune[i];

        float hit = Mth.sin(Mth.sqrt(swing) * Mth.PI);
        poseStack.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
        poseStack.translate(side * (-0.10F * hit), -0.06F * hit, -0.16F * hit);
        poseStack.translate(side * (-0.20F * talk - 0.36F * tune), 0.06F * talk + 0.16F * tune, 0.10F * talk + 0.12F * tune);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * (16.0F * talk + 13.0F * tune)));
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F * talk + 4.0F * tune));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * 10.0F * talk));
        return true;
    }
}
