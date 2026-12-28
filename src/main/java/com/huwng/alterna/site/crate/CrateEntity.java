package com.huwng.alterna.site.crate;

import com.huwng.alterna.site.Site;
import com.huwng.alterna.site.SiteSounds;
import com.huwng.alterna.site.physics.PhysicalEntity;
import com.huwng.alterna.site.physics.RigidBox;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

/** A box with things in it, that can be carried, thrown, pushed about and piled up. */
public class CrateEntity extends PhysicalEntity implements MenuProvider {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.BOOLEAN);
    /** What most of it is, how many of those, and how many other kinds of things lie about in there. */
    private static final EntityDataAccessor<ItemStack> MOST = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> MOST_COUNT = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.INT);
    /** How it is held, seen from whoever holds it. */
    private static final EntityDataAccessor<Quaternionfc> HELD = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Integer> OTHERS = SynchedEntityData.defineId(CrateEntity.class, EntityDataSerializers.INT);
    /** One row, and that only in the biggest; see {@link CrateKind#slots}. */
    public static final int SLOTS = 9;
    /** Boxes from before that had three. */
    private static final int OLD_SLOTS = 27;
    private static final double LOST = 3.6;

    private @Nullable Quaternionf shown;
    private long shownAt;
    private int viewers;
    private final Quaterniond held = new Quaterniond();
    private final java.util.List<ItemStack> spilled = new java.util.ArrayList<>();
    private float lid, oldLid;
    private final SimpleContainer contents = new SimpleContainer(SLOTS) {
        @Override
        public boolean stillValid(Player player) {
            return !CrateEntity.this.isRemoved() && player.isWithinEntityInteractionRange(CrateEntity.this, 4.0);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot < CrateEntity.this.kind().slots && stack.getItem().canFitInsideContainerItems();
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CrateEntity.this.takeStock();
        }

        @Override
        public void startOpen(ContainerUser user) {
            if (user.getLivingEntity().isSpectator()) return;
            if (++CrateEntity.this.viewers == 1) CrateEntity.this.setLid(true);
        }

        @Override
        public void stopOpen(ContainerUser user) {
            if (user.getLivingEntity().isSpectator()) return;
            if (--CrateEntity.this.viewers == 0) CrateEntity.this.setLid(false);
        }
    };

    public CrateEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static CrateEntity of(ServerLevel level, CrateKind kind, ItemStack stack) {
        CrateEntity crate = new CrateEntity(Site.CRATE.get(), level);
        crate.entityData.set(KIND, kind.ordinal());
        crate.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        NonNullList<ItemStack> items = NonNullList.withSize(OLD_SLOTS, ItemStack.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        crate.fill(items);
        return crate;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(KIND, 0);
        data.define(CARRIER, 0);
        data.define(OPEN, false);
        data.define(MOST, ItemStack.EMPTY);
        data.define(MOST_COUNT, 0);
        data.define(OTHERS, 0);
        data.define(HELD, new Quaternionf());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (KIND.equals(accessor)) this.setPos(this.position());
    }

    public CrateKind kind() {
        // asked for its size before there is any data
        return this.entityData == null ? CrateKind.CARDBOARD : CrateKind.values()[Mth.clamp(this.entityData.get(KIND), 0, CrateKind.values().length - 1)];
    }

    @Override
    public Vec3 size() {
        return this.kind().size;
    }

    @Override
    protected RigidBox createBox() {
        Vec3 size = this.size();
        RigidBox box = new RigidBox(size.x * 0.5, size.y * 0.5, size.z * 0.5, this.kind().mass);
        box.friction = 0.62;
        box.bounce = this.kind() == CrateKind.CARDBOARD ? 0.05 : 0.18;
        box.buoyancy = 1.5;
        return box;
    }

    /** What does not fit into one row is packed closer; if that is not enough, the rest falls out. */
    private void fill(NonNullList<ItemStack> items) {
        int slots = this.kind().slots;
        NonNullList<ItemStack> in = this.contents.getItems();
        for (int i = 0; i < SLOTS; i++) in.set(i, i < slots ? items.get(i) : ItemStack.EMPTY);
        for (int i = slots; i < items.size(); i++) {
            ItemStack rest = items.get(i);
            for (int k = 0; k < slots && !rest.isEmpty(); k++) {
                if (in.get(k).isEmpty()) {
                    in.set(k, rest);
                    rest = ItemStack.EMPTY;
                } else if (ItemStack.isSameItemSameComponents(in.get(k), rest)) {
                    int more = Math.min(rest.getCount(), in.get(k).getMaxStackSize() - in.get(k).getCount());
                    in.get(k).grow(more);
                    rest.shrink(more);
                }
            }
            if (!rest.isEmpty()) this.spilled.add(rest);
        }
        this.takeStock();
    }

    /** Counts what is in it: for the label, and because a full box is heavier. */
    private void takeStock() {
        if (this.level().isClientSide()) return;
        java.util.Map<net.minecraft.world.item.Item, Integer> counts = new java.util.LinkedHashMap<>();
        double filled = 0.0;
        for (ItemStack stack : this.contents.getItems()) {
            if (stack.isEmpty()) continue;
            counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            filled += (double) stack.getCount() / stack.getMaxStackSize() / this.kind().slots;
        }
        ItemStack most = ItemStack.EMPTY;
        int count = 0;
        for (var entry : counts.entrySet()) {
            if (entry.getValue() <= count) continue;
            count = entry.getValue();
            most = new ItemStack(entry.getKey());
        }
        this.entityData.set(MOST, most);
        this.entityData.set(MOST_COUNT, count);
        this.entityData.set(OTHERS, Math.max(counts.size() - 1, 0));
        this.box().setMass(this.kind().mass * (1.0 + 0.8 * filled));
        this.box().refresh();
        this.box().buoyancy = 1.5 - 0.35 * filled;
    }

    public ItemStack most() {
        return this.entityData.get(MOST);
    }

    public int mostCount() {
        return this.entityData.get(MOST_COUNT);
    }

    public int others() {
        return this.entityData.get(OTHERS);
    }

    // ---- lid

    private void setLid(boolean open) {
        if (this.level().isClientSide() || this.isRemoved()) return;
        this.entityData.set(OPEN, open);
        this.makeNoise(open ? SiteSounds.CRATE_OPEN.get() : SiteSounds.CRATE_CLOSE.get(), 0.5F, 0.95F + 0.1F * this.random.nextFloat());
    }

    public float lid(float partial) {
        return Mth.lerp(partial, this.oldLid, this.lid);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.oldLid = this.lid;
            this.lid = Mth.approach(this.lid, this.entityData.get(OPEN) ? 1.0F : 0.0F, 0.14F);
        } else if (!this.spilled.isEmpty() && this.level() instanceof ServerLevel level) {
            for (ItemStack stack : this.spilled) this.spawnAtLocation(level, stack);
            this.spilled.clear();
        }
    }

    // ---- carrying

    @Override
    public @Nullable Entity carrier() {
        int id = this.entityData.get(CARRIER);
        return id == 0 ? null : this.level().getEntity(id);
    }

    public boolean isCarriedBy(Entity entity) {
        return this.entityData.get(CARRIER) == entity.getId();
    }

    public static @Nullable CrateEntity carriedBy(Player player) {
        for (CrateEntity crate : player.level().getEntitiesOfClass(CrateEntity.class, player.getBoundingBox().inflate(5.0))) if (crate.isCarriedBy(player)) return crate;
        return null;
    }

    private void pickUp(Player player) {
        if (carriedBy(player) != null || this.carrier() != null) return;
        this.rouse();
        this.entityData.set(CARRIER, player.getId());
        // it stays turned towards them the way it is now, straightened up
        this.held.rotationY(player.getYRot() * Mth.DEG_TO_RAD).mul(this.box().turn);
        this.straighten();
        this.box().carried = true;
        this.makeNoise(SiteSounds.CRATE_LIFT.get(), 0.5F, 0.95F + 0.1F * this.random.nextFloat());
    }

    public void letGo(@Nullable Vec3 push) {
        this.catchUp();
        this.entityData.set(CARRIER, 0);
        RigidBox box = this.box();
        box.carried = false;
        this.rouse();
        if (push == null) {
            box.velocity.mul(0.3);
            box.spin.mul(0.3);
        } else {
            box.velocity.add(push.x, push.y, push.z);
            box.spin.add((this.random.nextDouble() - 0.5) * 0.25, (this.random.nextDouble() - 0.5) * 0.25, (this.random.nextDouble() - 0.5) * 0.25);
        }
    }

    public void throwFrom(Player player) {
        double strength = Mth.clamp(0.62 * Math.sqrt(this.box().inverseMass), 0.32, 0.85);
        this.letGo(player.getLookAngle().scale(strength).add(player.getKnownMovement().multiply(0.8, 0.2, 0.8)));
        this.makeNoise(SiteSounds.CRATE_THROW.get(), 0.6F, 0.9F + 0.15F * this.random.nextFloat());
    }

    public void turnBy(int steps) {
        this.held.rotateLocalY(steps * Math.PI / 8.0);
        this.tellHeld();
    }

    /** Turned over in the hands, in degrees: about the upright, and towards oneself. */
    public void turnOver(float across, float over) {
        this.held.rotateLocalY(Mth.clamp(across, -90.0F, 90.0F) * Mth.DEG_TO_RAD).rotateLocalX(-Mth.clamp(over, -90.0F, 90.0F) * Mth.DEG_TO_RAD).normalize();
        this.tellHeld();
    }

    /** Lid up again, and turned by whole eighths. */
    public void straighten() {
        Vector3d ahead = this.held.transform(new Vector3d(0.0, 0.0, 1.0));
        if (ahead.x * ahead.x + ahead.z * ahead.z < 0.04) ahead = this.held.transform(new Vector3d(0.0, ahead.y > 0.0 ? -1.0 : 1.0, 0.0));
        double quarter = Math.PI / 8.0;
        this.held.rotationY(Math.round(Math.atan2(ahead.x, ahead.z) / quarter) * quarter);
        this.tellHeld();
    }

    private void tellHeld() {
        this.entityData.set(HELD, new Quaternionf(this.held));
    }

    /** The way it is turned in the hands of someone who looks that way. */
    public Quaternionf heldTurn(float yaw) {
        return new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).mul(this.entityData.get(HELD));
    }

    /** The same as it is drawn: turned over smoothly, not in jumps. */
    public Quaternionf shownHeld(float yaw) {
        Quaternionf now = this.heldTurn(0.0F);
        long time = net.minecraft.util.Util.getMillis();
        if (this.shown == null || time - this.shownAt > 400L) this.shown = now;
        else this.shown.slerp(now, 1.0F - (float) Math.exp(-(time - this.shownAt) / 60.0F));
        this.shownAt = time;
        return new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).mul(this.shown);
    }

    /**
     * Where the middle of it is while someone has it in their hands: always right in front of them, however
     * fast they go, and drawn in where there is a wall. Everybody sees it there; the box itself comes after.
     */
    public Vec3 heldAt(Player player, float partial) {
        Vec3 eye = player.getEyePosition(partial), look = player.getViewVector(partial);
        Vec3 at = eye.add(look.scale(this.heldAway())).add(0.0, -HELD_BELOW, 0.0);
        double feet = eye.y - player.getEyeHeight();
        at = new Vec3(at.x, Math.max(at.y, feet + this.size().y * 0.5 + 0.02), at.z);
        Vec3 way = at.subtract(eye);
        double far = way.length(), half = Math.max(this.size().x, this.size().z) * 0.5;
        var hit = this.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(way.scale((far + half) / far)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return at;
        double free = Math.max(hit.getLocation().distanceTo(eye) - half, 0.35 + half * 0.5);
        return free >= far ? at : eye.add(way.scale(free / far));
    }

    /** Let go of, it is where it was seen. */
    private void catchUp() {
        if (!(this.carrier() instanceof Player player) || !(this.level() instanceof ServerLevel level)) return;
        Vec3 at = this.heldAt(player, 1.0F);
        if (at.distanceToSqr(this.position()) > 1.5 * 1.5) return;
        net.minecraft.world.phys.AABB room = this.getBoundingBox().move(at.subtract(this.position())).deflate(0.02);
        if (level.noBlockCollision(null, room) && level.getEntitiesOfClass(PhysicalEntity.class, room, other -> other != this).isEmpty()) this.setPos(at);
    }

    /** How far in front of the eyes the middle of it is held, and how far below them. */
    public double heldAway() {
        return 0.72 + Math.max(this.size().x, this.size().z) * 0.5;
    }

    public static final double HELD_BELOW = 0.42;

    @Override
    protected void steer(ServerLevel level) {
        if (this.entityData.get(CARRIER) == 0) return;
        RigidBox box = this.box();
        if (!(this.carrier() instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isSleeping()) {
            this.letGo(null);
            return;
        }
        Vec3 hands = this.heldAt(player, 1.0F);
        Vec3 way = hands.subtract(box.pos.x, box.pos.y, box.pos.z);
        if (way.lengthSqr() > LOST * LOST) {
            this.letGo(null);
            return;
        }
        Vec3 going = player.getKnownMovement();
        way = way.scale(0.7).add(going.x * 0.9, going.y * 0.7, going.z * 0.9);
        double fast = way.length();
        if (fast > 1.4) way = way.scale(1.4 / fast);
        box.velocity.set(way.x, way.y, way.z);
        Quaterniond wanted = new Quaterniond().rotationY(-player.getYRot() * Mth.DEG_TO_RAD).mul(this.held), rest = wanted.mul(new Quaterniond(box.turn).conjugate());
        if (rest.w < 0.0) rest.mul(-1.0);
        double half = Math.acos(Math.min(rest.w, 1.0)), sine = Math.sin(half);
        if (sine < 1.0E-5) box.spin.zero();
        else box.spin.set(rest.x, rest.y, rest.z).mul(Math.min(half * 2.0 * 0.4, 0.6) / sine);
        box.carried = true;
        box.asleep = false;
    }

    /**
     * Solid to walk against and to stand on, except for whoever has it in their hands. Where players go their
     * own game knows best: were they stopped here as well, a hair's breadth of difference would throw them back.
     */
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        if (other instanceof Player && !this.level().isClientSide()) return false;
        return other != null && !(other instanceof PhysicalEntity) && this.entityData.get(CARRIER) == 0 && !this.isRemoved();
    }

    // ---- hands on

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (this.entityData.get(CARRIER) != 0) return InteractionResult.PASS;
        if (held.is(Items.NAME_TAG) && held.has(DataComponents.CUSTOM_NAME)) {
            if (!this.level().isClientSide()) {
                this.setCustomName(held.get(DataComponents.CUSTOM_NAME));
                held.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() instanceof CrateItem item && !player.isSecondaryUseActive()) {
            Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(player.entityInteractionRange() + 1.0));
            Vector3d normal = new Vector3d();
            Vec3 at = this.clip(from, to, normal);
            return at == null ? InteractionResult.PASS : item.put(this.level(), player, held, at, new Vec3(normal.x, normal.y, normal.z));
        }
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player.isSecondaryUseActive()) {
            if (!this.level().isClientSide()) this.pickUp(player);
            return InteractionResult.SUCCESS;
        }
        if (!this.level().isClientSide()) player.openMenu(this, data -> data.writeVarInt(this.kind().slots));
        return InteractionResult.SUCCESS;
    }

    /** Hit: it slides off. Hit while sneaking: it goes into the bag, with all that is in it. */
    @Override
    public boolean skipAttackInteraction(Entity source) {
        if (!(source instanceof Player player) || !(this.level() instanceof ServerLevel level)) return true;
        if (this.entityData.get(CARRIER) != 0) return true;
        if (player.isShiftKeyDown()) {
            ItemStack stack = this.asItem();
            this.makeNoise(SiteSounds.CRATE_LIFT.get(), 0.6F, 1.1F);
            this.discard();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            return true;
        }
        Vec3 from = player.getEyePosition(), at = this.clip(from, from.add(player.getLookAngle().scale(player.entityInteractionRange() + 1.0)), null);
        this.impulse(at == null ? this.position() : at, player.getLookAngle().add(0.0, 0.12, 0.0).scale(0.16));
        this.makeNoise(this.kind().hit.get(), 0.6F, 1.0F + 0.1F * this.random.nextFloat());
        return true;
    }

    public ItemStack asItem() {
        ItemStack stack = new ItemStack(Site.CRATES.get(this.kind()).get());
        if (this.getCustomName() != null) stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        if (!this.contents.isEmpty()) stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.contents.getItems()));
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Site.CRATES.get(this.kind()).get());
    }

    @Override
    public Component getName() {
        Component name = this.getCustomName();
        return name != null ? name : Site.CRATES.get(this.kind()).get().getName(this.getPickResult());
    }

    @Override
    public Component getDisplayName() {
        return this.getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return player.isSpectator() ? null : new CrateMenu(id, inventory, this.contents, this.kind().slots);
    }

    // ---- knocks

    private void makeNoise(SoundEvent sound, float volume, float pitch) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), sound, this.getSoundSource(), volume, pitch);
    }

    @Override
    protected void onKnock(ServerLevel level, double speed) {
        if (this.entityData.get(CARRIER) != 0 && speed < 0.2) return;
        this.makeNoise(this.kind().hit.get(), (float) Mth.clamp(speed * 1.6, 0.08, 0.9), (float) Mth.clamp(1.12 - speed * 0.25, 0.8, 1.1) + 0.12F * (this.random.nextFloat() - 0.5F));
    }

    @Override
    protected void onKnockInto(ServerLevel level, Entity entity, double speed) {
        if (this.entityData.get(CARRIER) != 0) return;
        float hurts = (float) Mth.clamp((speed - 0.3) * 6.0 / this.box().inverseMass, 0.0, 6.0);
        if (hurts >= 1.0F) entity.hurtServer(level, this.damageSources().fallingBlock(this), hurts);
    }

    // ---- saving

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("kind", this.kind().id);
        ContainerHelper.saveAllItems(output, this.contents.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        String id = input.getStringOr("kind", CrateKind.CARDBOARD.id);
        for (CrateKind kind : CrateKind.values()) if (kind.id.equals(id)) this.entityData.set(KIND, kind.ordinal());
        super.readAdditionalSaveData(input);
        NonNullList<ItemStack> items = NonNullList.withSize(OLD_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        this.fill(items);
    }
}
