package com.huwng.alterna.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.ModDataComponents;
import com.huwng.alterna.item.RadioItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

/** The player turned a knob of the radio in this hand. */
public record RadioTunePayload(boolean offHand, RadioSettings settings) implements CustomPacketPayload {
    public static final Type<RadioTunePayload> TYPE = new Type<>(Alterna.id("radio_tune"));
    public static final StreamCodec<ByteBuf, RadioTunePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RadioTunePayload::offHand, RadioSettings.STREAM_CODEC, RadioTunePayload::settings, RadioTunePayload::new);

    public void apply(ServerPlayer player) {
        ItemStack stack = player.getItemInHand(this.offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!RadioItem.is(stack) || player.isSpectator()) return;
        stack.set(ModDataComponents.RADIO_SETTINGS, this.settings.valid());
        // The client has turned its own already. Sending it back would make the knob jump while it still turns.
        int slot = this.offHand ? InventoryMenu.SHIELD_SLOT : InventoryMenu.USE_ROW_SLOT_START + player.getInventory().getSelectedSlot();
        if (player.containerMenu == player.inventoryMenu) player.inventoryMenu.setRemoteSlot(slot, stack.copy());
    }

    @Override
    public Type<RadioTunePayload> type() {
        return TYPE;
    }
}
