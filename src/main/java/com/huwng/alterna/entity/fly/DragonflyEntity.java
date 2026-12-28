package com.huwng.alterna.entity.fly;

import com.huwng.alterna.entity.Ease;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The way a dragonfly gets about: it hangs in the air, darts to the next spot, and hangs there again. No path finding. */
public abstract class DragonflyEntity extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> DATA_PERCHED = SynchedEntityData.defineId(DragonflyEntity.class, EntityDataSerializers.BOOLEAN);

    /** Client only. */
    public final Ease perchAnim = new Ease(), pitchAnim = new Ease(), rollAnim = new Ease(), eggAnim = new Ease();

    /** Where it is heading; null while it hangs in the air. */
    protected @Nullable Vec3 spot;
    private boolean landing;
    protected int wait;
    private int dashTime;

    protected DragonflyEntity(EntityType<? extends DragonflyEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.wait = this.random.nextInt(30);
        this.eggAnim.snap(1.0F);
    }

    /** Blocks per tick it adds while darting. */
    protected abstract double thrust();

    /** How far one dart goes at most. */
    protected abstract double reach();

    public abstract float wingSpeed();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PERCHED, false);
    }

    public boolean isPerched() {
        return this.entityData.get(DATA_PERCHED);
    }

    protected void setPerched(boolean perched) {
        this.entityData.set(DATA_PERCHED, perched);
    }

    @Override
    public boolean isFlying() {
        return !this.isPerched();
    }

    // ---------------------------------------------------------------- where to
    /** Something to chase or to get away from, or null for the usual to and fro. */
    protected @Nullable Vec3 urgent() {
        return null;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Vec3 urgent = this.urgent();
        if (urgent != null) {
            this.setPerched(false);
            this.spot = urgent;
            this.landing = false;
        } else if (this.isPerched()) {
            boolean held = !this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.2, this.getZ())).getCollisionShape(level, BlockPos.containing(this.getX(), this.getY() - 0.2, this.getZ())).isEmpty();
            boolean scared = level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), 3.0, p -> !p.isSpectator() && !p.isSteppingCarefully()) != null;
            if (--this.wait > 0 && held && !scared) {
                this.setDeltaMovement(Vec3.ZERO);
                return;
            }
            this.setPerched(false);
            this.setDeltaMovement(0.0, 0.25, 0.0);
            this.wait = 4;
        }
        if (this.spot == null) {
            if (--this.wait <= 0) this.choose(level);
        } else if (++this.dashTime > 60 || this.horizontalCollision && this.dashTime > 8) {
            this.arrive();
        } else {
            Vec3 to = this.spot.subtract(this.position());
            double d = to.length();
            if (d < (this.landing ? 0.15 : 0.7)) {
                if (this.landing) {
                    this.setPerched(true);
                    this.setPos(this.spot);
                    this.setDeltaMovement(Vec3.ZERO);
                    this.spot = null;
                    this.wait = 80 + this.random.nextInt(200);
                    return;
                }
                this.arrive();
            } else {
                double push = Math.min(this.thrust(), d * 0.12);
                this.setDeltaMovement(this.getDeltaMovement().add(to.scale(push / d)));
            }
        }
        Vec3 v = this.getDeltaMovement();
        if (v.horizontalDistanceSqr() > 0.002) {
            float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, 22.0F));
            this.yBodyRot = this.getYRot();
        }
    }

    protected void arrive() {
        this.spot = null;
        this.landing = false;
        this.dashTime = 0;
        this.wait = 8 + this.random.nextInt(45);
    }

    private void choose(ServerLevel level) {
        this.dashTime = 0;
        this.wait = 6;
        double r = this.reach();
        for (int i = 0; i < 8; i++) {
            Vec3 dir = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.45, this.random.nextGaussian());
            if (this.hasHome() && this.random.nextInt(3) == 0) dir = Vec3.atCenterOf(this.getHomePosition()).add(0.0, 3.0, 0.0).subtract(this.position()).normalize().add(dir.scale(0.4));
            if (dir.lengthSqr() < 0.05) continue;
            Vec3 to = this.position().add(dir.normalize().scale(r * (0.4 + this.random.nextDouble() * 0.6)));
            BlockPos at = BlockPos.containing(to);
            int deep = this.above(level, at);
            // keep to a layer a few blocks above water or ground
            if (deep > 6) to = to.add(0.0, 5.0 - deep, 0.0);
            else if (deep < 1) to = to.add(0.0, 1.6, 0.0);
            if (!this.open(level, to)) continue;
            if (this.random.nextInt(6) == 0) {
                Vec3 seat = this.seat(level, BlockPos.containing(to));
                if (seat != null && this.clear(level, seat.add(0.0, 0.3, 0.0))) {
                    this.spot = seat;
                    this.landing = true;
                    return;
                }
            }
            if (!this.clear(level, to)) continue;
            this.spot = to;
            return;
        }
    }

    /** Free blocks below, up to 12. */
    protected int above(ServerLevel level, BlockPos at) {
        for (int i = 0; i < 12; i++) if (!this.open(level, Vec3.atCenterOf(at.below(i)))) return i;
        return 12;
    }

    protected boolean open(Level level, Vec3 at) {
        BlockPos p = BlockPos.containing(at);
        BlockState s = level.getBlockState(p);
        return s.getFluidState().isEmpty() && s.getCollisionShape(level, p).isEmpty();
    }

    private boolean clear(Level level, Vec3 to) {
        return level.clip(new ClipContext(this.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getType() == HitResult.Type.MISS;
    }

    private @Nullable Vec3 seat(ServerLevel level, BlockPos from) {
        BlockPos.MutableBlockPos p = from.mutable();
        for (int i = 0; i < 9; i++, p.move(Direction.DOWN)) {
            BlockState s = level.getBlockState(p);
            if (s.getFluidState().is(FluidTags.WATER)) return null;
            if (s.isFaceSturdy(level, p, Direction.UP)) return new Vec3(p.getX() + 0.2 + this.random.nextDouble() * 0.6, p.getY() + 1.0, p.getZ() + 0.2 + this.random.nextDouble() * 0.6);
        }
        return null;
    }

    // ---------------------------------------------------------------- moving
    @Override
    public void travel(Vec3 input) {
        if (!this.isLocalInstanceAuthoritative()) return;
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(this.spot == null ? 0.72 : 0.88));
        if (this.isInWater()) this.setDeltaMovement(this.getDeltaMovement().add(0.0, 0.08, 0.0));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        Vec3 v = this.position().subtract(this.xOld, this.yOld, this.zOld);
        float turn = Mth.wrapDegrees(this.yBodyRot - this.yBodyRotO);
        this.perchAnim.to(this.isPerched() ? 1.0F : 0.0F, 0.25F);
        this.pitchAnim.to(Mth.clamp((float) v.horizontalDistance() * 1.1F - (float) v.y * 0.8F, -0.6F, 0.7F), 0.3F);
        this.rollAnim.to(Mth.clamp(-turn * 0.05F, -0.8F, 0.8F), 0.25F);
    }

    /** Clear of floors and walls everywhere: used by both kinds when they spawn by themselves. */
    protected static boolean nearWater(net.minecraft.world.level.LevelReader level, BlockPos pos) {
        for (int i = 1; i < 9; i++) if (level.getFluidState(pos.below(i)).is(FluidTags.WATER)) return true;
        return false;
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public boolean isPushable() {
        return !this.isPerched();
    }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public int getHeadRotSpeed() {
        return 30;
    }
}
