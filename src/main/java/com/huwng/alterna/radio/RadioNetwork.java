package com.huwng.alterna.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.RadioItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * Who is sending, who receives them and how well. Works the same with and without a voice chat mod:
 * the players get the noise and the signal strength from here, and the voice chat plugin asks here
 * where to pass a voice on to.
 */
@EventBusSubscriber(modid = Alterna.MODID)
public final class RadioNetwork {
    /** Filled in by the voice chat plugin if there is one. */
    public interface Voice {
        void play(UUID sender, List<byte[]> opus, Runnable whenDone);
    }

    /** One radio a voice comes out of: its owner, and the others near enough to hear it. */
    public record Outlet(UUID holder, List<UUID> bystanders, float reach) {
    }

    private record Sender(UUID id, ServerLevel level, Vec3 pos, int channel, boolean tone) {
    }

    /** What a set received last, and who was told. */
    private record Reception(int volume, List<RadioReceptionPayload.Sender> senders, Set<UUID> told, int channel) {
    }

    public static volatile @Nullable Voice voice;
    /** Read by the voice chat's own threads, so it is always replaced as a whole. */
    private static volatile Map<UUID, List<Outlet>> outlets = Map.of();

    /** Below this the squelch stays shut. */
    private static final float SQUELCH = -1.5F;
    /** A signal this much stronger than another silences it. */
    static final float CAPTURE = 7.0F;
    private static final double TOLD_WITHIN = 32.0;
    private static final float IN_THE_BAG = 3.0F;
    private static final int EVERY = 4;

    static final List<RadioStation> STATIONS = new CopyOnWriteArrayList<>();
    private static final Map<UUID, Reception> RECEPTIONS = new HashMap<>();
    private static Map<UUID, Integer> lastSenders = Map.of();

    public static List<Outlet> outletsOf(UUID sender) {
        return outlets.getOrDefault(sender, List.of());
    }

    /** Called by the voice chat for every bit of voice of somebody who may be on the air. */
    public static void overheard(UUID sender, byte[] opus) {
        for (RadioStation station : STATIONS) if (sender.equals(station.hears)) station.record(opus);
    }

    static float reach(int volume) {
        return 3.0F + 1.3F * volume;
    }

    static Vec3 antenna(ServerPlayer player) {
        return player.getEyePosition().add(0.0, -0.15, 0.0);
    }

    @SubscribeEvent
    static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        List<Sender> senders = new ArrayList<>();
        for (ServerPlayer player : players) {
            if (RadioItem.isSending(player) && !player.isSpectator()) senders.add(new Sender(player.getUUID(), player.level(), antenna(player), RadioItem.settings(player.getUseItem()).channel(), false));
        }
        for (RadioStation station : STATIONS) {
            UUID heard = null;
            if (station.echo && !station.sending) {
                for (Sender sender : senders) {
                    if (sender.level == station.level && sender.channel == station.channel && RadioWaves.margin(station.level, sender.pos, station.pos, 0) > SQUELCH) heard = sender.id;
                }
            }
            station.tick(heard);
        }
        for (RadioStation station : STATIONS) if (station.sending) senders.add(new Sender(station.id, station.level, station.pos, station.channel, station.tone));
        if (senders.isEmpty() && RECEPTIONS.isEmpty()) {
            if (!outlets.isEmpty()) outlets = Map.of();
            lastSenders = Map.of();
            return;
        }

        Map<UUID, Integer> now = new HashMap<>();
        for (Sender sender : senders) now.put(sender.id, sender.channel);
        boolean changed = !now.equals(lastSenders);
        lastSenders = now;
        Map<UUID, List<Outlet>> routes = new HashMap<>();
        Set<UUID> present = new HashSet<>();
        for (ServerPlayer player : players) {
            present.add(player.getUUID());
            receive(server, players, player, senders, changed || (server.getTickCount() + player.getId()) % EVERY == 0, routes);
        }
        for (Iterator<UUID> left = RECEPTIONS.keySet().iterator(); left.hasNext(); ) if (!present.contains(left.next())) left.remove();
        outlets = routes;
    }

    private static void receive(MinecraftServer server, List<ServerPlayer> players, ServerPlayer player, List<Sender> senders, boolean due, Map<UUID, List<Outlet>> routes) {
        UUID id = player.getUUID();
        Reception last = RECEPTIONS.get(id);
        // one antenna for both ways: who talks is deaf
        ItemStack radio = player.isSpectator() || !player.isAlive() || RadioItem.isSending(player) ? null : RadioItem.listeningTo(player);
        RadioSettings settings = radio == null ? null : RadioItem.settings(radio);
        List<RadioReceptionPayload.Sender> heard = List.of();
        if (settings != null) {
            due |= last != null && (last.volume != settings.volume() || last.channel != settings.channel()) || last == null;
            heard = due ? listen(player, settings, radio == player.getMainHandItem() || radio == player.getOffhandItem(), senders) : last.senders;
        }
        if (heard.isEmpty()) {
            if (last == null) return;
            RECEPTIONS.remove(id);
            if (!last.senders.isEmpty()) tell(server, last.told, new RadioReceptionPayload(id, 0, List.of()));
            return;
        }

        Set<UUID> near = new HashSet<>();
        List<UUID> bystanders = new ArrayList<>();
        float reach = reach(settings.volume());
        near.add(id);
        for (ServerPlayer other : players) {
            if (other == player || other.level() != player.level()) continue;
            double distance = other.distanceTo(player);
            if (distance < TOLD_WITHIN) near.add(other.getUUID());
            if (distance < reach) bystanders.add(other.getUUID());
        }
        if (last != null) {
            Set<UUID> gone = new HashSet<>(last.told);
            gone.removeAll(near);
            if (!gone.isEmpty()) tell(server, gone, new RadioReceptionPayload(id, 0, List.of()));
        }
        if (due || !near.equals(last.told)) tell(server, near, new RadioReceptionPayload(id, settings.volume(), heard));
        RECEPTIONS.put(id, new Reception(settings.volume(), heard, near, settings.channel()));
        Outlet outlet = new Outlet(id, bystanders, reach);
        for (RadioReceptionPayload.Sender sender : heard) if (!sender.tone()) routes.computeIfAbsent(sender.id(), key -> new ArrayList<>()).add(outlet);
    }

    /** The strongest signal, and a second one if it is strong enough to spoil the first. */
    private static List<RadioReceptionPayload.Sender> listen(ServerPlayer player, RadioSettings settings, boolean inHand, List<Sender> senders) {
        List<RadioReceptionPayload.Sender> heard = new ArrayList<>();
        for (Sender sender : senders) {
            int offset = Math.abs(sender.channel - settings.channel());
            if (offset > 2 || sender.level != player.level() || sender.id.equals(player.getUUID())) continue;
            float margin = RadioWaves.margin(sender.level, sender.pos, antenna(player), offset) - (inHand ? 0.0F : IN_THE_BAG);
            if (margin > SQUELCH) heard.add(new RadioReceptionPayload.Sender(sender.id, margin, offset, sender.tone));
        }
        heard.sort(Comparator.comparingDouble(RadioReceptionPayload.Sender::margin).reversed());
        if (heard.size() > 1 && heard.get(0).margin() - heard.get(1).margin() > CAPTURE) return List.of(heard.get(0));
        return heard.size() > 2 ? List.copyOf(heard.subList(0, 2)) : List.copyOf(heard);
    }

    private static void tell(MinecraftServer server, Set<UUID> who, RadioReceptionPayload what) {
        for (UUID id : who) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) PacketDistributor.sendToPlayer(player, what);
        }
    }

    @SubscribeEvent
    static void onLightning(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel level)) return;
        for (ServerPlayer player : level.players()) {
            double distance = Math.hypot(player.getX() - bolt.getX(), player.getZ() - bolt.getZ());
            if (distance > 700.0 || RadioItem.listeningTo(player) == null || RadioWaves.underWater(level, player.getEyePosition())) continue;
            float size = (float) (1.0 - distance / 700.0) * (level.canSeeSky(BlockPos.containing(player.getEyePosition())) ? 1.0F : 0.3F);
            PacketDistributor.sendToPlayer(player, new RadioCrackPayload(size));
        }
    }

    @SubscribeEvent
    static void onServerStopped(ServerStoppedEvent event) {
        STATIONS.clear();
        RECEPTIONS.clear();
        lastSenders = Map.of();
        outlets = Map.of();
    }

    private RadioNetwork() {
    }
}
