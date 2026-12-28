package com.huwng.alterna.gravity;

import com.huwng.alterna.Alterna;
import com.huwng.alterna.worldgen.sea.SeaZone;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;

/**
 * Đăng ký lệnh /gravitydebug để test lưu trữ dữ liệu trọng lực ở Bước 1.
 */
@EventBusSubscriber(modid = Alterna.MODID)
public class ModCommands {

    private static final SuggestionProvider<CommandSourceStack> DIRECTION_SUGGESTIONS =
            (context, builder) -> {
                Arrays.stream(Direction.values())
                        .map(d -> d.getSerializedName())
                        .forEach(builder::suggest);
                return builder.buildFuture();
            };

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("gravitydebug")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .then(Commands.literal("set")
                                .then(Commands.argument("direction", StringArgumentType.word())
                                        .suggests(DIRECTION_SUGGESTIONS)
                                        .executes(ModCommands::executeSet)))
                        .then(Commands.literal("get")
                                .executes(ModCommands::executeGet))
        );
        // Debug: teleport to the nearest Fungite Bay
        event.getDispatcher().register(
                Commands.literal("findbay")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ModCommands::executeFindBay)
        );
        // Debug: teleport to the nearest Rimstone Grove
        event.getDispatcher().register(
                Commands.literal("fixbays")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            int n = com.huwng.alterna.worldgen.GiantCrackParams.fixBays(src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 24);
                            if (n == 0) src.sendFailure(Component.literal("Không có vịnh nào đang tải quanh đây"));
                            else src.sendSuccess(() -> Component.literal("Đã rải lại đèn và sửa màu nước ở " + n + " chunk"), false);
                            return n;
                        })
        );
        // Debug: teleport to the nearest Frostlace Shelf
        event.getDispatcher().register(
                Commands.literal("findfrost")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestFrostlaceShelf(
                                    src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 3);
                            if (pos == null) {
                                src.sendFailure(Component.literal("Không tìm thấy Thềm Băng Ren nào gần đây"));
                                return 0;
                            }
                            if (src.getPlayer() != null) src.getPlayer().teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                            src.sendSuccess(() -> Component.literal("Thềm Băng Ren: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
                            return 1;
                        })
        );
        event.getDispatcher().register(
                Commands.literal("findden")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestSpiderDen(
                                    src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 3);
                            if (pos == null) {
                                src.sendFailure(Component.literal("Không tìm thấy Hang Ổ Nhện nào gần đây"));
                                return 0;
                            }
                            if (src.getPlayer() != null) src.getPlayer().teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                            src.sendSuccess(() -> Component.literal("Hang Ổ Nhện: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
                            return 1;
                        })
        );
        event.getDispatcher().register(
                Commands.literal("findwarren")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ctx -> {
                            CommandSourceStack src = ctx.getSource();
                            net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestWarren(
                                    src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 3);
                            if (pos == null) {
                                src.sendFailure(Component.literal("Không tìm thấy hang Chuột Thỏ nào gần đây"));
                                return 0;
                            }
                            if (src.getPlayer() != null) src.getPlayer().teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                            src.sendSuccess(() -> Component.literal("Hang Chuột Thỏ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
                            return 1;
                        })
        );
        event.getDispatcher().register(
                Commands.literal("findgrove")
                        .requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                        .executes(ModCommands::executeFindGrove)
        );
        // Debug: teleport to a place in the nearest deep sea
        var findSea = Commands.literal("findsea").requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        for (SeaZone zone : SeaZone.values()) findSea.then(Commands.literal(zone.id).executes(ctx -> executeFindSea(ctx, zone)));
        event.getDispatcher().register(findSea);
    }

    private static int executeSet(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        String raw = StringArgumentType.getString(ctx, "direction");

        Direction direction = Arrays.stream(Direction.values())
                .filter(d -> d.getSerializedName().equalsIgnoreCase(raw))
                .findFirst()
                .orElse(null);

        if (direction == null) {
            ctx.getSource().sendFailure(Component.literal("Hướng không hợp lệ: " + raw));
            return 0;
        }

        GravityApi.setDirection(player, direction);
        ctx.getSource().sendSuccess(
                () -> Component.literal("Đã set gravity direction = " + direction.getSerializedName()
                        + " cho " + player.getName().getString()),
                true
        );
        return 1;
    }

    private static int executeFindBay(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestFungiteBay(
                player.level(), player.blockPosition(), 3);
        if (pos == null) {
            ctx.getSource().sendFailure(Component.literal("Không tìm thấy Fungite Bay nào gần đây"));
            return 0;
        }
        player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ctx.getSource().sendSuccess(() -> Component.literal("Fungite Bay: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
        return 1;
    }

    private static int executeFindGrove(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestRimstoneGrove(
                src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 3);
        if (pos == null) {
            src.sendFailure(Component.literal("Không tìm thấy Rimstone Grove nào gần đây"));
            return 0;
        }
        if (src.getPlayer() != null) src.getPlayer().teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        src.sendSuccess(() -> Component.literal("Rimstone Grove: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
        return 1;
    }

    private static int executeFindSea(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, SeaZone zone) {
        CommandSourceStack src = ctx.getSource();
        net.minecraft.core.BlockPos pos = com.huwng.alterna.worldgen.GiantCrackParams.findNearestSeaZone(
                src.getLevel(), net.minecraft.core.BlockPos.containing(src.getPosition()), 3, zone);
        if (pos == null) {
            src.sendFailure(Component.literal("Không tìm thấy vùng biển sâu nào gần đây"));
            return 0;
        }
        if (src.getPlayer() != null) src.getPlayer().teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        src.sendSuccess(() -> Component.translatable("biome.alterna." + zone.id).append(": " + pos.getX() + " " + pos.getY() + " " + pos.getZ()), false);
        return 1;
    }

    private static int executeGet(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Direction current = GravityApi.getDirection(player);
        ctx.getSource().sendSuccess(
                () -> Component.literal("Gravity direction hiện tại: " + current.getSerializedName()),
                false
        );
        return 1;
    }
}
