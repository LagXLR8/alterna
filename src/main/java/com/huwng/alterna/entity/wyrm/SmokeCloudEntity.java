package com.huwng.alterna.entity.wyrm;

import com.huwng.alterna.AlternaParticles;
import com.huwng.alterna.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A bank of thick smoke, breathed out by a Vinewyrm or let out by a Smoke Bomb. It drifts a little way,
 * swells up and thins out. Nothing outside can pick a target inside it. The Vinewyrm's own smoke also
 * blinds and stings.
 */
public class SmokeCloudEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SmokeCloudEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFE = SynchedEntityData.defineId(SmokeCloudEntity.class, EntityDataSerializers.INT);
    private static final int SWELL = 16, THIN_OUT = 40;

    private @Nullable LivingEntity owner;
    private boolean harmful;

    public SmokeCloudEntity(EntityType<? extends SmokeCloudEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** @param drift motion on the first tick; it slows down quickly */
    public static @Nullable SmokeCloudEntity release(ServerLevel level, Vec3 at, Vec3 drift, float size, int life, @Nullable LivingEntity owner, boolean harmful) {
        SmokeCloudEntity cloud = new SmokeCloudEntity(ModEntities.SMOKE_CLOUD.get(), level);
        cloud.setPos(at);
        cloud.setDeltaMovement(drift);
        cloud.entityData.set(SIZE, size);
        cloud.entityData.set(LIFE, life);
        cloud.owner = owner;
        cloud.harmful = harmful;
        return level.addFreshEntity(cloud) ? cloud : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 3.0F);
        builder.define(LIFE, 160);
    }

    /** How far the smoke reaches right now. */
    public float radius() {
        float size = this.entityData.get(SIZE);
        return size * (0.3F + 0.7F * Mth.clamp(this.tickCount / (float) SWELL, 0.0F, 1.0F));
    }

    public boolean covers(Vec3 point) {
        double r = this.radius();
        return this.position().distanceToSqr(point) < r * r;
    }

    /** Whether smoke keeps {@code seeker} from making out {@code target}. */
    public static boolean hides(LivingEntity seeker, LivingEntity target) {
        if (seeker instanceof VinewyrmEntity || seeker.distanceToSqr(target) < 9.0) return false;
        Vec3 at = target.getBoundingBox().getCenter(), from = seeker.getEyePosition();
        for (SmokeCloudEntity cloud : target.level().getEntitiesOfClass(SmokeCloudEntity.class, target.getBoundingBox().minmax(seeker.getBoundingBox()).inflate(4.0))) {
            if (cloud.covers(at) || cloud.covers(from)) return true;
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        int life = this.entityData.get(LIFE);
        if (this.tickCount > life) {
            this.discard();
            return;
        }
        if (this.level() instanceof ServerLevel level) {
            Vec3 v = this.getDeltaMovement();
            if (v.lengthSqr() > 1.0E-4) {
                Vec3 ahead = this.position().add(v.normalize().scale(v.length() + 0.4));
                if (level.clip(new ClipContext(this.position(), ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                    this.setPos(this.position().add(v));
                    this.setDeltaMovement(v.scale(0.82));
                } else this.setDeltaMovement(Vec3.ZERO);
            }
            if (this.tickCount % 5 == 0 && this.tickCount < life - THIN_OUT / 2) this.affect(level);
        } else {
            this.billow(life);
        }
    }

    private void affect(ServerLevel level) {
        double r = this.radius();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(r))) {
            if (e instanceof VinewyrmEntity || e instanceof ArmorStand || !e.isAlive() || e.isSpectator()) continue;
            if (!this.covers(e.getEyePosition()) && !this.covers(e.getBoundingBox().getCenter())) continue;
            if (e instanceof Mob mob && mob.getTarget() != null && hides(mob, mob.getTarget())) mob.setTarget(null);
            if (this.harmful) {
                if (e instanceof Player p && p.isCreative()) continue;
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, true), this);
                if (this.tickCount % 20 == 0) e.hurtServer(level, this.damage(), 1.0F);
            } else if (e != this.owner && e instanceof Player) {
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false, true), this);
            }
        }
        if (this.harmful) return;
        // hunters standing outside lose whoever is in the smoke
        for (Mob mob : level.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(24.0))) {
            if (mob.getTarget() != null && hides(mob, mob.getTarget())) mob.setTarget(null);
        }
    }

    private DamageSource damage() {
        return this.damageSources().indirectMagic(this, this.owner);
    }

    private void billow(int life) {
        int left = life - this.tickCount;
        float r = this.radius();
        int puffs = left < THIN_OUT ? (this.random.nextInt(THIN_OUT) < left ? 1 : 0) : this.tickCount < SWELL ? 9 : Mth.ceil(r * 1.5F);
        for (int i = 0; i < puffs; i++) {
            Vec3 d = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.8, this.random.nextGaussian()).normalize().scale(r * 0.85 * Math.cbrt(this.random.nextDouble()));
            if (this.level().getBlockState(BlockPos.containing(this.position().add(d))).isSolidRender()) d = new Vec3(d.x, Math.abs(d.y), d.z);
            Vec3 v = this.tickCount < SWELL ? d.scale(0.03).add(this.getDeltaMovement().scale(0.4)) : d.scale(0.004);
            this.level().addParticle(AlternaParticles.WYRM_SMOKE.get(), true, false, this.getX() + d.x, this.getY() + d.y, this.getZ() + d.z, v.x, v.y, v.z);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
    }
}
