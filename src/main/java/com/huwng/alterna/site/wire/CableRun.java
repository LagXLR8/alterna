package com.huwng.alterna.site.wire;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Where a cable lies on one side of a block. It follows steps in what it lies on, so all heights are depths:
 * how far below the side of the block it is, in blocks. Half a block on a slab, for one.
 */
public record CableRun(Direction face, float middle, List<Arm> arms) {
    static final float NOTHING = 9.0F;
    static final float DEEPEST = 0.501F;

    /**
     * @param depth how deep it lies on that half
     * @param reach how much further than the edge of the block it goes
     * @param down  how deep it hangs down at the edge, to meet something lower; 0 if it does not
     * @param flush whether it goes on in the next block just as it is
     */
    public record Arm(Direction way, float depth, float reach, float down, boolean flush) {
    }

    /** How deep the surface is in each quarter of that side. Null if it is flush everywhere. */
    private static float @Nullable [] quarters(BlockGetter level, BlockPos pos, Direction face) {
        BlockPos on = pos.relative(face);
        BlockState state = level.getBlockState(on);
        if (state.isFaceSturdy(level, on, face.getOpposite())) return null;
        float[] depths = {NOTHING, NOTHING, NOTHING, NOTHING};
        VoxelShape shape = state.getBlockSupportShape(level, on);
        if (shape.isEmpty()) return depths;
        Direction.Axis out = face.getAxis(), a = first(out), b = second(out);
        for (AABB box : shape.toAabbs()) {
            float depth = (float) (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.min(out) : 1.0 - box.max(out));
            for (int i = 0; i < 4; i++) {
                double u = (i & 1) == 0 ? 0.25 : 0.75, v = (i >> 1) == 0 ? 0.25 : 0.75;
                if (box.min(a) < u && box.max(a) > u && box.min(b) < v && box.max(b) > v) depths[i] = Math.min(depths[i], Math.max(depth, 0.0F));
            }
        }
        if (face.getAxis().isHorizontal()) {
            // on a wall only where it is flat, but for a missing corner: the sides of stairs
            int flat = 0;
            for (int i = 0; i < 4; i++) {
                if (depths[i] < 0.01F) flat++;
                else depths[i] = NOTHING;
            }
            return flat >= 3 ? depths : new float[] {NOTHING, NOTHING, NOTHING, NOTHING};
        }
        for (float depth : depths) if (depth > DEEPEST) return new float[] {NOTHING, NOTHING, NOTHING, NOTHING};
        return depths;
    }

    private static Direction.Axis first(Direction.Axis out) {
        return out == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
    }

    private static Direction.Axis second(Direction.Axis out) {
        return out == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;
    }

    private static float depth(float @Nullable [] quarters, Direction.Axis out, @Nullable Direction way) {
        if (quarters == null) return 0.0F;
        float least = NOTHING;
        for (int i = 0; i < 4; i++) {
            if (way != null) {
                boolean far = way.getAxis() == first(out) ? (i & 1) == 1 : (i >> 1) == 1;
                if (far != (way.getAxisDirection() == Direction.AxisDirection.POSITIVE)) continue;
            }
            least = Math.min(least, quarters[i]);
        }
        return least;
    }

    public static float depth(BlockGetter level, BlockPos pos, Direction face, @Nullable Direction way) {
        return depth(quarters(level, pos, face), face.getAxis(), way);
    }

    static boolean holds(BlockGetter level, BlockPos pos, Direction face) {
        return depth(level, pos, face, null) <= DEEPEST;
    }

    /** All the cables in one block. */
    public static List<CableRun> of(CableBlock cable, BlockGetter level, BlockPos pos, BlockState state) {
        List<CableRun> runs = new ArrayList<>(1);
        for (Direction face : Direction.values()) if (state.getValue(CableBlock.FACES[face.ordinal()])) runs.add(of(cable, level, pos, state, face));
        return runs;
    }

    static CableRun of(CableBlock cable, BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        float[] quarters = quarters(level, pos, face);
        List<Arm> arms = new ArrayList<>(4);
        float middle = NOTHING;
        for (Direction way : Direction.values()) {
            if (way.getAxis() == face.getAxis()) continue;
            float depth = depth(quarters, face.getAxis(), way), reach = 0.0F, down = 0.0F;
            boolean flush = false;
            BlockPos partner = cable.partner(level, pos, state, face, way);
            if (partner == null && !CableBlock.plugsInto(level, pos, way)) continue;
            if (partner == pos) reach = Math.min(depth(level, pos, way, face), 1.0F);
            else if (partner != null) {
                BlockPos next = pos.relative(way);
                boolean level_ = partner.equals(next), below = partner.equals(next.relative(face)) && level.getBlockState(partner).getValue(CableBlock.FACES[face.ordinal()]);
                float other = level_ || below ? depth(level, partner, face, way.getOpposite()) + (below ? 1.0F : 0.0F) : 0.0F;
                if (other > depth + 0.01F) down = other;
                flush = level_ && Math.abs(other - depth) < 0.01F;
            }
            arms.add(new Arm(way, depth, reach, down, flush));
        }
        // an end sticks out straight ahead, like that of redstone
        if (arms.size() == 1) {
            Direction ahead = arms.getFirst().way().getOpposite();
            float depth = depth(quarters, face.getAxis(), ahead);
            if (depth <= DEEPEST) arms.add(new Arm(ahead, depth, 0.0F, 0.0F, false));
        }
        for (Arm arm : arms) middle = Math.min(middle, arm.depth());
        if (arms.isEmpty()) middle = depth(quarters, face.getAxis(), null);
        return new CableRun(face, middle > DEEPEST ? 0.0F : middle, List.copyOf(arms));
    }

    boolean goes(Direction way) {
        for (Arm arm : this.arms) if (arm.way() == way) return true;
        return false;
    }

    VoxelShape shape() {
        VoxelShape shape = this.piece(null, this.middle, 0.125);
        for (Arm arm : this.arms) shape = Shapes.or(shape, this.piece(arm.way(), arm.depth(), 0.5));
        return shape;
    }

    private VoxelShape piece(@Nullable Direction way, double depth, double far) {
        double[] from = {0.3125, 0.3125, 0.3125}, to = {0.6875, 0.6875, 0.6875};
        int out = this.face.getAxis().ordinal();
        boolean positive = this.face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        from[out] = positive ? 0.96875 + depth : -depth;
        to[out] = from[out] + 0.03125;
        if (way != null) {
            int along = way.getAxis().ordinal();
            if (way.getAxisDirection() == Direction.AxisDirection.POSITIVE) to[along] = 0.5 + far;
            else from[along] = 0.5 - far;
        }
        return Shapes.create(from[0], from[1], from[2], to[0], to[1], to[2]);
    }
}
