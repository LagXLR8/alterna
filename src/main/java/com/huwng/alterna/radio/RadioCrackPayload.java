package com.huwng.alterna.radio;

import com.huwng.alterna.Alterna;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Lightning struck somewhere around, and the radio cracks. */
public record RadioCrackPayload(float size) implements CustomPacketPayload {
    public static final Type<RadioCrackPayload> TYPE = new Type<>(Alterna.id("radio_crack"));
    public static final StreamCodec<ByteBuf, RadioCrackPayload> CODEC = ByteBufCodecs.FLOAT.map(RadioCrackPayload::new, RadioCrackPayload::size);

    @Override
    public Type<RadioCrackPayload> type() {
        return TYPE;
    }
}
