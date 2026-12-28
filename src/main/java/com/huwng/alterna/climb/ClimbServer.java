package com.huwng.alterna.climb;

import com.huwng.alterna.Alterna;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The server's side of climbing: who hangs where, what the ice has taken, and the rope. */
@EventBusSubscriber(modid = Alterna.MODID)
public final class ClimbServer {
    /** Someone moves a little further than the server knows of. */
    private static final double SLACK = 1.8;
    /** Ticks after which ice has settled again. */
    private static final int SETTLES = 600;

    private static final class Wound {
        int blows;
        long last;
    }

    private static final Map<ServerLevel, Long2ObjectOpenHashMap<Wound>> WOUNDS = new WeakHashMap<>();

    static void set(Player player, ClimbState state) {
        if (!ClimbState.of(player).equals(state)) player.setData(Climb.STATE, state);
    }

    static void handle(ServerPlayer player, ClimbPayload p) {
        if (!player.isAlive() || player.isSpectator() || !Double.isFinite(p.at().lengthSqr()) || !Float.isFinite(p.amount())) return;
        ServerLevel level = player.level();
        HumanoidArm arm = p.left() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
        ClimbState state = ClimbState.of(player);
        boolean near = p.at().closerThan(player.getEyePosition(), Climb.REACH + SLACK);
        BlockPos in = BlockPos.containing(p.at().subtract(p.face().getUnitVec3().scale(0.05)));
        switch (p.action()) {
            case ClimbPayload.BLOW -> {
                if (near && Climb.armed(player, arm)) blow(level, player, arm, in, p);
            }
            case ClimbPayload.HOLD -> {
                if (near && Climb.armed(player, arm) && IceGrip.of(level.getBlockState(in)) != null) set(player, state.with(arm, Optional.of(new ClimbState.Hold(p.at(), p.face()))));
            }
            case ClimbPayload.FREE -> {
                if (state.hold(arm).isEmpty()) return;
                if (p.amount() > 0.0F) sound(level, player.getEyePosition(), Climb.PULL_OUT.get(), 0.5F * p.amount());
                set(player, state.with(arm, Optional.empty()));
            }
            case ClimbPayload.TURN -> {
                if (near && Climb.has(player, Climb.ICE_SCREW.get())) {
                    sound(level, p.at(), Climb.SCREW_TURN.get(), 0.8F);
                    dust(level, p.at(), p.face(), level.getBlockState(in), 3);
                }
            }
            case ClimbPayload.SCREW -> {
                if (near) screwIn(player, p.at(), p.face());
            }
            case ClimbPayload.CLIP -> {
                if (level.getEntity((int) p.amount()) instanceof IceScrewEntity screw && screw.position().closerThan(player.getEyePosition(), Climb.REACH + SLACK + 1.0) && Climb.has(player, Climb.CLIMBING_ROPE.get())) clip(player, screw);
            }
            case ClimbPayload.ROPE -> {
                if (state.roped()) set(player, state.rope(state.anchors(), Mth.clamp(p.amount(), 0.0F, Climb.ROPE)));
            }
            case ClimbPayload.CAUGHT -> caught(player, state, Mth.clamp(p.amount(), 0.0F, 4.0F));
            default -> {
            }
        }
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, 0.92F + 0.16F * level.getRandom().nextFloat());
    }

    private static void dust(ServerLevel level, Vec3 at, Direction face, BlockState state, int count) {
        Vec3 out = at.add(face.getUnitVec3().scale(0.08));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), out.x, out.y, out.z, count, 0.08, 0.08, 0.08, 0.06);
    }

    // ---- axes

    private static void blow(ServerLevel level, ServerPlayer player, HumanoidArm arm, BlockPos in, ClimbPayload p) {
        BlockState ice = level.getBlockState(in);
        if (ice.isAir()) return;
        IceGrip grip = IceGrip.of(ice);
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        sound(level, p.at(), grip == null ? Climb.GLANCE.get() : Climb.hit(grip), 0.55F + 0.45F * Mth.clamp(p.amount(), 0.0F, 1.0F));
        dust(level, p.at(), p.face(), ice, grip == null ? 2 : grip == IceGrip.SOFT ? 6 : 10);
        if (level.getRandom().nextInt(grip == null || grip == IceGrip.FROZEN ? 1 : 3) == 0) player.getItemInHand(hand).hurtAndBreak(1, player, hand);
        if (grip == null || grip.breaks == 0 || !player.mayBuild() || !level.mayInteract(player, in)) return;
        var wounds = WOUNDS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
        Wound wound = wounds.computeIfAbsent(in.asLong(), k -> new Wound());
        wound.last = level.getGameTime();
        if (++wound.blows < grip.breaks) {
            level.destroyBlockProgress(id(in), in, Math.min(9, wound.blows * 10 / grip.breaks));
            if (wound.blows * 3 >= grip.breaks * 2) sound(level, p.at(), Climb.ICE_CRACK.get(), 0.7F);
            return;
        }
        // a plate comes off, and what hangs on it
        wounds.remove(in.asLong());
        level.destroyBlockProgress(id(in), in, -1);
        sound(level, p.at(), Climb.ICE_CRACK.get(), 1.0F);
        level.destroyBlock(in, false, player);
        if (grip != IceGrip.BRITTLE) return;
        for (Direction way : Direction.values()) {
            BlockPos next = in.relative(way);
            if (way.getAxis() != p.face().getAxis() && level.getRandom().nextFloat() < 0.35F && IceGrip.of(level.getBlockState(next)) == IceGrip.BRITTLE && level.mayInteract(player, next)) level.destroyBlock(next, false, player);
        }
    }

    private static int id(BlockPos pos) {
        return 0x40000000 | pos.hashCode() & 0x3FFFFFFF;
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 40 != 0) return;
        var wounds = WOUNDS.get(level);
        if (wounds == null) return;
        wounds.long2ObjectEntrySet().removeIf(entry -> {
            BlockPos pos = BlockPos.of(entry.getLongKey());
            IceGrip grip = IceGrip.of(level.getBlockState(pos));
            boolean over = grip == null || level.getGameTime() - entry.getValue().last > SETTLES;
            // the cracks on the block would fade on their own after a while
            level.destroyBlockProgress(id(pos), pos, over ? -1 : Math.min(9, entry.getValue().blows * 10 / Math.max(1, grip.breaks)));
            return over;
        });
    }

    // ---- every tick

    @SubscribeEvent
    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ClimbState state = ClimbState.of(player);
        if (state == ClimbState.NONE) return;
        for (HumanoidArm arm : HumanoidArm.values()) {
            ClimbState.Hold hold = state.hold(arm).orElse(null);
            if (hold == null) continue;
            if (!player.isAlive() || player.isSpectator() || player.isPassenger() || !Climb.armed(player, arm) || !hold.at().closerThan(player.getEyePosition(), Climb.REACH + SLACK)
                    || IceGrip.of(player.level().getBlockState(BlockPos.containing(hold.at().subtract(hold.face().getUnitVec3().scale(0.05))))) == null) state = state.with(arm, Optional.empty());
        }
        if (state.roped()) {
            List<Integer> left = new ArrayList<>(state.anchors());
            float paid = state.paid();
            while (!left.isEmpty() && !holds(player, left.getLast())) {
                left.removeLast();
                // the rope that ran to the lost one is slack now
                if (!left.isEmpty() && anchor(player, left.getLast()) instanceof Vec3 at) paid = (float) Math.min(Climb.ROPE, at.distanceTo(player.position()) + 1.0);
            }
            left.removeIf(id -> !holds(player, id));
            if (!player.isAlive() || player.isSpectator() || !Climb.has(player, Climb.CLIMBING_ROPE.get()) && left.stream().noneMatch(id -> player.level().getEntity(id) instanceof Player)) left.clear();
            if (left.size() != state.anchors().size()) state = state.rope(left, paid);
        }
        set(player, state);
        if (state.hanging() || state.roped() && taut(player, state)) player.resetFallDistance();
    }

    private static boolean holds(ServerPlayer player, int id) {
        Entity at = player.level().getEntity(id);
        if (at instanceof ServerPlayer other) return other.isAlive() && !other.isSpectator() && ClimbState.of(other).anchors().contains(player.getId());
        return at instanceof IceScrewEntity && !at.isRemoved();
    }

    private static Vec3 anchor(ServerPlayer player, int id) {
        return anchor(player.level().getEntity(id), 1.0F);
    }

    /** Where the rope is tied to it. */
    public static Vec3 anchor(Entity entity, float partial) {
        return entity instanceof IceScrewEntity screw ? screw.eye() : entity == null ? null : entity.getPosition(partial).add(0.0, entity.getBbHeight() * 0.55, 0.0);
    }

    private static boolean taut(ServerPlayer player, ClimbState state) {
        Vec3 at = anchor(player, state.anchors().getLast());
        return at != null && at.distanceTo(anchor(player, 1.0F)) > state.paid() - 0.3;
    }

    /** A player on axes or on the rope is not flying. */
    public static boolean supported(Entity entity) {
        return entity instanceof Player player && (ClimbState.of(player).hanging() || ClimbState.of(player).roped());
    }

    @SubscribeEvent
    static void onLogOut(PlayerEvent.PlayerLoggedOutEvent event) {
        set(event.getEntity(), ClimbState.NONE);
    }

    // ---- screws and rope

    static boolean screwIn(ServerPlayer player, Vec3 at, Direction face) {
        ServerLevel level = player.level();
        BlockPos in = BlockPos.containing(at.subtract(face.getUnitVec3().scale(0.05)));
        IceGrip grip = IceGrip.of(level.getBlockState(in));
        if (grip == null || !level.mayInteract(player, in) || !level.getEntitiesOfClass(IceScrewEntity.class, net.minecraft.world.phys.AABB.ofSize(at, 0.5, 0.5, 0.5)).isEmpty()) return false;
        if (!player.hasInfiniteMaterials()) {
            ItemStack stack = ItemStack.EMPTY;
            for (int i = 0; i < player.getInventory().getContainerSize() && stack.isEmpty(); i++) if (player.getInventory().getItem(i).is(Climb.ICE_SCREW.get())) stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) return false;
            stack.shrink(1);
        }
        IceScrewEntity screw = new IceScrewEntity(level, at, face);
        level.addFreshEntity(screw);
        sound(level, at, Climb.SCREW_TURN.get(), 1.0F);
        dust(level, at, face, level.getBlockState(in), 8);
        if (Climb.has(player, Climb.CLIMBING_ROPE.get())) clip(player, screw);
        return true;
    }

    /** On the rope with it, or off again. */
    static void clip(ServerPlayer player, IceScrewEntity screw) {
        ClimbState state = ClimbState.of(player);
        List<Integer> anchors = new ArrayList<>(state.anchors());
        if (!anchors.remove((Integer) screw.getId())) {
            if (anchors.size() >= 60) return;
            anchors.add(screw.getId());
        }
        sound(player.level(), screw.position(), Climb.CLIP.get(), 0.8F);
        Vec3 at = anchors.isEmpty() ? null : anchor(player, anchors.getLast());
        set(player, state.rope(anchors, at == null ? 0.0F : (float) Math.min(Climb.ROPE, at.distanceTo(anchor(player, 1.0F)) + 0.4)));
        player.sendOverlayMessage(Component.translatable(anchors.contains(screw.getId()) ? "message.alterna.climb.clipped" : "message.alterna.climb.unclipped"));
    }

    static void tie(ServerPlayer one, ServerPlayer two) {
        boolean tied = ClimbState.of(one).anchors().contains(two.getId());
        float far = (float) Math.max(6.0, one.distanceTo(two) + 1.0);
        for (ServerPlayer[] pair : new ServerPlayer[][] {{one, two}, {two, one}}) {
            ClimbState state = ClimbState.of(pair[0]);
            List<Integer> anchors = new ArrayList<>(state.anchors());
            anchors.removeIf(id -> pair[0].level().getEntity(id) instanceof Player);
            if (!tied) anchors.add(pair[1].getId());
            set(pair[0], state.rope(anchors, anchors.isEmpty() ? 0.0F : tied ? Climb.ROPE : far));
            pair[0].sendOverlayMessage(Component.translatable(tied ? "message.alterna.climb.untied" : "message.alterna.climb.tied", pair[1].getDisplayName()));
        }
        sound(one.level(), one.position(), Climb.CLIP.get(), 0.8F);
    }

    static void untie(ServerPlayer player) {
        ClimbState state = ClimbState.of(player);
        for (int id : state.anchors()) if (player.level().getEntity(id) instanceof ServerPlayer other) {
            ClimbState theirs = ClimbState.of(other);
            set(other, theirs.rope(theirs.anchors().stream().filter(i -> i != player.getId()).toList(), theirs.paid()));
        }
        set(player, state.rope(List.of(), 0.0F));
        sound(player.level(), player.position(), Climb.CLIP.get(), 0.7F);
        player.sendOverlayMessage(Component.translatable("message.alterna.climb.unclipped"));
    }

    /** The rope stops a fall of this many blocks a tick. */
    private static void caught(ServerPlayer player, ClimbState state, float speed) {
        if (!state.roped()) return;
        Entity at = player.level().getEntity(state.anchors().getLast());
        player.resetFallDistance();
        sound(player.level(), player.position(), Climb.ROPE_CATCH.get(), Mth.clamp(speed, 0.3F, 1.0F));
        if (at instanceof IceScrewEntity screw) {
            IceGrip grip = screw.grip();
            // falling 20 blocks makes about 1.6
            float bears = grip == null ? 0.0F : 0.35F + 2.6F * grip.screw;
            if (speed > bears * (0.85F + 0.3F * player.getRandom().nextFloat())) {
                screw.comeOut();
                player.sendOverlayMessage(Component.translatable("message.alterna.climb.screw_out"));
                return;
            }
        }
        if (speed > 1.15F) player.hurtServer(player.level(), player.damageSources().fall(), (speed - 1.15F) * 7.0F);
    }

    private ClimbServer() {
    }
}
