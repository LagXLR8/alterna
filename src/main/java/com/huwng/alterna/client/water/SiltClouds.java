package com.huwng.alterna.client.water;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.Config;
import com.huwng.alterna.entity.Footed;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import org.jspecify.annotations.Nullable;

/**
 * Silt stirred up from the bottom of the water. Everything that walks on loose ground leaves a puff
 * at each step, what swims close above it draws a thin trail, and what lands or pushes off throws up
 * a ring. The clouds have the colour of the block they come from. Only for the eye, and worked out
 * by each client from how things move, so it goes for any animal without that knowing about it.
 * Where the feet of an animal are known ({@link Footed}) it goes by each of them, not by the body.
 */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class SiltClouds {
    /** Loose ground. */
    public static final TagKey<Block> SILTY = TagKey.create(Registries.BLOCK, Alterna.id("silty"));
    /** Far down in the rift something has settled on bare rock too, but not much. */
    private static final float ON_ROCK = 0.18F, ON_ROCK_BELOW = -380.0F;
    /** Within the first distance everything is drawn, beyond the second nothing. */
    private static final double NEAR = 18.0, FAR = 38.0;
    /** The feet of the biggest animals are this far from where the animal itself is. */
    private static final double LONGEST_LEG = 7.0;
    /** What falls is said to stand on the ground some ticks before it is seen to get there: it may still be this far up. */
    private static final double DROP = 1.9;
    /** Most puffs at any time, and most new ones in a tick. */
    private static final int MOST = 700, ADDED_PER_TICK = 100;
    /** Of the sprites, the first are puffs and the rest single grains. */
    static final int PUFFS = 6, GRAINS = 2;

    private static final RandomSource RANDOM = RandomSource.create();
    private static final Map<Entity, Track> TRACKS = new WeakHashMap<>();
    private static final Map<BlockState, Integer> COLORS = new IdentityHashMap<>();
    private static @Nullable BlockStateModelSet colorsOf;
    private static @Nullable SpriteSet sprites;
    private static @Nullable ClientLevel seen;
    private static int counted, alive, added;
    private static double share;
    /** The slow current all of it drifts with. */
    static double currentX, currentZ;

    private SiltClouds() {
    }

    /** What was last seen of something that moves. */
    private static final class Track {
        double x, y, z, walked, stirred, fall;
        int afloat;
        boolean ground, left;
        @Nullable Steps steps;

        void at(Entity e) {
            this.x = e.getX();
            this.y = e.getY();
            this.z = e.getZ();
        }
    }

    /** What was last seen of each foot. */
    private static final class Steps {
        final Vec3[] at, stood;
        final boolean[] down;
        /** How fast it went at most on its way over, and how long its last step was. */
        final double[] swift, length;

        Steps(Footed.Feet feet) {
            int n = feet.legs();
            this.at = new Vec3[n];
            this.stood = new Vec3[n];
            this.down = new boolean[n];
            this.swift = new double[n];
            this.length = new double[n];
            for (int i = 0; i < n; i++) {
                this.at[i] = this.stood[i] = feet.foot(i);
                this.down[i] = feet.stands(i);
            }
        }
    }

    /** The bottom under something: how high it is, what of, and how much comes loose from it, 0..1. */
    private record Floor(double top, BlockState state, BlockPos pos, float silt) {
    }

    @SubscribeEvent
    public static void onRegisterProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(AlternaParticles.SILT.get(), set -> {
            sprites = set;
            return (options, level, x, y, z, xd, yd, zd, random) -> new SiltParticle(level, x, y, z, xd, yd, zd, y - 0.1, 1.0F, 0xFFC8B48C, false, set);
        });
    }

    /** Called by each bit every tick, to know how many there are: the game may clear them at any time. */
    static void count() {
        counted++;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level != seen) {
            seen = level;
            TRACKS.clear();
        }
        if (level == null || mc.player == null || sprites == null || !Config.SILT_CLOUDS.get()) {
            share = 0.0;
            return;
        }
        if (mc.isPaused() || !level.tickRateManager().runsNormally()) return;
        alive = counted + added; // the ones added last tick have not had a tick of their own yet
        counted = added = 0;
        share = switch (mc.options.particles().get()) {
            case ALL -> 1.0;
            case DECREASED -> 0.5;
            case MINIMAL -> 0.12;
        };
        double time = level.getGameTime();
        currentX = 0.0030 * Math.sin(time * 0.0021) + 0.0015 * Math.sin(time * 0.0083);
        currentZ = 0.0030 * Math.cos(time * 0.0017) + 0.0015 * Math.sin(time * 0.0071 + 2.0);

        Vec3 cam = mc.gameRenderer.getMainCamera().position();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity || e instanceof ItemEntity || e instanceof FallingBlockEntity)) continue;
            // something wide may stand in the water with one foot only
            boolean footed = e instanceof Footed;
            if (!footed && !e.isInWater() || e.isPassenger() || e.isSpectator() || e.distanceToSqr(cam) > Mth.square(footed ? FAR + LONGEST_LEG : FAR)) {
                TRACKS.remove(e);
                continue;
            }
            Track t = TRACKS.get(e);
            if (t == null) {
                TRACKS.put(e, t = new Track());
                t.at(e);
                t.ground = e.onGround();
                continue;
            }
            stir(level, e, t, cam);
            t.at(e);
        }
    }

    private static double nearness(Vec3 at, Vec3 cam) {
        return Mth.clamp((FAR - at.distanceTo(cam)) / (FAR - NEAR), 0.0, 1.0);
    }

    private static void stir(ClientLevel level, Entity e, Track t, Vec3 cam) {
        double dx = e.getX() - t.x, dy = e.getY() - t.y, dz = e.getZ() - t.z;
        double flat = Math.sqrt(dx * dx + dz * dz), speed = Math.sqrt(flat * flat + dy * dy);
        if (speed > 4.0) { // it was moved, it did not move
            t.ground = e.onGround();
            t.steps = null;
            return;
        }
        float width = Math.min(e.getBbWidth(), 5.0F), height = Math.min(e.getBbHeight(), 4.0F);
        boolean was = t.ground, ground = t.ground = e.onGround();
        int afloat = t.afloat;
        double fall = t.fall;
        t.afloat = ground ? 0 : t.afloat + 1;
        t.fall = ground ? 0.0 : Math.max(-dy, fall * 0.8);

        boolean lands = ground && !was && afloat > 3 && fall > 0.012, leaps = was && !ground && dy > 0.03;
        double force = lands ? Mth.clamp(fall / 0.16, 0.35, 2.0) : leaps ? Mth.clamp(dy / 0.20, 0.3, 1.2) : 0.0;
        if (e instanceof Footed footed) {
            Footed.Feet feet = footed.feet();
            if (feet == null) t.steps = null;
            else {
                tread(level, e, feet, t, cam, force);
                lands = leaps = ground = false;
                if (!e.isInWater() || t.ground) return;
            }
        }
        boolean walks = ground && flat > 0.012, swims = !ground && speed > 0.06;
        if (!lands && !leaps && !walks && !swims) return;
        double reach = 1.1 + 0.35 * height;
        Floor floor = floor(level, e.getX(), e.getY(), e.getZ(), swims ? reach : lands ? DROP : 0.8);
        if (floor == null) return;
        double much = floor.silt * nearness(e.position(), cam) * (e.isCrouching() ? 0.35 : 1.0);
        float size = Mth.clamp(0.62F + 0.44F * width, 0.6F, 2.1F);

        if (lands || leaps) {
            int n = roll((3.0 + 8.0 * width) * Math.sqrt(force) * much);
            double turn = RANDOM.nextDouble() * Mth.TWO_PI;
            for (int i = 0; i < Math.min(n, 30); i++) {
                double a = turn + (i + 0.6 * RANDOM.nextDouble()) * Mth.TWO_PI / n, out = (0.035 + 0.045 * RANDOM.nextDouble()) * Math.min(force, 1.4) * (0.8 + 0.3 * width);
                double r = width * (0.25 + 0.25 * RANDOM.nextDouble());
                puff(level, floor, e.getX() + Math.cos(a) * r, e.getZ() + Math.sin(a) * r, Math.cos(a) * out, 0.012 + 0.02 * force * RANDOM.nextDouble(), Math.sin(a) * out, size);
            }
            grains(level, floor, e.getX(), e.getZ(), width * 0.5, roll((2.0 + 3.0 * width) * force * much), 0.05 + 0.03 * force);
        }
        if (walks) {
            t.walked += flat;
            double stride = 0.55 + 0.32 * width;
            if (t.walked < stride) return;
            t.walked = Math.min(t.walked - stride, stride);
            t.left = !t.left;
            force = Mth.clamp(flat / 0.10, 0.45, 1.7);
            double side = (t.left ? 0.27 : -0.27) * width, ax = dx / flat, az = dz / flat;
            int n = roll((1.2 + 2.0 * width) * force * much);
            for (int i = 0; i < Math.min(n, 12); i++) {
                double px = e.getX() - az * side - ax * width * 0.2 + (RANDOM.nextDouble() - 0.5) * width * 0.45, pz = e.getZ() + ax * side - az * width * 0.2 + (RANDOM.nextDouble() - 0.5) * width * 0.45;
                puff(level, floor, px, pz, dx * 0.30 + (RANDOM.nextDouble() - 0.5) * 0.035, (0.010 + 0.022 * RANDOM.nextDouble()) * force, dz * 0.30 + (RANDOM.nextDouble() - 0.5) * 0.035, size * (float) (0.75 + 0.2 * force));
            }
            grains(level, floor, e.getX() - az * side, e.getZ() + ax * side, width * 0.2, roll((0.8 + 0.8 * width) * force * much), 0.045 * force);
        } else if (swims) {
            double low = Mth.clamp(1.0 - (e.getY() - floor.top) / reach, 0.0, 1.0);
            t.stirred += low * low * Math.min((speed - 0.05) / 0.16, 1.6) * (0.30 + 0.95 * width) * much;
            while (t.stirred >= 1.0) {
                t.stirred--;
                double back = RANDOM.nextDouble() * 1.2;
                puff(level, floor, e.getX() - dx * back * 2.0 + (RANDOM.nextDouble() - 0.5) * width * 0.9, e.getZ() - dz * back * 2.0 + (RANDOM.nextDouble() - 0.5) * width * 0.9,
                        dx * 0.35, 0.012 + 0.030 * low * RANDOM.nextDouble(), dz * 0.35, size * 0.85F);
            }
        }
    }

    /**
     * Each foot presses a puff out from under itself where it comes down and draws a wisp after it when it is lifted.
     *
     * @param jolt above 0 when the whole animal has just come down or pushed off, and then all of its feet at once
     */
    private static void tread(ClientLevel level, Entity e, Footed.Feet feet, Track t, Vec3 cam, double jolt) {
        Steps s = t.steps;
        if (s == null || s.at.length != feet.legs()) {
            t.steps = new Steps(feet);
            return;
        }
        double wide = feet.width();
        float size = (float) Mth.clamp(0.38 + 1.45 * wide, 0.4, 2.3);
        for (int i = 0; i < s.at.length; i++) {
            Vec3 at = feet.foot(i), was = s.at[i], stood = s.stood[i];
            boolean down = feet.stands(i), before = s.down[i];
            double moved = at.distanceTo(was);
            s.at[i] = at;
            s.down[i] = down;
            if (down) s.stood[i] = at;
            else s.swift[i] = Math.max(s.swift[i], moved);
            if (moved > 4.0) { // set anew, not moved
                s.stood[i] = at;
                s.swift[i] = 0.0;
                continue;
            }
            if (down == before && !(down && jolt > 0.0)) continue;
            // short steps come quickly one after the other, so what a foot stirs up goes by how far it has come
            double wx = at.x - stood.x, wz = at.z - stood.z, length = down ? Math.sqrt(wx * wx + wz * wz) : s.length[i];
            double force = jolt > 0.0 ? jolt : Mth.clamp(0.5 + 1.4 * s.swift[i], 0.5, 1.5), amount = jolt > 0.0 ? Math.min(1.2, 5.5 / s.at.length) : Math.min(length * 1.3, 1.5);
            if (down) {
                s.length[i] = length;
                s.swift[i] = 0.0;
            }
            Vec3 on = down ? at : stood;
            double near = nearness(on, cam);
            if (near <= 0.0 || amount <= 0.02) continue;
            Floor floor = floor(level, on.x, jolt > 0.0 ? Math.max(on.y, e.getY()) : on.y + 0.1, on.z, jolt > 0.0 ? DROP : 0.8);
            if (floor == null) continue;
            double much = amount * force * floor.silt * near;
            if (down || jolt > 0.0) {
                double ax = length > 0.05 && down ? wx / length * 0.014 * force : 0.0, az = length > 0.05 && down ? wz / length * 0.014 * force : 0.0;
                int n = roll((0.6 + 5.0 * wide) * much);
                double turn = RANDOM.nextDouble() * Mth.TWO_PI;
                for (int k = 0; k < Math.min(n, 16); k++) {
                    double a = turn + (k + 0.6 * RANDOM.nextDouble()) * Mth.TWO_PI / n, r = wide * (0.2 + 0.35 * RANDOM.nextDouble()), out = (0.010 + 0.030 * RANDOM.nextDouble()) * force * (0.6 + wide);
                    puff(level, floor, on.x + Math.cos(a) * r, on.z + Math.sin(a) * r, Math.cos(a) * out + ax, (0.006 + 0.022 * RANDOM.nextDouble()) * force, Math.sin(a) * out + az, size * (float) (0.85 + 0.2 * force));
                }
                grains(level, floor, on.x, on.z, wide * 0.5, roll((0.5 + 3.5 * wide) * much), 0.030 + 0.022 * force);
            } else {
                int n = roll((0.25 + 1.8 * wide) * much);
                for (int k = 0; k < Math.min(n, 6); k++) {
                    puff(level, floor, on.x + (RANDOM.nextDouble() - 0.5) * wide * 0.7, on.z + (RANDOM.nextDouble() - 0.5) * wide * 0.7,
                            Mth.clamp((at.x - was.x) * 0.3, -0.06, 0.06), 0.020 + (0.016 + 0.02 * wide) * RANDOM.nextDouble(), Mth.clamp((at.z - was.z) * 0.3, -0.06, 0.06), size * 0.8F);
                }
            }
        }
    }

    /** Something broke out of the ground or dug into it: count is how many bits of the block flew. */
    public static void burst(ClientLevel level, BlockState state, double x, double y, double z, int count, double spread) {
        if (share <= 0.0 || count < 4 || !state.is(SILTY)) return;
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().position();
        double near = nearness(new Vec3(x, y, z), cam);
        if (near <= 0.0) return;
        Floor floor = floor(level, x, y + 0.3, z, 2.0);
        if (floor == null || floor.silt <= 0.0F) return;
        double force = Mth.clamp(count / 30.0, 0.4, 2.0);
        int n = roll(Math.min(4.0 + count * 0.55, 34.0) * near);
        for (int i = 0; i < n; i++) {
            double a = RANDOM.nextDouble() * Mth.TWO_PI, r = (0.2 + spread) * Math.sqrt(RANDOM.nextDouble()), out = (0.02 + 0.06 * RANDOM.nextDouble()) * force;
            puff(level, floor, x + Math.cos(a) * r, z + Math.sin(a) * r, Math.cos(a) * out, (0.02 + 0.10 * RANDOM.nextDouble()) * force, Math.sin(a) * out, (float) (0.9 + 0.35 * force));
        }
        grains(level, floor, x, z, spread, roll(count * 0.5 * near), 0.09 * force);
    }

    private static void puff(ClientLevel level, Floor floor, double x, double z, double xd, double yd, double zd, float size) {
        add(level, new SiltParticle(level, x, floor.top + 0.05 + 0.10 * RANDOM.nextDouble(), z, xd, yd, zd, floor.top, size, color(level, floor.state, floor.pos), false, sprites));
    }

    private static void grains(ClientLevel level, Floor floor, double x, double z, double spread, int n, double up) {
        for (int i = 0; i < Math.min(n, 24); i++) {
            double a = RANDOM.nextDouble() * Mth.TWO_PI, r = spread * Math.sqrt(RANDOM.nextDouble()), out = up * (0.2 + 0.7 * RANDOM.nextDouble());
            add(level, new SiltParticle(level, x + Math.cos(a) * r, floor.top + 0.04, z + Math.sin(a) * r, Math.cos(a) * out, up * (0.6 + 0.8 * RANDOM.nextDouble()), Math.sin(a) * out, floor.top, 1.0F, color(level, floor.state, floor.pos), true, sprites));
        }
    }

    private static void add(ClientLevel level, SiltParticle p) {
        if (added >= ADDED_PER_TICK || alive + added >= MOST * share || RANDOM.nextDouble() >= share) return;
        added++;
        Minecraft.getInstance().particleEngine.add(p);
    }

    /** A whole number that comes out as this on average. */
    private static int roll(double n) {
        int whole = (int) n;
        return RANDOM.nextDouble() < n - whole ? whole + 1 : whole;
    }

    /** The first ground below a point that stands in water, if anything comes loose from it. */
    private static @Nullable Floor floor(ClientLevel level, double x, double y, double z, double reach) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, y + 0.05, z).mutable();
        for (int bottom = Mth.floor(y - reach); pos.getY() >= bottom; pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) continue;
            double top = pos.getY() + shape.max(Direction.Axis.Y);
            if (top > y + 0.35 || top < y - reach) return null;
            float silt = state.is(SILTY) ? 1.0F : top < ON_ROCK_BELOW && level.dimension() == ClientLevel.OVERWORLD && state.isFaceSturdy(level, pos, Direction.UP) ? ON_ROCK : 0.0F;
            if (silt <= 0.0F || !level.getFluidState(pos.above()).is(FluidTags.WATER)) return null;
            return new Floor(top, state, pos.immutable(), silt);
        }
        return null;
    }

    /** The colour of the block's texture on average, changed a little so that it shows. */
    private static int color(ClientLevel level, BlockState state, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        BlockStateModelSet models = mc.getModelManager().getBlockStateModelSet();
        if (models != colorsOf) {
            colorsOf = models;
            COLORS.clear();
        }
        int color = COLORS.computeIfAbsent(state, s -> average(models.getParticleMaterial(s).sprite().contents()));
        BlockTintSource tint = mc.getBlockColors().getTintSource(state, 0);
        if (tint != null) color = ARGB.multiply(color, tint.colorAsTerrainParticle(state, level, pos) | 0xFF000000);
        return color;
    }

    private static int average(SpriteContents sprite) {
        var image = sprite.getOriginalImage();
        double r = 0.0, g = 0.0, b = 0.0, n = 0.0;
        for (int x = 0; x < sprite.width(); x++) {
            for (int y = 0; y < sprite.height(); y++) {
                int c = image.getPixel(x, y);
                if (ARGB.alpha(c) < 128) continue;
                r += ARGB.red(c);
                g += ARGB.green(c);
                b += ARGB.blue(c);
                n++;
            }
        }
        if (n == 0.0) return 0xFF9A8F78;
        r /= n;
        g /= n;
        b /= n;
        // nearer to a middling brightness than the block: paler than dark mud and darker than bright sand,
        // or it could not be told from the ground; and a bit stronger in colour, or it looks like smoke
        double grey = (r + g + b) / 3.0, to = Mth.lerp(0.20, grey, 120.0) / Math.max(grey, 6.0);
        r = Mth.clamp(Mth.lerp(1.4, grey, r) * to, 0.0, 255.0);
        g = Mth.clamp(Mth.lerp(1.4, grey, g) * to, 0.0, 255.0);
        b = Mth.clamp(Mth.lerp(1.4, grey, b) * to, 0.0, 255.0);
        return ARGB.color((int) r, (int) g, (int) b);
    }
}
