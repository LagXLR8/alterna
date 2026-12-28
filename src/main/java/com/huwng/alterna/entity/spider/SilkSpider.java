package com.huwng.alterna.entity.spider;

import com.huwng.alterna.block.ModBlocks;
import com.huwng.alterna.entity.Ease;
import com.huwng.alterna.entity.Footed;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/** What the Silkback and its young have in common: feet that stay on the ground, and silk that never holds them. */
public abstract class SilkSpider extends Spider implements Footed {
    public static final int IDLE = 0, SPIT = 1, CROUCH = 2, LEAP = 3, LAY = 4;
    private static final EntityDataAccessor<Integer> DATA_ACT = SynchedEntityData.defineId(SilkSpider.class, EntityDataSerializers.INT);
    protected static final byte EVENT_BITE = 70;

    /** Client only. */
    public final SpiderLegs legs = new SpiderLegs();
    public final Ease climbAnim = new Ease(), spitAnim = new Ease(), crouchAnim = new Ease(), leapAnim = new Ease(), layAnim = new Ease(), biteAnim = new Ease();
    private int biteTicks;

    protected SilkSpider(EntityType<? extends SilkSpider> type, Level level) {
        super(type, level);
        this.moveControl = new MoveControl(this) {
            /** It walks through a turn instead of snapping round. */
            @Override
            public void tick() {
                float before = this.mob.getYRot(), most = SilkSpider.this.turnSpeed();
                super.tick();
                float turn = Mth.wrapDegrees(this.mob.getYRot() - before);
                if (Math.abs(turn) > most) this.mob.setYRot(before + Math.copySign(most, turn));
            }
        };
    }

    /** 1 = a grown Silkback. */
    public abstract float size();

    protected abstract float turnSpeed();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACT, IDLE);
    }

    public int act() {
        return this.entityData.get(DATA_ACT);
    }

    protected void setAct(int act) {
        this.entityData.set(DATA_ACT, act);
    }

    /** No skeleton riders and no odd effects. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        return group;
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 speed) {
        if (!state.is(ModBlocks.SILK_VEIL.get())) super.makeStuckInBlock(state, speed);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide()) return;
        if (this.biteTicks > 0) this.biteTicks--;
        int act = this.act();
        this.climbAnim.to(this.isClimbing() && !this.onGround() ? 1.0F : 0.0F, 0.18F);
        this.spitAnim.to(act == SPIT ? 1.0F : 0.0F, 0.28F);
        this.crouchAnim.to(act == CROUCH ? 1.0F : 0.0F, 0.3F);
        this.leapAnim.to(act == LEAP ? 1.0F : 0.0F, 0.45F);
        this.layAnim.to(act == LAY ? 1.0F : 0.0F, 0.12F);
        this.biteAnim.to(this.biteTicks > 3 ? 1.0F : 0.0F, 0.55F);
        this.legs.tick(this, this.size());
    }

    @Override
    public @Nullable Feet feet() {
        return this.legs.ready() ? this.legs : null;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_BITE) this.biteTicks = 8;
        else super.handleEntityEvent(id);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(net.minecraft.sounds.SoundEvents.SPIDER_STEP, 0.12F + 0.25F * this.size(), 1.5F - 0.85F * this.size());
    }
}
