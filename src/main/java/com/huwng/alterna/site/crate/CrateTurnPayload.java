package com.huwng.alterna.site.crate;

import com.huwng.alterna.Alterna;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** Someone turns the box in their hands with the mouse: by how many degrees, across and over. */
public record CrateTurnPayload(float across, float over) implements CustomPacketPayload {
    public static final Type<CrateTurnPayload> TYPE = new Type<>(Alterna.id("crate_turn"));
    public static final StreamCodec<ByteBuf, CrateTurnPayload> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, CrateTurnPayload::across, ByteBufCodecs.FLOAT, CrateTurnPayload::over, CrateTurnPayload::new);

    public void apply(Player player) {
        CrateEntity crate = CrateEntity.carriedBy(player);
        if (crate != null && Float.isFinite(this.across) && Float.isFinite(this.over)) crate.turnOver(this.across, this.over);
    }

    @Override
    public Type<CrateTurnPayload> type() {
        return TYPE;
    }
}
