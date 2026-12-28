package com.huwng.alterna.radio.voice;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.radio.RadioNetwork;
import com.huwng.alterna.radio.RadioReceptionPayload;
import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import de.maxhenkel.voicechat.api.packets.ConvertablePacket;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jspecify.annotations.Nullable;

/**
 * Puts the voices of Simple Voice Chat on the air. That mod finds this class by its annotation; without
 * it nothing here is ever loaded. The voice goes out as it was recorded, what the waves do to it
 * happens where it is heard (client.radio.RadioVoiceReceiver).
 */
@ForgeVoicechatPlugin
public class RadioVoicePlugin implements VoicechatPlugin, RadioNetwork.Voice {
    public static final String CATEGORY = "alterna_radio";
    private static final int FRAME_MILLIS = 20;

    private volatile @Nullable VoicechatServerApi api;
    private @Nullable ScheduledExecutorService clock;

    @Override
    public String getPluginId() {
        return Alterna.MODID;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> {
            this.api = event.getVoicechat();
            this.api.registerVolumeCategory(this.api.volumeCategoryBuilder().setId(CATEGORY).setName("Radio").setDescription("Voices from Alterna radios").build());
            this.clock = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform().daemon().name("Alterna Radio Stations").factory());
            RadioNetwork.voice = this;
        });
        registration.registerEvent(VoicechatServerStoppedEvent.class, event -> {
            RadioNetwork.voice = null;
            this.api = null;
            if (this.clock != null) this.clock.shutdownNow();
        });
        registration.registerEvent(MicrophonePacketEvent.class, this::onVoice);
        if (FMLEnvironment.getDist() == Dist.CLIENT) com.huwng.alterna.client.radio.RadioVoiceReceiver.register(registration);
    }

    private void onVoice(MicrophonePacketEvent event) {
        VoicechatConnection connection = event.getSenderConnection();
        if (connection == null) return;
        UUID sender = connection.getPlayer().getUuid();
        RadioNetwork.overheard(sender, event.getPacket().getOpusEncodedData());
        send(sender, event.getPacket());
    }

    private void send(UUID sender, ConvertablePacket packet) {
        VoicechatServerApi api = this.api;
        if (api == null) return;
        for (RadioNetwork.Outlet outlet : RadioNetwork.outletsOf(sender)) {
            UUID channel = RadioReceptionPayload.channel(outlet.holder(), sender);
            VoicechatConnection holder = api.getConnectionOf(outlet.holder());
            if (holder != null) api.sendStaticSoundPacketTo(holder, packet.staticSoundPacketBuilder().channelId(channel).category(CATEGORY).build());
            for (UUID bystander : outlet.bystanders()) {
                VoicechatConnection connection = api.getConnectionOf(bystander);
                if (connection != null) api.sendEntitySoundPacketTo(connection, packet.entitySoundPacketBuilder().channelId(channel).category(CATEGORY).entityUuid(outlet.holder()).whispering(false).distance(outlet.reach()).build());
            }
        }
    }

    @Override
    public void play(UUID sender, List<byte[]> opus, Runnable whenDone) {
        ScheduledExecutorService clock = this.clock;
        if (clock == null || clock.isShutdown()) {
            whenDone.run();
            return;
        }
        // a moment of open carrier before and after, as when a person presses the button
        clock.schedule(() -> this.playFrame(clock, sender, opus, 0, System.nanoTime(), whenDone), 350, TimeUnit.MILLISECONDS);
    }

    private void playFrame(ScheduledExecutorService clock, UUID sender, List<byte[]> opus, int frame, long start, Runnable whenDone) {
        VoicechatServerApi api = this.api;
        if (frame > opus.size() || api == null) {
            clock.schedule(whenDone, 250, TimeUnit.MILLISECONDS);
            return;
        }
        byte[] data = frame < opus.size() ? opus.get(frame) : new byte[0]; // an empty one ends it
        for (RadioNetwork.Outlet outlet : RadioNetwork.outletsOf(sender)) {
            UUID channel = RadioReceptionPayload.channel(outlet.holder(), sender);
            VoicechatConnection holder = api.getConnectionOf(outlet.holder());
            if (holder != null) api.sendStaticSoundPacketTo(holder, api.createPacket().staticSoundPacketBuilder().sender(sender).opusEncodedData(data).sequenceNumber(frame).channelId(channel).category(CATEGORY).build());
            for (UUID bystander : outlet.bystanders()) {
                VoicechatConnection connection = api.getConnectionOf(bystander);
                if (connection != null) api.sendEntitySoundPacketTo(connection, api.createPacket().entitySoundPacketBuilder().sender(sender).opusEncodedData(data).sequenceNumber(frame).channelId(channel).category(CATEGORY).entityUuid(outlet.holder()).whispering(false).distance(outlet.reach()).build());
            }
        }
        long next = start + (frame + 1L) * FRAME_MILLIS * 1_000_000L - System.nanoTime();
        clock.schedule(() -> this.playFrame(clock, sender, opus, frame + 1, start, whenDone), Math.max(next, 0L), TimeUnit.NANOSECONDS);
    }
}
