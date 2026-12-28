package com.huwng.alterna.site.crate;

import com.huwng.alterna.Alterna;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** What someone does with the box in their hands. */
public record CrateActionPayload(byte action) implements CustomPacketPayload {
    public static final byte SET_DOWN = 0, THROW = 1, LEFT = 2, RIGHT = 3, STRAIGHTEN = 4;
    public static final Type<CrateActionPayload> TYPE = new Type<>(Alterna.id("crate_action"));
    public static final StreamCodec<ByteBuf, CrateActionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE, CrateActionPayload::action, CrateActionPayload::new);

    public void apply(Player player) {
        CrateEntity crate = CrateEntity.carriedBy(player);
        if (crate == null) return;
        switch (this.action) {
            case SET_DOWN -> crate.letGo(null);
            case THROW -> crate.throwFrom(player);
            case LEFT -> crate.turnBy(1);
            case RIGHT -> crate.turnBy(-1);
            case STRAIGHTEN -> crate.straighten();
            default -> {
            }
        }
    }

    @Override
    public Type<CrateActionPayload> type() {
        return TYPE;
    }
}
