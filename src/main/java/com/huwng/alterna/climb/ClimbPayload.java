package com.huwng.alterna.climb;

import com.huwng.alterna.Alterna;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * What a climber does. Climbers move themselves, as players do; the server checks it, tells the others, and looks after the ice.
 *
 * @param amount for blows how hard, for the rope how much is out or how fast the fall was
 */
public record ClimbPayload(byte action, boolean left, Vec3 at, Direction face, float amount) implements CustomPacketPayload {
    /** The pick hits something; it holds; it is out; screw in; into or out of the rope at the screw looked at; rope length; the rope stops a fall. */
    public static final byte BLOW = 0, HOLD = 1, FREE = 2, SCREW = 3, CLIP = 4, ROPE = 5, CAUGHT = 6, TURN = 7;
    public static final Type<ClimbPayload> TYPE = new Type<>(Alterna.id("climb"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BYTE, ClimbPayload::action, ByteBufCodecs.BOOL, ClimbPayload::left,
            Vec3.STREAM_CODEC, ClimbPayload::at, Direction.STREAM_CODEC, ClimbPayload::face, ByteBufCodecs.FLOAT, ClimbPayload::amount, ClimbPayload::new);

    @Override
    public Type<ClimbPayload> type() {
        return TYPE;
    }
}
