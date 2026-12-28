package com.huwng.alterna.client.flashlight;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.FlashlightItem;
import com.huwng.alterna.item.ScannerItem;
import com.huwng.alterna.site.laser.LaserPointerItem;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Keeps the tube of every flashlight, laser pointer and scanner that lies about, and draws it in place of the flat turning item. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class DroppedFlashlights {
    /** From the feet of the item entity to the middle of the tube, and how the tube is turned. */
    public record Lying(Vec3 offset, Quaternionf rotation) {
    }

    /** The render state of an item entity (FlashlightItemEntityStateMixin). NeoForge's own data would be cleared again before drawing. */
    public interface Carrier {
        void alterna$setLying(@Nullable Lying lying);

        @Nullable Lying alterna$lying();
    }

    private static final Int2ObjectMap<DroppedFlashlight> TUBES = new Int2ObjectOpenHashMap<>();
    private static @Nullable ClientLevel level;

    private static boolean tumbles(ItemStack stack) {
        return FlashlightItem.is(stack) || stack.getItem() instanceof LaserPointerItem || stack.getItem() instanceof ScannerItem;
    }

    /** Middle of the tube of an item that tumbles, and which way its front end looks. */
    public static Vec3 middle(ItemEntity item, float partial) {
        return of(item).position(partial);
    }

    public static Vec3 ahead(ItemEntity item, float partial) {
        return new Vec3(of(item).rotation(partial).transform(new Vector3f(0.0F, -1.0F, 0.0F)));
    }

    static DroppedFlashlight of(ItemEntity item) {
        DroppedFlashlight tube = TUBES.get(item.getId());
        if (tube == null) TUBES.put(item.getId(), tube = new DroppedFlashlight(item));
        return tube;
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            level = mc.level;
            TUBES.clear();
        }
        if (level == null || mc.isPaused()) return;
        if (!TUBES.isEmpty()) TUBES.int2ObjectEntrySet().removeIf(tube -> !(level.getEntity(tube.getIntKey()) instanceof ItemEntity item) || !tumbles(item.getItem()));
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ItemEntity item && tumbles(item.getItem()) && !level.tickRateManager().isEntityFrozen(item)) of(item).tick(item);
        }
    }

    public static void extract(ItemEntity item, ItemEntityRenderState state, float partial, ItemModelResolver models) {
        if (!tumbles(item.getItem())) {
            ((Carrier) state).alterna$setLying(null);
            return;
        }
        DroppedFlashlight tube = of(item);
        ((Carrier) state).alterna$setLying(new Lying(tube.position(partial).subtract(state.x, state.y, state.z), tube.rotation(partial)));
        models.updateForNonLiving(state.item, item.getItem(), ItemDisplayContext.NONE, item);
    }

    /** Returns false for all other items. */
    public static boolean submit(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        Lying lying = ((Carrier) state).alterna$lying();
        if (lying == null || state.item.isEmpty()) return false;
        poseStack.pushPose();
        poseStack.translate(lying.offset.x, lying.offset.y, lying.offset.z);
        poseStack.mulPose(lying.rotation);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        return true;
    }

    private DroppedFlashlights() {
    }
}
