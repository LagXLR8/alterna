package com.huwng.alterna.client.site;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.site.crate.CrateEntity;
import com.huwng.alterna.site.door.CrowbarItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Both hands under a box, and both on the crowbar. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class HoldingPose implements IClientItemExtensions {
    /** For the arms of a player model: half the width of the box they have in their hands. */
    public static final ContextKey<Float> BOX = new ContextKey<>(Alterna.id("held_box"));
    /** How far the arms are up, 0..1. */
    private static float raised;

    @SubscribeEvent
    static void registerArms(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                CrateEntity crate = avatar instanceof Player player ? CrateEntity.carriedBy(player) : null;
                state.setRenderData(BOX, crate == null ? null : (float) Math.max(crate.size().x, crate.size().z) * 0.5F);
            }
        });
    }

    @SubscribeEvent
    static void registerCrowbar(RegisterClientExtensionsEvent event) {
        event.registerItem(new HoldingPose(), com.huwng.alterna.site.Site.CROWBAR.get());
    }

    /** One pull with the crowbar: slowly on, a jerk, and back. */
    public static float pull(float ticks) {
        float t = ticks % CrowbarItem.PULL / CrowbarItem.PULL;
        return t < 0.5F ? 0.35F * Mth.sin(t * Mth.PI) : t < 0.72F ? Mth.lerp((t - 0.5F) / 0.22F, 0.35F, 1.0F) : 1.0F - Mth.square((t - 0.72F) / 0.28F);
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float partial, float equip, float swing) {
        if (!player.isUsingItem() || player.getUseItem().getItem() != stack.getItem()) return false;
        float ticks = CrowbarItem.TICKS - player.getUseItemRemainingTicks() + partial, in = Mth.clamp(ticks / 6.0F, 0.0F, 1.0F), pull = pull(ticks), way = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        in = in * in * (3.0F - 2.0F * in);
        // the claw goes between the wings, then the long end is what is pulled at
        pose.translate(way * Mth.lerp(in, 0.56F, 0.34F + 0.16F * pull), -0.52F + equip * -0.6F + in * 0.10F - pull * 0.05F, -0.72F - in * 0.12F + pull * 0.10F);
        pose.mulPose(Axis.YP.rotationDegrees(way * in * (28.0F - 46.0F * pull)));
        pose.mulPose(Axis.XP.rotationDegrees(in * (-34.0F + 10.0F * pull)));
        pose.mulPose(Axis.ZP.rotationDegrees(way * in * (12.0F - 14.0F * pull)));
        return true;
    }

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        CrateEntity crate = player == null ? null : CrateEntity.carriedBy(player);
        if (crate == null) {
            raised = 0.0F;
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || player.isInvisible()) return;
        raised = Math.min(raised + mc.getDeltaTracker().getRealtimeDeltaTicks() * 0.2F, 1.0F);
        float up = raised * raised * (3.0F - 2.0F * raised), partial = event.getPartialTick();
        // where the box is, as the eyes see it
        CarrySway.Place place = CarrySway.of(crate, partial);
        if (place == null) return;
        Vec3 off = place.at().subtract(player.getEyePosition(partial));
        Vector3f box = off.toVector3f().rotate(mc.gameRenderer.getMainCamera().rotation().conjugate(new Quaternionf()));
        float half = (float) Math.max(crate.size().x, crate.size().z) * 0.5F, wide = half + 0.05F;
        AvatarRenderer<AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getPlayerRenderer(player);
        Identifier skin = player.getSkin().body().texturePath();
        for (int side = -1; side <= 1; side += 2) {
            boolean right = side > 0;
            Vector3f shoulder = new Vector3f(side * (wide + 0.12F), -0.86F - (1.0F - up) * 0.4F, 0.02F);
            Vector3f hand = new Vector3f(box.x + side * (wide - 0.05F), box.y - (float) crate.size().y * 0.08F - (1.0F - up) * 0.5F, box.z + half * 0.35F);
            Vector3f along = new Vector3f(hand).sub(shoulder).normalize();
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            // the arm is twelve pixels long: held so that the fist is at the box
            pose.translate(hand.x - along.x * 0.62F, hand.y - along.y * 0.62F, hand.z - along.z * 0.62F);
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), along));
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.translate(side * 5.0F / 16.0F, -2.0F / 16.0F, 0.0F);
            if (right) renderer.renderRightHand(pose, event.getSubmitNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE), player);
            else renderer.renderLeftHand(pose, event.getSubmitNodeCollector(), event.getPackedLight(), skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE), player);
            pose.popPose();
        }
    }
}
