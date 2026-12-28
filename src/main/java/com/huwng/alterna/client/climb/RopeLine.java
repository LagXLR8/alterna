package com.huwng.alterna.client.climb;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One length of rope between two ends, as a string of beads: it hangs, lies on the ground and bends round edges
 * instead of going through them. Only what is seen; what the rope holds is worked out in Climber.
 */
final class RopeLine {
    private static final int MOST = 121, STEPS = 2, PULLS = 14;
    /** Between two beads, half of the rope, and how fast it falls. */
    private static final double APART = 0.4, HALF = 0.055, GRAVITY = 0.035;

    /** Three numbers for each bead: where it is, where it was a step ago, and where it was a tick ago. */
    private final double[] at = new double[MOST * 3], before = new double[MOST * 3], shown = new double[MOST * 3];
    private int beads, still;
    private boolean touching;
    private Vec3 from, to;
    long seen;

    RopeLine(Level level, Vec3 from, Vec3 to, double length) {
        this.reset(level, from, to, length);
    }

    private static int wanted(double length) {
        return Mth.clamp((int) Math.round(length / APART) + 1, 5, MOST);
    }

    private void reset(Level level, Vec3 from, Vec3 to, double length) {
        this.beads = wanted(length);
        this.from = from;
        this.to = to;
        this.still = 0;
        for (int i = 0; i < this.beads; i++) {
            Vec3 p = from.lerp(to, (double) i / (this.beads - 1));
            if (i > 0 && i < this.beads - 1) {
                // begins on top of what is in the way
                for (int up = 0; up < 48 && inside(level, p.x, p.y, p.z); up++) p = p.add(0.0, 0.5, 0.0);
            }
            this.put(i, p);
        }
        System.arraycopy(this.at, 0, this.before, 0, this.beads * 3);
        System.arraycopy(this.at, 0, this.shown, 0, this.beads * 3);
    }

    private void put(int bead, Vec3 p) {
        this.at[bead * 3] = p.x;
        this.at[bead * 3 + 1] = p.y;
        this.at[bead * 3 + 2] = p.z;
    }

    int beads() {
        return this.beads;
    }

    Vec3 bead(int i, float partial) {
        int k = i * 3;
        return new Vec3(Mth.lerp(partial, this.shown[k], this.at[k]), Mth.lerp(partial, this.shown[k + 1], this.at[k + 1]), Mth.lerp(partial, this.shown[k + 2], this.at[k + 2]));
    }

    void tick(Level level, Vec3 from, Vec3 to, double spare, Vec3 wind) {
        double length = from.distanceTo(to) + spare;
        if (from.distanceToSqr(this.from) > 36.0 || to.distanceToSqr(this.to) > 36.0) this.reset(level, from, to, length);
        boolean moved = from.distanceToSqr(this.from) > 1.0E-6 || to.distanceToSqr(this.to) > 1.0E-6;
        this.from = from;
        this.to = to;
        int last = this.beads * 3;
        System.arraycopy(this.at, 0, this.shown, 0, last);
        // at rest it only looks up now and then whether the ground is still there
        if (moved) this.still = 0;
        else if (this.still > 30 && this.still++ % 40 != 0) return;

        if (this.touching) {
            // round an edge it needs more than the straight way; it draws tight bit by bit
            double lies = 0.0;
            for (int k = 3; k < last; k += 3) lies += Math.sqrt(Mth.square(this.at[k] - this.at[k - 3]) + Mth.square(this.at[k + 1] - this.at[k - 2]) + Mth.square(this.at[k + 2] - this.at[k - 1]));
            length = Mth.clamp(lies * 0.97, length, length * 3.0);
        }
        this.fit(wanted(length));
        last = this.beads * 3;
        double rest = length / (this.beads - 1);
        for (int step = 0; step < STEPS; step++) {
            for (int k = 3; k < last - 3; k += 3) {
                for (int axis = 0; axis < 3; axis++) {
                    double now = this.at[k + axis], pull = axis == 1 ? -GRAVITY : axis == 0 ? wind.x : wind.z;
                    this.at[k + axis] = now + Mth.clamp((now - this.before[k + axis]) * 0.97, -0.35, 0.35) + pull / (STEPS * STEPS);
                    this.before[k + axis] = now;
                }
            }
            for (int i = 0; i < PULLS; i++) {
                this.put(0, from);
                this.put(this.beads - 1, to);
                boolean back = (i & 1) == 1;
                for (int n = 1; n < this.beads; n++) this.pull(back ? this.beads - n : n, rest);
                if (i % 7 == 6) this.collide(level);
            }
            this.put(0, from);
            this.put(this.beads - 1, to);
        }
        double most = 0.0;
        for (int k = 0; k < last; k++) most = Math.max(most, Math.abs(this.at[k] - this.shown[k]));
        this.still = most < 0.004 ? this.still + 1 : 0;
    }

    /** More or fewer beads, at the end that is paid out. */
    private void fit(int wanted) {
        for (int i = 0; i < 6 && this.beads != wanted; i++) {
            int end = (this.beads - 1) * 3;
            for (double[] list : new double[][] {this.at, this.before, this.shown}) {
                if (this.beads < wanted) {
                    for (int axis = 0; axis < 3; axis++) {
                        list[end + 3 + axis] = list[end + axis];
                        list[end + axis] = (list[end - 3 + axis] + list[end + axis]) * 0.5;
                    }
                } else System.arraycopy(list, end, list, end - 3, 3);
            }
            this.beads += this.beads < wanted ? 1 : -1;
        }
    }

    /** Draws this bead and the one before it together. A rope does not push. */
    private void pull(int bead, double rest) {
        int b = bead * 3, a = b - 3;
        double x = this.at[b] - this.at[a], y = this.at[b + 1] - this.at[a + 1], z = this.at[b + 2] - this.at[a + 2], far = Math.sqrt(x * x + y * y + z * z);
        if (far <= rest || far < 1.0E-6) return;
        boolean firstFixed = bead == 1, lastFixed = bead == this.beads - 1;
        double part = (far - rest) / far, first = firstFixed ? 0.0 : lastFixed ? part : part * 0.5, second = lastFixed ? 0.0 : firstFixed ? part : part * 0.5;
        this.at[a] += x * first;
        this.at[a + 1] += y * first;
        this.at[a + 2] += z * first;
        this.at[b] -= x * second;
        this.at[b + 1] -= y * second;
        this.at[b + 2] -= z * second;
    }

    private void collide(Level level) {
        this.touching = false;
        double[] p = new double[3];
        for (int i = 1; i < this.beads - 1; i++) {
            int k = i * 3;
            System.arraycopy(this.at, k, p, 0, 3);
            if (!out(level, p)) continue;
            this.touching = true;
            for (int axis = 0; axis < 3; axis++) {
                this.at[k + axis] = p[axis];
                // it drags along the ground
                this.before[k + axis] = Mth.lerp(0.75, this.before[k + axis], p[axis]);
            }
        }
        // and what is between two beads, or it would cut the corners
        for (int i = 1; i < this.beads - 2; i++) {
            int k = i * 3;
            for (int axis = 0; axis < 3; axis++) p[axis] = (this.at[k + axis] + this.at[k + 3 + axis]) * 0.5;
            double x = p[0], y = p[1], z = p[2];
            if (!out(level, p)) continue;
            this.touching = true;
            for (int side = 0; side < 6; side += 3) {
                this.at[k + side] += p[0] - x;
                this.at[k + side + 1] += p[1] - y;
                this.at[k + side + 2] += p[2] - z;
            }
        }
    }

    private static List<AABB> boxes(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return List.of();
        // on snow it lies on what one sees, not where one's feet sink to
        VoxelShape shape = state.is(BlockTags.SNOW) ? state.getShape(level, pos) : state.getCollisionShape(level, pos);
        return shape.isEmpty() ? List.of() : shape.toAabbs();
    }

    private static boolean inside(Level level, double x, double y, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        for (AABB box : boxes(level, pos)) if (box.contains(x - pos.getX(), y - pos.getY(), z - pos.getZ())) return true;
        return false;
    }

    /** Moves a point out of the blocks by the shortest way that does not lead into the next one. */
    private static boolean out(Level level, double[] p) {
        boolean any = false;
        for (int round = 0; round < 3; round++) {
            boolean hit = false;
            BlockPos low = BlockPos.containing(p[0] - HALF, p[1] - HALF, p[2] - HALF), high = BlockPos.containing(p[0] + HALF, p[1] + HALF, p[2] + HALF);
            for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
                for (AABB box : boxes(level, pos)) {
                    double[] ways = {box.maxY + pos.getY() + HALF - p[1], p[1] - box.minY - pos.getY() + HALF, box.maxX + pos.getX() + HALF - p[0], p[0] - box.minX - pos.getX() + HALF,
                            box.maxZ + pos.getZ() + HALF - p[2], p[2] - box.minZ - pos.getZ() + HALF};
                    int best = -1;
                    boolean in = true;
                    for (double way : ways) in &= way > 1.0E-7;
                    if (!in) continue;
                    for (int side = 0; side < 6; side++) {
                        if (best >= 0 && ways[side] >= ways[best]) continue;
                        double by = (side & 1) == 0 ? ways[side] : -ways[side];
                        if (!inside(level, p[0] + (side / 2 == 1 ? by : 0.0), p[1] + (side / 2 == 0 ? by : 0.0), p[2] + (side / 2 == 2 ? by : 0.0))) best = side;
                    }
                    // buried: up is where the rope belongs
                    if (best < 0) best = 0;
                    p[best / 2 == 0 ? 1 : best / 2 == 1 ? 0 : 2] += (best & 1) == 0 ? ways[best] : -ways[best];
                    hit = any = true;
                }
            }
            if (!hit) break;
        }
        return any;
    }
}
