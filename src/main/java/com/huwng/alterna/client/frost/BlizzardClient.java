package com.huwng.alterna.client.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.block.frost.Blizzard;
import com.huwng.alterna.block.frost.FrostFlora;
import com.huwng.alterna.block.frost.ModFrost;
import com.huwng.alterna.block.frost.StormCave;
import com.huwng.alterna.block.frost.Tumble;
import com.huwng.alterna.worldgen.FrostlaceShelf;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.joml.Vector3f;

/** What the storm in the ice cave looks, sounds and feels like: driving snow, fog one can hardly see through, wind, and gusts that shove. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class BlizzardClient {
    /** Flakes a tick at full storm, and clouds of blown snow. */
    private static final int FLAKES = 80;
    private static final float GUSTS = 4;
    /** How far one sees down at the water and on the summit, and during a lull. */
    private static final double VIEW_LOW = 14, VIEW_HIGH = 5, VIEW_LULL = 210;
    /** Indoors the storm begins this far away. */
    private static final float ROOM = 14;
    /** How far out of the cave it is heard. */
    private static final double HEARD = 45;
    /** How hard the wind pushes at its worst, in blocks per tick added each tick. */
    private static final double SHOVE = 0.06;

    private static final RandomSource RANDOM = RandomSource.create();
    /** 1 while the camera is in the cave. */
    private static float inside, insideBefore;
    /** The logarithm of how far one sees at the water and on the summit, and how near nothing of the storm is. */
    private static float low = 2.6F, lowBefore = 2.6F, high = 1.6F, highBefore = 1.6F, start, startBefore;
    /** How far the wind has carried the snow. */
    private static Vec3 blown = Vec3.ZERO, blownBefore = Vec3.ZERO;
    private static Howl howl;

    private BlizzardClient() {}

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModFrost.BLIZZARD_FLAKE.get(), set -> (options, level, x, y, z, xd, yd, zd, random) -> new BlizzardParticle(level, x, y, z, xd, yd, zd, false, set.get(random)));
        for (var leaf : List.of(FrostFlora.HOARWOOD_LEAF, FrostFlora.SANGFIR_LEAF)) event.registerSpriteSet(leaf.get(), set -> (options, level, x, y, z, xd, yd, zd, random) -> new LeafParticle(level, x, y, z, set.get(random)));
        event.registerSpriteSet(ModFrost.BLIZZARD_GUST.get(), set -> (options, level, x, y, z, xd, yd, zd, random) -> new BlizzardParticle(level, x, y, z, xd, yd, zd, true, set.get(random)));
    }

    /** Whether the camera is in the cave, 0..1. */
    public static float inside(float partial) {
        return Mth.lerp(partial, insideBefore, inside);
    }

    static float viewLow(float partial) {
        return Mth.lerp(partial, lowBefore, low);
    }

    static float viewHigh(float partial) {
        return Mth.lerp(partial, highBefore, high);
    }

    static Vec3 blown(float partial) {
        return blownBefore.lerp(blown, partial);
    }

    /** How far away it begins, so that one sees the walls of the room one is in. */
    public static float start(float partial) {
        return Mth.lerp(partial, startBefore, start);
    }

    /** Its colour: grayer higher up. */
    public static Vector3f color() {
        float dark = Blizzard.height(Minecraft.getInstance().gameRenderer.getMainCamera().position().y) * 0.13F;
        return new Vector3f(0.72F - dark, 0.81F - dark, 0.88F - dark * 0.9F);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        insideBefore = inside;
        lowBefore = low;
        highBefore = high;
        startBefore = start;
        blownBefore = blown;
        if (level == null || player == null) {
            inside = insideBefore = 0;
            return;
        }
        if (mc.isPaused()) return;
        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        BlockPos eye = BlockPos.containing(cam);
        long time = level.getGameTime();
        StormCave cave = StormCave.of(player);
        double in = cave.in(cam.x, cam.z);
        boolean here = Blizzard.inside(level, eye), room = here && Blizzard.covered(level, eye);
        float calm = Blizzard.calm(time), storm = here ? Blizzard.strength(cam.y, time) : 0, gust = Blizzard.gust(time, 0);
        Vec3 wind = Blizzard.wind(time, 0);
        double lull = Math.log(VIEW_LULL), swell = 0.22 * gust * (1 - calm);
        low += (float) (Mth.lerp(calm, Math.log(VIEW_LOW) - swell, lull) - low) * 0.05F;
        high += (float) (Mth.lerp(calm, Math.log(VIEW_HIGH) - swell, lull) - high) * 0.05F;
        inside += ((here ? 1 : 0) - inside) * 0.1F;
        start += ((room ? ROOM : 0) - start) * 0.08F;
        blown = blown.add(wind.scale(0.35 + 0.35 * gust * (1 - calm)));
        float woods = cave.forest(cam.x, cam.z);
        // thinner in the mouth, like the storm itself
        float deep = cave.exists() ? Mth.clamp((float) (in + 4) / 52, 0.15F, 1) : 1;
        if (here) snow(mc, level, cam, wind, gust, storm * deep * (1 - 0.45F * woods));
        if (here) shove(player, wind, gust);
        float loud = here ? (0.35F + 0.65F * Blizzard.height(cam.y)) * (1 - 0.75F * calm) : cave.exists() && in > -HEARD && in < 60 && Math.abs(cave.aside(cam.x, cam.z)) < 90 && cam.y < FrostlaceShelf.WATER_Y + 70 ? 0.25F * (float) Math.min(1, 1 + in / HEARD) * (1 - 0.75F * calm) : 0;
        if (loud > 0.02F && (howl == null || howl.isStopped())) mc.getSoundManager().play(howl = new Howl());
        if (howl != null) howl.aim(loud * (0.65F + 0.35F * gust) * (room || player.isUnderWater() ? 0.35F : 1), 0.85F + 0.25F * gust * storm);
    }

    private static void snow(Minecraft mc, ClientLevel level, Vec3 cam, Vec3 wind, float gust, float storm) {
        float share = switch (mc.options.particles().get()) { case ALL -> 1; case DECREASED -> 0.5F; case MINIMAL -> 0.15F; };
        double speed = 0.45 + 0.9 * storm + 0.6 * gust * storm;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        float many = FLAKES * storm * share * (0.6F + 0.4F * gust);
        // where one sees less far they are closer, or none of them would be seen
        double wide = Mth.clamp(Math.exp(Mth.lerp(Blizzard.height(cam.y), low, high)) * 1.1, 6, 11);
        for (int i = (int) many + (RANDOM.nextFloat() < many % 1 ? 1 : 0); i > 0; i--) {
            // starts upwind, so that it flies past
            double x = cam.x + spread(wide) - wind.x * wide * 0.7, y = cam.y + spread(wide * 0.55) + 1, z = cam.z + spread(wide) - wind.z * wide * 0.7;
            if (y < FrostlaceShelf.WATER_Y + 1 || !level.getBlockState(p.set(x, y, z)).isAir() || Blizzard.roofed(level, p) && Blizzard.covered(level, p)) continue;
            level.addParticle(ModFrost.BLIZZARD_FLAKE.get(), x, y, z, wind.x * speed, -0.05 - 0.08 * RANDOM.nextDouble(), wind.z * speed);
        }
        // clouds of blown snow
        float clouds = GUSTS * share * Math.min(1, storm * 2) * (0.5F + 0.5F * gust);
        for (int i = (int) clouds + (RANDOM.nextFloat() < clouds % 1 ? 1 : 0); i > 0; i--) {
            double x = cam.x + spread(14), y = cam.y + spread(6), z = cam.z + spread(14);
            if (!Blizzard.inside(level, p.set(x, y, z)) || !level.getBlockState(p).isAir() || Blizzard.covered(level, p)) continue;
            level.addParticle(ModFrost.BLIZZARD_GUST.get(), true, true, x, y, z, wind.x * speed * 0.7, 0.8, wind.z * speed * 0.7);
        }
    }

    /** Moving a player is up to their own client. Crouching, a wall upwind and flying all help. */
    private static void shove(LocalPlayer player, Vec3 wind, float gust) {
        if (player.isSpectator() || player.getAbilities().flying || player.isShiftKeyDown() && !Tumble.is(player) || player.isPassenger() || player.isInWater()) return;
        float storm = Blizzard.exposure(player);
        if (storm < 0.2F || Blizzard.inLee(player.level(), player.getEyePosition(), wind)) return;
        double push = SHOVE * storm * storm * (0.25 + 0.75 * gust) * (player.onGround() ? 1 : 0.45);
        // no faster than this, or nothing would hold anyone on bare ice
        if (player.getDeltaMovement().dot(wind) > 0.02 + 0.15 * storm) return;
        player.setDeltaMovement(player.getDeltaMovement().add(wind.x * push, 0, wind.z * push));
    }

    private static double spread(double reach) {
        return (RANDOM.nextDouble() * 2 - 1) * reach;
    }

    /** The wind; it swells and drops with the gusts and is muffled indoors. */
    private static final class Howl extends AbstractTickableSoundInstance {
        private float wanted, tone = 1;

        Howl() {
            super(ModFrost.BLIZZARD_LOOP.get(), SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.02F;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        void aim(float volume, float pitch) {
            this.wanted = volume;
            this.tone = pitch;
        }

        @Override
        public void tick() {
            if (Minecraft.getInstance().level == null) this.wanted = 0;
            this.volume += (this.wanted - this.volume) * 0.06F;
            this.pitch += (this.tone - this.pitch) * 0.05F;
            if (this.wanted <= 0.001F && this.volume < 0.01F) this.stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
