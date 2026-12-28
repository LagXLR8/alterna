package com.huwng.alterna.block.frost;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.worldgen.FrostlaceShelf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** A great ball of snow coming down the ice mountain. It grows on snow, runs over whoever is in its way and bursts when it hits something hard. */
@EventBusSubscriber(modid = Alterna.MODID)
public class SnowBoulder extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(SnowBoulder.class, EntityDataSerializers.FLOAT);
    /** Across, in blocks. */
    private static final float SMALLEST = 0.8F, LARGEST = 3.2F;
    private static final int LONGEST = 600;
    /** How likely one comes loose above a player, each second: at the foot of the mountain and near its top. */
    private static final float RARE = 0.03F, OFTEN = 0.08F;

    private final InterpolationHandler path = new InterpolationHandler(this, 3);
    private int still;

    public SnowBoulder(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1.8F);
    }

    public float size() {
        return this.entityData.get(SIZE);
    }

    public void size(float size) {
        this.entityData.set(SIZE, Mth.clamp(size, SMALLEST, LARGEST));
        this.refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SIZE.equals(accessor)) this.refreshDimensions();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.scalable(this.size() * 0.92F, this.size() * 0.92F);
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return this.path;
    }

    @Override
    public float maxUpStep() {
        return 1.05F;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.055;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            this.path.interpolate();
            return;
        }
        this.applyGravity();
        if (this.onGround()) this.setDeltaMovement(this.getDeltaMovement().add(this.downhill(level)).multiply(0.985, 1, 0.985));
        Vec3 before = this.getDeltaMovement();
        double pace = before.horizontalDistance();
        if (pace > 0.95) this.setDeltaMovement(before = new Vec3(before.x * 0.95 / pace, before.y, before.z * 0.95 / pace));
        this.move(MoverType.SELF, before);
        Vec3 after = this.getDeltaMovement();
        boolean hitX = Math.abs(before.x) > 0.05 && after.x == 0, hitZ = Math.abs(before.z) > 0.05 && after.z == 0;
        if (this.onGround() && before.y < -0.35) {
            // down from a ledge: a big one breaks up
            this.thump(level, (float) -before.y);
            if (before.y < -1.0 && this.random.nextFloat() < 0.35F * -before.y) {
                this.burst(level, true);
                return;
            }
            after = new Vec3(after.x, -before.y * 0.32, after.z);
        }
        if (hitX || hitZ) {
            if (pace > 0.42) {
                this.burst(level, this.size() > 1.6F);
                return;
            }
            after = new Vec3(hitX ? -before.x * 0.4 : after.x, after.y, hitZ ? -before.z * 0.4 : after.z);
        }
        this.setDeltaMovement(after);
        double moved = Math.hypot(this.getX() - this.xo, this.getZ() - this.zo);
        this.still = this.onGround() && moved < 0.05 ? this.still + 1 : 0;
        if (this.isInWater() || this.still > 25 || this.tickCount > LONGEST) {
            this.burst(level, false);
            return;
        }
        if (this.onGround() && moved > 0.1) {
            if (this.getBlockStateOn().is(BlockTags.SNOW)) this.size(this.size() + 0.005F * (float) moved * 4);
            if (this.tickCount % 2 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), this.getX(), this.getY() + 0.1, this.getZ(), 3, this.size() * 0.3, 0.05, this.size() * 0.3, 0.05);
            if (this.tickCount % 9 == 0) this.playSound(ModFrost.BOULDER_ROLL.get(), 0.6F + 0.45F * this.size(), 1.35F - 0.2F * this.size() + 0.1F * this.random.nextFloat());
        }
        this.runOver(level, before);
    }

    /** Towards lower ground: its height one step away in four directions. */
    private Vec3 downhill(ServerLevel level) {
        int far = Math.max(2, Mth.ceil(this.size() * 0.5F) + 1);
        double x = this.ground(level, far, 0) - this.ground(level, -far, 0), z = this.ground(level, 0, far) - this.ground(level, 0, -far);
        double steep = Math.hypot(x, z);
        return steep < 0.5 ? Vec3.ZERO : new Vec3(-x, 0, -z).scale(Math.min(0.05, 0.016 * steep) / steep);
    }

    private double ground(ServerLevel level, int dx, int dz) {
        BlockPos.MutableBlockPos p = this.blockPosition().offset(dx, 2, dz).mutable();
        for (int i = 2; i > -6; i--, p.move(0, -1, 0)) if (level.getBlockState(p).blocksMotion()) return i;
        return -6;
    }

    private void runOver(ServerLevel level, Vec3 speed) {
        double pace = speed.length();
        if (pace < 0.18) return;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.12))) {
            if (victim.isSpectator() || !victim.isAlive()) continue;
            Vec3 way = victim.position().subtract(this.position()).multiply(1, 0, 1).normalize().scale(0.4).add(speed.multiply(1, 0, 1).normalize()).normalize();
            if (victim.hurtServer(level, this.damageSources().fallingBlock(this), (float) (2 + 5 * pace * this.size() * 0.6))) {
                level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.SNOW_BREAK, this.getSoundSource(), 1.4F, 0.6F);
                if (!(victim instanceof ServerPlayer)) victim.push(way.x * pace, 0.35, way.z * pace);
            }
            if (victim instanceof ServerPlayer player && !Tumble.is(player)) Tumble.toss(player, way, (float) Math.min(0.7, pace * 0.6));
        }
    }

    private void thump(ServerLevel level, float hard) {
        this.playSound(ModFrost.BOULDER_BREAK.get(), 0.7F + 0.5F * hard, 0.65F + 0.1F * this.random.nextFloat());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), this.getX(), this.getY() + 0.1, this.getZ(), 24, this.size() * 0.45, 0.1, this.size() * 0.45, 0.15);
    }

    /** Falls to pieces, some of which may go on rolling. */
    private void burst(ServerLevel level, boolean pieces) {
        float size = this.size();
        this.playSound(ModFrost.BOULDER_BREAK.get(), 1.0F + 0.4F * size, 0.9F + 0.15F * this.random.nextFloat());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState()), this.getX(), this.getY() + size * 0.5, this.getZ(), (int) (45 * size), size * 0.35, size * 0.35, size * 0.35, 0.2);
        level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + size * 0.5, this.getZ(), (int) (5 * size), size * 0.3, size * 0.3, size * 0.3, 0.04);
        if (pieces && size > 1.5F) for (int i = 2 + this.random.nextInt(2); i > 0; i--) {
            Vec3 way = new Vec3(this.random.nextGaussian() * 0.16, 0.2 + 0.15 * this.random.nextDouble(), this.random.nextGaussian() * 0.16);
            release(level, this.position().add(way.x * 3, size * 0.3, way.z * 3), way.add(this.getDeltaMovement().multiply(0.4, 0, 0.4)), size * (0.38F + 0.14F * this.random.nextFloat()));
        }
        this.discard();
    }

    static void release(ServerLevel level, Vec3 at, Vec3 speed, float size) {
        SnowBoulder ball = new SnowBoulder(ModFrost.SNOW_BOULDER.get(), level);
        ball.size(size);
        ball.setPos(at);
        ball.setDeltaMovement(speed);
        level.addFreshEntity(ball);
    }

    /** Lets one go somewhere above a player who is on the mountain. */
    @SubscribeEvent
    public static void onPlayer(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || player.isSpectator() || player.getY() < FrostlaceShelf.WATER_Y + 26) return;
        ServerLevel level = player.level();
        RandomSource random = player.getRandom();
        if (random.nextFloat() > Mth.lerp(Blizzard.height(player.getY()), RARE, OFTEN) || !Blizzard.inside(level, player.blockPosition())) return;
        if (level.getEntitiesOfClass(SnowBoulder.class, player.getBoundingBox().inflate(48)).size() > 3) return;
        BlockPos best = null;
        for (int i = 0; i < 16; i++) {
            double a = random.nextDouble() * Math.PI * 2, far = 12 + random.nextDouble() * 26;
            BlockPos.MutableBlockPos p = BlockPos.containing(player.getX() + Math.cos(a) * far, player.getY() + 62, player.getZ() + Math.sin(a) * far).mutable();
            if (!level.isLoaded(p)) continue;
            int free = 0;
            for (; p.getY() > player.getY() + 4; p.move(0, -1, 0)) {
                if (!level.getBlockState(p).blocksMotion()) free++;
                else if (free >= 5 && level.getBlockState(p).is(BlockTags.SNOW)) break;
                else free = 0;
            }
            if (p.getY() > player.getY() + 4 && Blizzard.inside(level, p) && (best == null || p.getY() < best.getY())) best = p.immutable();
        }
        if (best == null) return;
        Vec3 at = Vec3.atBottomCenterOf(best.above()), to = player.position().subtract(at).multiply(1, 0, 1).normalize();
        release(level, at.add(0, 0.2, 0), to.scale(0.5), 1.2F + 1.4F * random.nextFloat());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isRemoved()) return false;
        // a few blows take it apart
        if (damage * 0.25F > this.size() * this.random.nextFloat()) this.burst(level, false);
        else this.size(this.size() - damage * 0.05F);
        return true;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.size(input.getFloatOr("size", 1.8F));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("size", this.size());
    }
}
