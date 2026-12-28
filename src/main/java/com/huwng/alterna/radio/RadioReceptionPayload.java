package com.huwng.alterna.radio;

import com.huwng.alterna.Alterna;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What the radio of one player receives right now, for that player and whoever stands near enough to hear it. */
public record RadioReceptionPayload(UUID holder, int volume, List<Sender> senders) implements CustomPacketPayload {
    /** offset: steps the sender is off the channel; tone: it has no voice, only a key. */
    public record Sender(UUID id, float margin, int offset, boolean tone) {
        private static final StreamCodec<ByteBuf, Sender> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Sender::id, ByteBufCodecs.FLOAT, Sender::margin, ByteBufCodecs.VAR_INT, Sender::offset, ByteBufCodecs.BOOL, Sender::tone, Sender::new);
    }

    public static final Type<RadioReceptionPayload> TYPE = new Type<>(Alterna.id("radio_reception"));
    public static final StreamCodec<ByteBuf, RadioReceptionPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RadioReceptionPayload::holder, ByteBufCodecs.VAR_INT, RadioReceptionPayload::volume,
            Sender.CODEC.apply(ByteBufCodecs.list(4)), RadioReceptionPayload::senders, RadioReceptionPayload::new);

    /** The voice chat channel on which one sender comes out of one radio. */
    public static UUID channel(UUID holder, UUID sender) {
        return new UUID(holder.getMostSignificantBits() ^ Long.rotateLeft(sender.getMostSignificantBits(), 17), holder.getLeastSignificantBits() ^ Long.rotateLeft(sender.getLeastSignificantBits(), 29));
    }

    @Override
    public Type<RadioReceptionPayload> type() {
        return TYPE;
    }
}
