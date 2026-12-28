package com.huwng.alterna.block.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaAttachments;
import com.huwng.alterna.worldgen.FrostlaceShelf;
import com.huwng.alterna.worldgen.GiantCrackParams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Where the ice cave nearest to a player lies, so that their game can draw the storm inside it and nowhere else: only the
 * server knows the seed.
 *
 * @param x  the middle of its mouth
 * @param dx which way it goes in from there, one block long; 0, 0 when there is none
 */
@EventBusSubscriber(modid = Alterna.MODID)
public record StormCave(double x, double z, float dx, float dz) {
    public static final StormCave NONE = new StormCave(0, 0, 0, 0);
    public static final StreamCodec<RegistryFriendlyByteBuf, StormCave> CODEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, StormCave::x, ByteBufCodecs.DOUBLE, StormCave::z,
            ByteBufCodecs.FLOAT, StormCave::dx, ByteBufCodecs.FLOAT, StormCave::dz, StormCave::new);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StormCave>> STATE = AlternaAttachments.ATTACHMENT_TYPES.register("storm_cave",
            () -> AttachmentType.builder(() -> NONE).sync(CODEC).build());

    public static StormCave of(Player player) {
        return player.getExistingData(STATE).orElse(NONE);
    }

    public boolean exists() {
        return this.dx != 0 || this.dz != 0;
    }

    /** How far inside the cave this is, negative in front of the mouth. */
    public double in(double x, double z) {
        return (x - this.x) * this.dx + (z - this.z) * this.dz;
    }

    /** How far to the side of its middle line. */
    public double aside(double x, double z) {
        return (z - this.z) * this.dx - (x - this.x) * this.dz;
    }

    /** How far into the forests of the side hall this is, 0..1: the storm is milder there. */
    public float forest(double x, double z) {
        return this.exists() ? (float) FrostlaceShelf.forest(-this.aside(x, z)) : 0;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 5) return;
        StormCave cave = NONE;
        if (player.level().dimension() == Level.OVERWORLD && player.getY() < 0) {
            FrostlaceShelf shelf = GiantCrackParams.nearestFrostlaceShelf(player.level(), player.blockPosition(), 1);
            if (shelf != null) cave = shelf.stormCave();
        }
        if (!cave.equals(of(player))) player.setData(STATE, cave);
    }
}
