package com.huwng.alterna.client.site;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.crate.CrateActionPayload;
import com.huwng.alterna.site.crate.CrateEntity;
import com.huwng.alterna.site.laser.LaserPointerItem;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import com.huwng.alterna.site.crate.CrateTurnPayload;
import com.huwng.alterna.site.fan.FanBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class SiteClient {
    /** The laser pointer shows the colour it is set to. */
    record LaserTint() implements ItemTintSource {
        static final MapCodec<LaserTint> CODEC = MapCodec.unit(new LaserTint());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(LaserPointerItem.color(stack));
        }

        @Override
        public MapCodec<LaserTint> type() {
            return CODEC;
        }
    }

    private static @Nullable CrateEntity carried;
    private static double wheel;
    public static final KeyMapping TURN = new KeyMapping("key.alterna.turn_crate", InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY);
    private static float across, over;
    private static int turning;
    private static boolean moved;

    @SubscribeEvent
    static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Site.CRATE.get(), PhysicalRenderer.Crates::new);
        event.registerEntityRenderer(Site.GLOW_CUBE.get(), PhysicalRenderer.Cubes::new);
        event.registerBlockEntityRenderer(Site.BIG_DOOR_ENTITY.get(), context -> new BigDoorRenderer());
        event.registerBlockEntityRenderer(Site.TUBE_LIGHT_ENTITY.get(), context -> new TubeLightRenderer());
        event.registerBlockEntityRenderer(Site.EXIT_SIGN_ENTITY.get(), context -> new ExitSignRenderer());
        event.registerBlockEntityRenderer(Site.FAN_ENTITY.get(), context -> new SpinningRenderer.Fans());
        event.registerBlockEntityRenderer(Site.PIPE_VALVE_ENTITY.get(), context -> new SpinningRenderer.Valves());
        FanBlockEntity.whirring = FanSound::keepUp;
    }

    @SubscribeEvent
    static void onBlockModels(RegisterBlockStateModels event) {
        event.registerModel(Alterna.id("wide"), WideModel.Unbaked.CODEC);
        event.registerModel(Alterna.id("cable"), CableModel.Unbaked.CODEC);
    }

    @SubscribeEvent
    static void onKeys(RegisterKeyMappingsEvent event) {
        event.register(TURN);
    }

    @SubscribeEvent
    static void onScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(Site.CRATE_MENU.get(), CrateScreen::new);
    }

    @SubscribeEvent
    static void onModels(ModelEvent.RegisterStandalone event) {
        ModelParts.register(event);
    }

    @SubscribeEvent
    static void onTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Alterna.id("laser"), LaserTint.CODEC);
    }

    @SubscribeEvent
    static void onPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(Halo.PIPELINE);
    }

    @SubscribeEvent
    static void onLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, Alterna.id("crate_label"), SiteClient::drawLabel);
    }

    // ---- with a box in the hands, the mouse is for the box

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        carried = mc.player == null || mc.level == null ? null : CrateEntity.carriedBy(mc.player);
        if (carried != null && TURN.isDown()) {
            if (turning++ == 0) moved = false;
            if (across != 0.0F || over != 0.0F) ClientPacketDistributor.sendToServer(new CrateTurnPayload(across, over));
        } else {
            // only tapped: straight again
            if (carried != null && turning > 0 && turning <= 6 && !moved) ClientPacketDistributor.sendToServer(new CrateActionPayload(CrateActionPayload.STRAIGHTEN));
            turning = 0;
        }
        across = over = 0.0F;
    }

    /** The mouse was moved this far. Returns true if that went into the box in the hands. */
    public static boolean turnBox(double x, double y) {
        if (carried == null || carried.isRemoved() || !TURN.isDown()) return false;
        across += (float) x * 0.3F;
        over += (float) y * 0.3F;
        moved |= x != 0.0 || y != 0.0;
        return true;
    }

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (carried == null || carried.isRemoved()) return;
        event.setCanceled(true);
        event.setSwingHand(event.isAttack());
        if (!event.isAttack() && (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND)) return;
        ClientPacketDistributor.sendToServer(new CrateActionPayload(event.isAttack() ? CrateActionPayload.THROW : CrateActionPayload.SET_DOWN));
        carried = null;
    }

    @SubscribeEvent
    static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (carried == null || carried.isRemoved() || Minecraft.getInstance().screen != null) return;
        // with shift held some mice and touchpads scroll sideways
        wheel += event.getScrollDeltaY() != 0.0 ? event.getScrollDeltaY() : -event.getScrollDeltaX();
        event.setCanceled(true);
        while (Math.abs(wheel) >= 1.0) {
            ClientPacketDistributor.sendToServer(new CrateActionPayload(wheel > 0.0 ? CrateActionPayload.LEFT : CrateActionPayload.RIGHT));
            wheel -= Math.signum(wheel);
        }
    }

    // ---- what is in the box that is looked at

    private static void drawLabel(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || carried != null || !(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof CrateEntity crate)) return;
        List<Component> lines = new ArrayList<>();
        lines.add(crate.hasCustomName() ? crate.getName().copy().withStyle(ChatFormatting.ITALIC) : crate.getName());
        ItemStack most = crate.most();
        lines.add((most.isEmpty() ? Component.translatable("gui.alterna.crate.empty")
                : crate.others() == 0 ? Component.translatable("gui.alterna.crate.holds", most.getHoverName(), crate.mostCount())
                : Component.translatable("gui.alterna.crate.more", most.getHoverName(), crate.mostCount(), crate.others())).withStyle(ChatFormatting.GRAY));
        Font font = mc.font;
        int width = Math.max(font.width(lines.get(0)), font.width(lines.get(1))), x = graphics.guiWidth() / 2 + 12, y = graphics.guiHeight() / 2 + 10;
        TooltipRenderUtil.extractTooltipBackground(graphics, x, y, width, 20, null);
        graphics.text(font, lines.get(0), x, y, 0xFFFFFFFF, true);
        graphics.text(font, lines.get(1), x, y + 11, 0xFFFFFFFF, true);
    }

    private SiteClient() {
    }
}
