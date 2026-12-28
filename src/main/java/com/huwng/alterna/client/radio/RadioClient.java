package com.huwng.alterna.client.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.ModDataComponents;
import com.huwng.alterna.item.RadioItem;
import com.huwng.alterna.radio.RadioCrackPayload;
import com.huwng.alterna.radio.RadioReceptionPayload;
import com.huwng.alterna.radio.RadioSettings;
import com.huwng.alterna.radio.RadioTunePayload;
import com.huwng.alterna.radio.RadioWaves;
import com.huwng.alterna.sound.ModSounds;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** The player's side of the radio: the knobs, what comes out of the loudspeakers around, and the talk button. */
@EventBusSubscriber(modid = Alterna.MODID, value = Dist.CLIENT)
public final class RadioClient {
    /** A radio that receives something, the player's own or one nearby. */
    static final class Loudspeaker {
        final RadioDsp.Signal signal = new RadioDsp.Signal();
        List<RadioReceptionPayload.Sender> senders = List.of();
        @Nullable RadioNoise noise;
        int sinceTold, silent;
    }

    private record Line(RadioDsp.Voice voice, RadioDsp.Signal signal) {
    }

    private static final Map<UUID, Loudspeaker> SPEAKERS = new HashMap<>();
    /** By voice chat channel; the voice chat asks from its own threads. */
    private static final Map<UUID, Line> LINES = new ConcurrentHashMap<>();
    /** Ticks the squelch stays open after the frequency knob was turned, so that one can hear what one turns past. */
    private static final int LISTEN_AFTER_TURNING = 26;

    /** Which knob the wheel turns. */
    static boolean volumeKnob;
    static int sinceTurned = 100;
    private static @Nullable RadioTunePayload unsent;
    private static int sinceClicked = 100;
    private static long lastTurn;
    private static volatile boolean talking;

    /** The talk button of the radio is down; counts as push-to-talk of the voice chat as well. */
    public static boolean isTalking() {
        return talking;
    }

    static @Nullable Loudspeaker speakerOf(Player player) {
        return SPEAKERS.get(player.getUUID());
    }

    /** Null for voices that have nothing to do with a radio. */
    static short @Nullable [] receive(UUID channel, short[] audio) {
        Line line = LINES.get(channel);
        return line == null ? null : line.voice.run(audio, line.signal);
    }

    public static void onReception(RadioReceptionPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Player holder = mc.level.getPlayerByUUID(payload.holder());
        Loudspeaker speaker = SPEAKERS.get(payload.holder());
        if (payload.senders().isEmpty() || holder == null) {
            if (speaker != null && !speaker.senders.isEmpty()) hangUp(payload.holder(), speaker, holder);
            return;
        }
        if (speaker == null) SPEAKERS.put(payload.holder(), speaker = new Loudspeaker());
        RadioDsp.Signal signal = speaker.signal;
        RadioReceptionPayload.Sender best = payload.senders().getFirst();
        signal.margin = best.margin();
        signal.offset = best.offset();
        signal.tone = best.tone();
        signal.jam = payload.senders().size() < 2 ? 0.0F : Mth.clamp(1.0F - (best.margin() - payload.senders().get(1).margin()) / 7.0F, 0.0F, 1.0F);
        signal.underWater = RadioWaves.underWater(mc.level, holder.getEyePosition());
        signal.gain = gain(payload.volume());
        for (RadioReceptionPayload.Sender old : speaker.senders) {
            if (payload.senders().stream().noneMatch(sender -> sender.id().equals(old.id()))) LINES.remove(RadioReceptionPayload.channel(payload.holder(), old.id()));
        }
        for (RadioReceptionPayload.Sender sender : payload.senders()) {
            LINES.computeIfAbsent(RadioReceptionPayload.channel(payload.holder(), sender.id()), key -> new Line(new RadioDsp.Voice(), signal));
        }
        if (speaker.senders.isEmpty()) play(ModSounds.RADIO_OPEN.get(), holder, signal.gain);
        speaker.senders = payload.senders();
        speaker.sinceTold = 0;
        signal.open = true;
    }

    private static void hangUp(UUID id, Loudspeaker speaker, @Nullable Player holder) {
        for (RadioReceptionPayload.Sender sender : speaker.senders) LINES.remove(RadioReceptionPayload.channel(id, sender.id()));
        speaker.senders = List.of();
        speaker.signal.tone = false;
        speaker.signal.jam = 0.0F;
        speaker.signal.offset = 0;
        speaker.signal.open = false;
        if (holder != null) play(ModSounds.RADIO_TAIL.get(), holder, speaker.signal.gain);
    }

    public static void onCrack(RadioCrackPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack radio = player == null ? null : RadioItem.listeningTo(player);
        if (radio == null) return;
        Loudspeaker speaker = SPEAKERS.computeIfAbsent(player.getUUID(), key -> new Loudspeaker());
        speaker.signal.gain = gain(RadioItem.settings(radio).volume());
        speaker.signal.crackSize = payload.size();
        speaker.signal.cracks++;
        speaker.silent = 0;
    }

    /** Ears go by ratios, so the knob does too. */
    private static float gain(int volume) {
        return volume <= 0 ? 0.0F : (float) Math.pow(10.0, (volume - RadioSettings.MAX_VOLUME) * 2.1 / 20.0);
    }

    private static void play(SoundEvent sound, Player holder, float volume) {
        Minecraft mc = Minecraft.getInstance();
        if (holder == mc.player) mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, volume));
        else mc.level.playLocalSound(holder.getX(), holder.getEyeY(), holder.getZ(), sound, SoundSource.PLAYERS, volume, 1.0F, false);
    }

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            talking = false;
            return;
        }
        talking = RadioItem.isSending(player);
        sinceTurned++;
        sinceClicked++;
        if (unsent != null) {
            ClientPacketDistributor.sendToServer(unsent);
            unsent = null;
        }
        if (heldWhileSneaking(player) == null) volumeKnob = false;

        ItemStack own = RadioItem.listeningTo(player);
        boolean searching = own != null && !talking && sinceTurned < LISTEN_AFTER_TURNING;
        if (searching) SPEAKERS.computeIfAbsent(player.getUUID(), key -> new Loudspeaker());
        for (Iterator<Map.Entry<UUID, Loudspeaker>> all = SPEAKERS.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<UUID, Loudspeaker> entry = all.next();
            Loudspeaker speaker = entry.getValue();
            Player holder = mc.level.getPlayerByUUID(entry.getKey());
            if (!speaker.senders.isEmpty() && ++speaker.sinceTold > 40) hangUp(entry.getKey(), speaker, holder);
            if (holder == player) {
                if (own != null) speaker.signal.gain = gain(RadioItem.settings(own).volume());
                if (speaker.senders.isEmpty()) {
                    speaker.signal.open = searching;
                    if (searching) speaker.signal.margin = -14.0F;
                }
            }
            speaker.silent = speaker.signal.open ? 0 : speaker.silent + 1;
            // long enough for the queued noise to run out, and for thunder to roll away
            if (holder == null || speaker.silent > 60) {
                if (speaker.noise != null) speaker.noise.end();
                all.remove();
            } else if (speaker.noise == null || !mc.isPaused() && !mc.getSoundManager().isActive(speaker.noise)) {
                speaker.noise = new RadioNoise(speaker.signal, holder == player ? null : holder);
                mc.getSoundManager().play(speaker.noise);
            }
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        for (Loudspeaker speaker : SPEAKERS.values()) if (speaker.noise != null) speaker.noise.end();
        SPEAKERS.clear();
        LINES.clear();
        unsent = null;
        talking = false;
    }

    /** The hand whose radio the wheel turns, if any. */
    static @Nullable InteractionHand heldWhileSneaking(LocalPlayer player) {
        // the key itself: the player only takes notice of it at the next tick
        if (!Minecraft.getInstance().options.keyShift.isDown() || player.isSpectator() || player.isUsingItem()) return null;
        if (RadioItem.is(player.getMainHandItem())) return InteractionHand.MAIN_HAND;
        return player.getMainHandItem().isEmpty() && RadioItem.is(player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
    }

    @SubscribeEvent
    static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        InteractionHand hand = player == null || mc.screen != null ? null : heldWhileSneaking(player);
        // with shift held some mice and touchpads scroll sideways, which the game takes for the wheel as well
        double wheel = event.getScrollDeltaY() != 0.0 ? event.getScrollDeltaY() : -event.getScrollDeltaX();
        if (hand == null || wheel == 0.0) return;
        event.setCanceled(true);
        turn(player, hand, wheel > 0.0 ? 1 : -1, mc.options.keySprint.isDown());
    }

    static void turn(LocalPlayer player, InteractionHand hand, int way, boolean coarse) {
        ItemStack stack = player.getItemInHand(hand);
        RadioSettings before = RadioItem.settings(stack), after;
        if (volumeKnob || !before.on()) {
            after = before.turnVolume(way);
            volumeKnob = true;
        } else {
            // a quick turn of the wheel covers more ground
            long now = System.nanoTime(), since = (now - lastTurn) / 1_000_000L;
            lastTurn = now;
            after = before.turnChannel(way * (coarse ? 100 : since < 40 ? 10 : since < 90 ? 3 : 1));
            sinceTurned = 0;
        }
        if (after.equals(before)) return;
        stack.set(ModDataComponents.RADIO_SETTINGS, after);
        unsent = new RadioTunePayload(hand == InteractionHand.OFF_HAND, after);
        boolean switched = before.on() != after.on();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI((switched ? ModSounds.RADIO_SWITCH : ModSounds.RADIO_KNOB).get(), 0.97F + 0.06F * player.getRandom().nextFloat(), switched ? 0.6F : 0.3F));
        player.sendOverlayMessage(!after.on() ? Component.translatable("item.alterna.radio.off")
                : volumeKnob ? Component.translatable("item.alterna.radio.volume", after.volume()) : Component.translatable("item.alterna.radio.frequency", after.frequency()));
    }

    /** Sneaking and attacking changes the knob, unless there is something to hit. */
    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || heldWhileSneaking(mc.player) == null) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (sinceClicked > 3) {
            volumeKnob = !volumeKnob;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.RADIO_KNOB.get(), 0.8F, 0.3F));
            RadioSettings settings = RadioItem.settings(mc.player.getItemInHand(heldWhileSneaking(mc.player)));
            mc.player.sendOverlayMessage(volumeKnob ? Component.translatable("item.alterna.radio.volume", settings.volume()) : Component.translatable("item.alterna.radio.frequency", settings.frequency()));
        }
        sinceClicked = 0; // it comes again every tick while the button is held
    }

    private RadioClient() {
    }
}
