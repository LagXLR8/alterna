package com.huwng.alterna.radio;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.item.RadioItem;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /radio echo, beacon, signal, clear: stations for trying the radio without a second player. */
@EventBusSubscriber(modid = Alterna.MODID)
public final class RadioCommand {
    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("radio")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("echo").executes(context -> place(context.getSource(), true)))
                .then(Commands.literal("beacon").executes(context -> place(context.getSource(), false)))
                .then(Commands.literal("signal").executes(context -> signal(context.getSource())))
                .then(Commands.literal("clear").executes(context -> {
                    int count = RadioNetwork.STATIONS.size();
                    RadioNetwork.STATIONS.clear();
                    context.getSource().sendSuccess(() -> Component.translatable("commands.alterna.radio.cleared", count), false);
                    return count;
                })));
    }

    private static int channel(ServerPlayer player) {
        ItemStack radio = RadioItem.listeningTo(player);
        return (radio == null ? RadioSettings.DEFAULT : RadioItem.settings(radio)).channel();
    }

    private static int place(CommandSourceStack source, boolean echo) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int channel = channel(player);
        RadioNetwork.STATIONS.add(new RadioStation(player.level(), RadioNetwork.antenna(player), channel, echo));
        source.sendSuccess(() -> Component.translatable(echo ? "commands.alterna.radio.echo" : "commands.alterna.radio.beacon", RadioSettings.frequency(channel)), false);
        return 1;
    }

    private static int signal(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        int count = 0;
        for (RadioStation station : RadioNetwork.STATIONS) {
            if (station.level != player.level()) continue;
            float margin = RadioWaves.margin(station.level, station.pos, RadioNetwork.antenna(player), 0);
            int distance = (int) station.pos.distanceTo(player.getEyePosition());
            source.sendSuccess(() -> Component.translatable("commands.alterna.radio.signal", RadioSettings.frequency(station.channel), distance,
                    margin <= RadioWaves.NOTHING + 10.0F ? "-" : String.format(Locale.ROOT, "%+.1f dB", margin)), false);
            count++;
        }
        if (count == 0) source.sendFailure(Component.translatable("commands.alterna.radio.none"));
        return count;
    }

    private RadioCommand() {
    }
}
