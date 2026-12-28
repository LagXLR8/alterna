package com.huwng.alterna.client.site;

import com.huwng.alterna.site.wire.CableBlock;
import com.huwng.alterna.site.wire.CableRun;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.joml.Vector3f;

/** Draws cables flat on whatever they lie on, a little crooked and never twice the same, step by step where that has steps. */
final class CableModel implements DynamicBlockStateModel {
    /** The picture has four looks of the cable side by side, from top to bottom, four pixels wide each. */
    record Unbaked(Identifier texture) implements CustomUnbakedBlockStateModel {
        static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture)).apply(i, Unbaked::new));

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new CableModel(baker.materials().get(new Material(this.texture), () -> "alterna cable " + this.texture));
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
        }
    }

    private record Look(List<CableRun> runs, List<Bend> bends, boolean live) {
    }

    /**
     * How crooked a cable is. The offsets at the edges come from the edge itself, so that both blocks agree.
     *
     * @param at    for each arm: pixels to the side, towards the positive
     */
    private record Bend(int seed, List<Integer> at) {
        static Bend of(BlockPos pos, CableRun run) {
            List<Integer> at = new ArrayList<>(run.arms().size());
            for (CableRun.Arm arm : run.arms()) {
                BlockPos edge = arm.way().getAxisDirection() == Direction.AxisDirection.POSITIVE ? pos : pos.relative(arm.way());
                at.add(arm.flush() ? hash(edge, run.face().ordinal() * 3 + arm.way().getAxis().ordinal()) % 3 - 1 : 0);
            }
            return new Bend(hash(pos, 40 + run.face().ordinal()) % 12, List.copyOf(at));
        }

        private static int hash(BlockPos pos, int salt) {
            return (int) (RandomSource.create(Mth.getSeed(pos) + salt * 341873128712L).nextLong() >>> 40);
        }
    }

    /** So much of its own light a cable has while there is a signal on it. */
    private static final int LIVE = 9;
    /** Off the surface, and half as wide as it is, in blocks. */
    private static final float OFF = 0.25F / 16.0F, HALF = 2.0F / 16.0F;

    private final Material.Baked texture;
    private final Map<Look, BlockStateModelPart> made = new ConcurrentHashMap<>();

    private CableModel(Material.Baked texture) {
        this.texture = texture;
    }

    private static Look look(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CableBlock cable)) return new Look(List.of(), List.of(), false);
        List<CableRun> runs = CableRun.of(cable, level, pos, state);
        List<Bend> bends = new ArrayList<>(runs.size());
        for (CableRun run : runs) bends.add(Bend.of(pos, run));
        return new Look(runs, bends, state.getValue(CableBlock.POWER) > 0);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> out) {
        out.add(this.made.computeIfAbsent(look(level, pos, state), this::make));
    }

    private BlockStateModelPart make(Look look) {
        QuadCollection.Builder quads = new QuadCollection.Builder();
        BakedQuad.MaterialInfo info = BakedQuad.MaterialInfo.of(this.texture, Transparency.TRANSPARENT, -1, true, look.live ? LIVE : 0, false);
        for (int i = 0; i < look.runs.size(); i++) {
            CableRun run = look.runs.get(i);
            Bend bend = look.bends.get(i);
            RandomSource random = RandomSource.create(bend.seed * 7919L + 31L);
            int column = random.nextInt(4);
            List<CableRun.Arm> arms = run.arms();
            if (straight(run)) {
                // one line from edge to edge, free to wander in between
                CableRun.Arm to = arms.get(0), from = arms.get(1);
                Pen pen = new Pen(quads, info, run.face(), to.way(), column);
                pen.wander(-8, 8, wander(random, 16, bend.at.get(1) * pen.sign, bend.at.get(0) * pen.sign, 0), run.middle(), from.reach() + (from.down() > 0.0F ? OFF : 0.0F), to.reach() + (to.down() > 0.0F ? OFF : 0.0F));
            } else {
                // the middle: up to where one of the arms goes down a step, right at the edge of it
                Direction along = arms.isEmpty() ? run.face().getAxis().isVertical() ? Direction.NORTH : Direction.UP : arms.getFirst().way();
                Direction across = Direction.get(Direction.AxisDirection.POSITIVE, third(run.face().getAxis(), along.getAxis()));
                Pen pen = new Pen(quads, info, run.face(), along, column);
                float left = side(run, across.getOpposite()), right = side(run, across);
                pen.flat(-side(run, along.getOpposite()), side(run, along), run.middle(), pen.sign > 0 ? left : right, pen.sign > 0 ? right : left);
                for (int k = 0; k < arms.size(); k++) {
                    CableRun.Arm arm = arms.get(k);
                    Pen drawn = new Pen(quads, info, run.face(), arm.way(), column);
                    int start = arm.depth() > run.middle() + 0.01F ? 0 : 2;
                    if (start == 0) drawn.drop(0.0F, run.middle(), arm.depth());
                    // the first pixel past the middle stays in line, or it would lie on the next arm
                    drawn.wander(start, 8, wander(random, 8 - start, 0, bend.at.get(k) * drawn.sign, 3 - start), arm.depth(), 0.0F, arm.reach() + (arm.down() > 0.0F ? OFF : 0.0F));
                }
            }
            for (CableRun.Arm arm : arms) if (arm.down() > 0.0F) new Pen(quads, info, run.face(), arm.way(), column).drop(0.5F, arm.depth(), arm.down());
        }
        return new SimpleModelWrapper(quads.build(), false, this.texture);
    }

    private static boolean straight(CableRun run) {
        List<CableRun.Arm> arms = run.arms();
        return arms.size() == 2 && arms.get(0).way() == arms.get(1).way().getOpposite() && Math.abs(arms.get(0).depth() - arms.get(1).depth()) < 0.01F;
    }

    /** How far to the side each pixel of the way is, from one given offset to another, never more than one further than the last. */
    private static int[] wander(RandomSource random, int length, int from, int to, int still) {
        int[] way = new int[length];
        int at = from, goal = from, hold = still > 0 ? still : 1 + random.nextInt(3);
        for (int i = 0; i < length; i++) {
            if (hold-- <= 0) {
                if (at == goal) goal = random.nextInt(3) - 1;
                if (goal != at) at += goal > at ? 1 : -1;
                hold = 2 + random.nextInt(3);
            }
            // home in time
            int left = length - 1 - i;
            at = Math.clamp(at, to - left, to + left);
            way[i] = at;
        }
        return way;
    }

    private static Direction.Axis third(Direction.Axis a, Direction.Axis b) {
        for (Direction.Axis axis : Direction.Axis.VALUES) if (axis != a && axis != b) return axis;
        return a;
    }

    /** How far the middle goes that way. */
    private static float side(CableRun run, Direction way) {
        for (CableRun.Arm arm : run.arms()) if (arm.way() == way && arm.depth() > run.middle() + 0.01F) return OFF;
        return HALF;
    }

    /** Draws along one direction on one side of the block, both faces of everything. */
    private static final class Pen {
        private final QuadCollection.Builder to;
        private final BakedQuad.MaterialInfo info;
        private final Direction face, way;
        private final Vector3f up, ahead, right;
        /** 1 if right is the positive way, else -1. */
        final int sign;
        private final float column;

        Pen(QuadCollection.Builder to, BakedQuad.MaterialInfo info, Direction face, Direction way, int column) {
            this.to = to;
            this.info = info;
            this.face = face;
            this.way = way;
            this.up = face.getOpposite().getUnitVec3f().get(new Vector3f());
            this.ahead = way.getUnitVec3f().get(new Vector3f());
            this.right = new Vector3f(this.ahead).cross(this.up);
            this.sign = this.right.x + this.right.y + this.right.z > 0.0F ? 1 : -1;
            this.column = column / 4.0F + 0.125F;
        }

        private Vector3f at(float side, float height, float far) {
            return new Vector3f(0.5F).fma(side, this.right).fma(height - 0.5F, this.up).fma(far, this.ahead);
        }

        void flat(float from, float to, float depth, float left, float right) {
            if (to - from < 1.0E-4F) return;
            float y = OFF - depth;
            this.quad(this.face.getOpposite(), this.at(-left, y, to), this.at(-left, y, from), this.at(right, y, from), this.at(right, y, to), -left, right, 0.5F - to, 0.5F - from);
        }

        /** Along the pixels between, each as far to the side as given; the first and last somewhat longer. */
        void wander(int from, int to, int[] aside, float depth, float before, float after) {
            float y = OFF - depth;
            for (int i = 0, k; i < aside.length; i = k) {
                for (k = i + 1; k < aside.length && aside[k] == aside[i]; ) k++;
                float a = (from + i) / 16.0F - (i == 0 ? before : 0.0F), b = (from + k) / 16.0F + (k == aside.length ? after : 0.0F), s = aside[i] / 16.0F;
                this.quad(this.face.getOpposite(), this.at(s - HALF, y, b), this.at(s - HALF, y, a), this.at(s + HALF, y, a), this.at(s + HALF, y, b), -HALF, HALF, 0.5F - b, 0.5F - a);
            }
        }

        /** Straight down at that distance from the middle. */
        void drop(float far, float from, float to) {
            float top = OFF - from, bottom = OFF - to;
            far += OFF;
            this.quad(this.way, this.at(-HALF, top, far), this.at(-HALF, bottom, far), this.at(HALF, bottom, far), this.at(HALF, top, far), -HALF, HALF, 0.0F, to - from);
        }

        private void quad(Direction out, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float u1, float v0, float v1) {
            // the light side of it is the same all the way
            u0 = this.column + u0 * this.sign;
            u1 = this.column + u1 * this.sign;
            v0 = Math.clamp(v0, 0.0F, 1.0F);
            v1 = Math.clamp(v1, 0.0F, 1.0F);
            var sprite = this.info.sprite();
            long topLeft = UVPair.pack(sprite.getU(u0), sprite.getV(v0)), bottomLeft = UVPair.pack(sprite.getU(u0), sprite.getV(v1)), bottomRight = UVPair.pack(sprite.getU(u1), sprite.getV(v1)), topRight = UVPair.pack(sprite.getU(u1), sprite.getV(v0));
            this.to.addUnculledFace(new BakedQuad(a, b, c, d, topLeft, bottomLeft, bottomRight, topRight, out, this.info));
            this.to.addUnculledFace(new BakedQuad(d, c, b, a, topRight, bottomRight, bottomLeft, topLeft, out.getOpposite(), this.info));
        }
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        record Key(CableModel model, Look look) {
        }
        return new Key(this, look(level, pos, state));
    }

    @Override
    public Material.Baked particleMaterial() {
        return this.texture;
    }

    @Override
    public int materialFlags() {
        return 0;
    }
}
