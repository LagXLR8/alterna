package com.huwng.alterna.block.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaAttachments;
import com.huwng.alterna.climb.ClimbState;
import com.huwng.alterna.worldgen.FrostlaceShelf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Being thrown about, by a gust of the blizzard or a snow boulder: until one comes to rest one cannot do anything.
 * The server decides when it begins and ends; how the body spins is up to the clients.
 *
 * @param round goes up with every throw, 0 while on one's feet
 * @param x     spin at the start, radians a tick around the axes of the world
 */
@EventBusSubscriber(modid = Alterna.MODID)
public record Tumble(int round, float x, float y, float z) {
    public static final Tumble NONE = new Tumble(0, 0, 0, 0);
    public static final StreamCodec<RegistryFriendlyByteBuf, Tumble> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Tumble::round, ByteBufCodecs.FLOAT, Tumble::x,
            ByteBufCodecs.FLOAT, Tumble::y, ByteBufCodecs.FLOAT, Tumble::z, Tumble::new);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Tumble>> STATE = AlternaAttachments.ATTACHMENT_TYPES.register("tumble",
            () -> AttachmentType.builder(() -> NONE).sync(CODEC).build());

    /** Seconds between two gusts that can throw someone: down at the lake, and on the summit. */
    private static final double RARE = 90, OFTEN = 9;
    /** How often crouching is enough to stay put. */
    private static final float CROUCH = 0.65F;
    /** Ticks at rest before one is on one's feet again, and the longest it can take altogether. */
    private static final int REST = 16, LONGEST = 260;

    private static final class Course {
        int round, age, rest, warning;
    }

    private static final Map<Player, Course> COURSES = new WeakHashMap<>();

    public static Tumble of(Player player) {
        return player.getExistingData(STATE).orElse(NONE);
    }

    public static boolean is(Player player) {
        return of(player).round != 0;
    }

    /** Nobody who flies, sits on something or only watches. */
    private static boolean loose(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.isPassenger() && !player.isSleeping();
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (is(player)) {
            Course c = COURSES.computeIfAbsent(player, p -> new Course());
            c.age++;
            if (player.onGround() || player.isInWater()) c.rest++;
            else c.rest = Math.max(0, c.rest - 2);
            if (c.rest > REST || c.age > LONGEST || !loose(player)) player.setData(STATE, NONE);
            return;
        }
        if (player.getEyeY() < FrostlaceShelf.WATER_Y || !Blizzard.inside(player.level(), player.blockPosition())) return;
        Course c = COURSES.computeIfAbsent(player, p -> new Course());
        RandomSource random = player.getRandom();
        long time = player.level().getGameTime();
        if (c.warning > 0) {
            if (--c.warning > 0) return;
            float storm = Blizzard.exposure(player);
            // the axes hold; the rope does not, but it ends the fall
            if (storm <= 0 || !loose(player) || player.isInWater() || ClimbState.of(player).hanging() || player.isShiftKeyDown() && random.nextFloat() < CROUCH) return;
            float high = Blizzard.height(player.getY());
            Vec3 wind = Blizzard.wind(time, 0).yRot((random.nextFloat() - 0.5F) * 0.7F);
            drift(player.level(), player.getEyePosition(), wind);
            toss(player, wind, (0.25F + 0.75F * high) * (1 - 0.3F * StormCave.of(player).forest(player.getX(), player.getZ())));
            return;
        }
        double every = 20 * RARE * Math.pow(OFTEN / RARE, Blizzard.height(player.getY())) * (1 + 1.5 * StormCave.of(player).forest(player.getX(), player.getZ()));
        if (random.nextDouble() * every > 1 - Blizzard.calm(time) || !loose(player) || player.isInWater() || Blizzard.exposure(player) <= 0) return;
        // it can be heard coming
        c.warning = 15 + random.nextInt(8);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModFrost.GUST.get(), SoundSource.WEATHER, 1.6F, 0.9F + 0.2F * random.nextFloat());
    }

    /** A sheet of snow going past. */
    private static void drift(ServerLevel level, Vec3 at, Vec3 wind) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 16; i++) level.sendParticles(ModFrost.BLIZZARD_GUST.get(), at.x - wind.x * 5 + random.nextGaussian() * 2.5, at.y + random.nextGaussian() * 1.4,
                at.z - wind.z * 5 + random.nextGaussian() * 2.5, 0, wind.x * 1.3, 0.7, wind.z * 1.3, 1);
    }

    /** Throws someone that way. force: 0 a hard push .. 1 far over the edge. */
    public static void toss(ServerPlayer player, Vec3 way, float force) {
        if (!loose(player)) return;
        RandomSource random = player.getRandom();
        Course c = COURSES.computeIfAbsent(player, p -> new Course());
        c.round++;
        c.age = c.rest = c.warning = 0;
        double far = 0.65 + (0.75 + 0.6 * random.nextDouble()) * force, up = 0.5 + 0.4 * force + 0.15 * random.nextDouble();
        player.setDeltaMovement(way.x * far, up, way.z * far);
        player.hurtMarked = true;
        // over head and heels in the direction of the throw, with a twist
        float spin = 0.20F + 0.16F * force;
        player.setData(STATE, new Tumble(c.round, (float) way.z * spin, (random.nextFloat() - 0.5F) * 0.22F, (float) -way.x * spin));
    }
}
