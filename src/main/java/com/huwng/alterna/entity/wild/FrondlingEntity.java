package com.huwng.alterna.entity.wild;

import com.huwng.alterna.entity.crab.CrabEntity;
import com.huwng.alterna.entity.crab.CrabShapes;
import com.huwng.alterna.sound.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Frondling: all eyes and legs, and curious. Behind one's back it comes along; looked at, it stands as still as a plant.
 * For glow berries it lends whoever gave them its eyes for the dark, and follows him openly for that long.
 */
public class FrondlingEntity extends CrabEntity {
    private static final byte EVENT_THANKS = 73;
    private static final int FRIENDS = 3600;
    private @Nullable Player friend;
    private int friendly;

    public FrondlingEntity(EntityType<? extends FrondlingEntity> type, Level level) {
        super(type, level, CrabShapes.FRONDLING);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ATTACK_DAMAGE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        this.goalSelector.addGoal(3, new Tail(this));
        this.goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7, 70));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean grazes() {
        return false;
    }

    @Override
    protected boolean walksSideways() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLOW_BERRIES)) return super.mobInteract(player, hand);
        if (this.level() instanceof ServerLevel level) {
            stack.consume(1, player);
            this.heal(4.0F);
            this.friend = player;
            this.friendly = FRIENDS;
            this.setPersistenceRequired();
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, FRIENDS, 0, true, false, true), this);
            this.sound(SoundEvents.GENERIC_EAT.value(), 0.6F, 1.5F);
            this.sound(ModSounds.FRONDLING_HAPPY.get(), 1.0F, 1.0F);
            level.broadcastEntityEvent(this, EVENT_THANKS);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_THANKS) for (int i = 0; i < 12; i++) this.level().addParticle(i % 2 == 0 ? ParticleTypes.GLOW : ParticleTypes.HEART, this.getRandomX(1.0), this.getY() + 1.6 + this.random.nextDouble(), this.getRandomZ(1.0), 0.0, 0.02, 0.0);
        else super.handleEntityEvent(id);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.friendly > 0 && --this.friendly == 0 || this.friend != null && (this.friend.isRemoved() || !this.friend.isAlive())) this.friend = null;
    }

    private boolean isWatchedBy(Player p) {
        Vec3 to = this.getEyePosition().subtract(p.getEyePosition());
        double d = to.length();
        return p.getViewVector(1.0F).dot(to.scale(1.0 / Math.max(0.01, d))) > 0.80 && p.hasLineOfSight(this);
    }

    @Override
    protected int choose(LivingEntity target, double gap) {
        return NONE;
    }

    @Override
    protected int strikeAt(int act) {
        return 5;
    }

    @Override
    protected int length(int act) {
        return 10;
    }

    @Override
    protected void strike(ServerLevel level, int act) {}

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return ModSounds.FRONDLING_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.FRONDLING_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.FRONDLING_DEATH.get();
    }

    /** Comes along behind a player, as long as he does not look. */
    private static final class Tail extends Goal {
        private final FrondlingEntity me;
        private @Nullable Player whom;
        private int time, repath, bored;

        Tail(FrondlingEntity me) {
            this.me = me;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.me.friend != null) this.whom = this.me.friend;
            else {
                if (this.bored > 0) {
                    this.bored--;
                    return false;
                }
                this.whom = this.me.level().getNearestPlayer(this.me, 15.0);
            }
            return this.whom != null && !this.whom.isSpectator() && this.whom.distanceToSqr(this.me) < 24.0 * 24.0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.whom != null && this.whom.isAlive() && !this.whom.isSpectator() && this.whom.distanceToSqr(this.me) < 26.0 * 26.0 && (this.me.friend == this.whom || this.time < 900);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.time = this.repath = 0;
        }

        @Override
        public void stop() {
            this.me.getNavigation().stop();
            this.whom = null;
            this.bored = 200 + this.me.getRandom().nextInt(300);
        }

        @Override
        public void tick() {
            Player p = this.whom;
            if (p == null) return;
            this.time++;
            this.me.getLookControl().setLookAt(p, 20.0F, 30.0F);
            double d = this.me.distanceTo(p);
            if (this.me.friend != p && this.me.isWatchedBy(p)) {
                this.me.getNavigation().stop();
                return;
            }
            if (--this.repath > 0) return;
            this.repath = 8;
            if (d < 2.6) {
                Vec3 away = this.me.position().subtract(p.position()).multiply(1.0, 0.0, 1.0).normalize().scale(3.0).add(this.me.position());
                this.me.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            } else if (d > 4.5) this.me.getNavigation().moveTo(p, d > 10.0 ? 1.3 : 0.9);
            else this.me.getNavigation().stop();
        }
    }
}
