package com.huwng.alterna.site.door;

import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.physics.PhysicsSpace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Moves the wings, on both sides alike: the block says where to, this says how far they are. */
public class BigDoorBlockEntity extends BlockEntity {
    /** Events: it is shaken at the handle, or pulled at with a crowbar. */
    static final int RATTLE = 1, HEAVE = 2;
    private static final int STRAINING = 14;
    private float run, oldRun;
    private int strain;
    private boolean hard;

    public BigDoorBlockEntity(BlockPos pos, BlockState state) {
        super(Site.BIG_DOOR_ENTITY.get(), pos, state);
        this.run = this.oldRun = state.getValue(BigDoorBlock.OPEN) ? 1.0F : 0.0F;
    }

    public DoorKind kind() {
        return ((BigDoorBlock) this.getBlockState().getBlock()).kind;
    }

    /** How far open it is, 0..1. */
    public float opened(float partial) {
        return this.kind().eased(Mth.lerp(partial, this.oldRun, this.run));
    }

    @Override
    public boolean triggerEvent(int event, int data) {
        if (event != RATTLE && event != HEAVE) return super.triggerEvent(event, data);
        this.strain = STRAINING;
        this.hard = event == HEAVE;
        return true;
    }

    /** How far the wings give under someone who pulls at them, in degrees or half pixels. Only to be seen. */
    public float strain(float partial) {
        if (this.strain <= 0) return 0.0F;
        float t = 1.0F - Math.max(this.strain - partial, 0.0F) / STRAINING;
        return this.hard ? 2.6F * Mth.sin(Math.min(t * 1.6F, 1.0F) * Mth.PI) * (1.0F + 0.18F * Mth.sin(t * 70.0F)) : 0.55F * (1.0F - t) * Math.abs(Mth.sin(t * 22.0F));
    }

    public boolean moving() {
        return this.run != this.oldRun || this.run != (this.getBlockState().getValue(BigDoorBlock.OPEN) ? 1.0F : 0.0F);
    }

    static void tick(Level level, BlockPos pos, BlockState state, BigDoorBlockEntity door) {
        door.oldRun = door.run;
        if (door.strain > 0) door.strain--;
        float target = state.getValue(BigDoorBlock.OPEN) ? 1.0F : 0.0F;
        if (door.run == target) return;
        door.run = Mth.approach(door.run, target, 1.0F / door.kind().ticks);
        if (!door.kind().slides() || target == 0.0F) door.shove(level, pos, state, target > 0.0F);
        if (level instanceof ServerLevel server) PhysicsSpace.stir(server, new AABB(pos).inflate(2.0));
    }

    /** Whoever stands in the way is moved along. Players do that in their own game, all others here. */
    private void shove(Level level, BlockPos pos, BlockState state, boolean opening) {
        Direction facing = state.getValue(BigDoorBlock.FACING);
        BigDoorBlock block = (BigDoorBlock) state.getBlock();
        AABB all = new AABB(pos).inflate(1.6);
        Vec3 way = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(opening != state.getValue(BigDoorBlock.TURNED) ? 1.0 : -1.0);
        for (Entity entity : level.getEntities((Entity) null, all, e -> !e.isSpectator() && e.isPushable())) {
            if (entity instanceof Player player ? !level.isClientSide() || !player.isLocalPlayer() : level.isClientSide()) continue;
            AABB body = entity.getBoundingBox().deflate(0.02);
            for (BlockPos at : BlockPos.betweenClosed(all)) {
                BlockState there = level.getBlockState(at);
                if (!there.is(block)) continue;
                VoxelShape shape = there.getCollisionShape(level, at);
                boolean hit = false;
                for (AABB part : shape.toAabbs()) hit |= part.move(at).intersects(body);
                if (!hit) continue;
                Vec3 push = way.scale(0.09);
                if (this.kind().slides()) {
                    // squeezed out towards the nearer side
                    double side = entity.position().subtract(Vec3.atCenterOf(pos)).dot(Vec3.atLowerCornerOf(facing.getUnitVec3i()));
                    push = Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(side >= 0.0 ? 0.12 : -0.12);
                }
                entity.setDeltaMovement(entity.getDeltaMovement().add(push));
                break;
            }
        }
    }
}
