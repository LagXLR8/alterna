package com.huwng.alterna.network;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.FlashlightItem;
import com.huwng.alterna.site.laser.LaserPointerItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Somebody points a flashlight elsewhere than where they look: how far to the side and down, in degrees.
 * The player's own game tells the server, and the server tells everybody who sees the player.
 */
public record FlashlightAimPayload(int entity, byte yaw, byte pitch) implements CustomPacketPayload {
    /** As far as a wrist and an arm go. */
    public static final float WIDEST = 85.0F, STEEPEST = 70.0F;

    public static final Type<FlashlightAimPayload> TYPE = new Type<>(Alterna.id("flashlight_aim"));
    public static final StreamCodec<ByteBuf, FlashlightAimPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FlashlightAimPayload::entity, ByteBufCodecs.BYTE, FlashlightAimPayload::yaw, ByteBufCodecs.BYTE, FlashlightAimPayload::pitch, FlashlightAimPayload::new);

    public static FlashlightAimPayload of(int entity, Vec2 aim) {
        return new FlashlightAimPayload(entity, (byte) Math.round(aim.x), (byte) Math.round(aim.y));
    }

    /** A flashlight or a laser pointer that is on. */
    public static boolean points(ItemStack stack) {
        return FlashlightItem.isLit(stack) || LaserPointerItem.isOn(stack);
    }

    public void passOn(ServerPlayer player) {
        boolean centred = this.yaw == 0 && this.pitch == 0;
        if (!centred && !points(player.getMainHandItem()) && !points(player.getOffhandItem())) return;
        byte yaw = (byte) Math.clamp(this.yaw, -WIDEST, WIDEST), pitch = (byte) Math.clamp(this.pitch, -STEEPEST, STEEPEST);
        PacketDistributor.sendToPlayersTrackingEntity(player, new FlashlightAimPayload(player.getId(), yaw, pitch));
    }

    @Override
    public Type<FlashlightAimPayload> type() {
        return TYPE;
    }
}
