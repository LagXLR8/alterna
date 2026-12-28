package com.huwng.alterna.climb;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What everyone has to know about someone who climbs.
 *
 * @param anchors what the rope runs through, from the far end: entity numbers of ice screws, or of another climber
 * @param paid    how much rope there is from the last of them to the climber
 */
public record ClimbState(Optional<Hold> left, Optional<Hold> right, List<Integer> anchors, float paid) {
    public static final ClimbState NONE = new ClimbState(Optional.empty(), Optional.empty(), List.of(), 0.0F);

    /** Where a pick is stuck, and which way the surface looks there. */
    public record Hold(Vec3 at, Direction face) {
        static final StreamCodec<RegistryFriendlyByteBuf, Hold> CODEC = StreamCodec.composite(Vec3.STREAM_CODEC, Hold::at, Direction.STREAM_CODEC, Hold::face, Hold::new);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ClimbState> CODEC = StreamCodec.composite(ByteBufCodecs.optional(Hold.CODEC), ClimbState::left,
            ByteBufCodecs.optional(Hold.CODEC), ClimbState::right, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(64)), ClimbState::anchors, ByteBufCodecs.FLOAT, ClimbState::paid, ClimbState::new);

    public static ClimbState of(Player player) {
        return player.getExistingData(Climb.STATE).orElse(NONE);
    }

    public Optional<Hold> hold(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? this.left : this.right;
    }

    public ClimbState with(HumanoidArm arm, Optional<Hold> hold) {
        return arm == HumanoidArm.LEFT ? new ClimbState(hold, this.right, this.anchors, this.paid) : new ClimbState(this.left, hold, this.anchors, this.paid);
    }

    public ClimbState rope(List<Integer> anchors, float paid) {
        return new ClimbState(this.left, this.right, List.copyOf(anchors), paid);
    }

    public boolean hanging() {
        return this.left.isPresent() || this.right.isPresent();
    }

    public boolean roped() {
        return !this.anchors.isEmpty();
    }
}
