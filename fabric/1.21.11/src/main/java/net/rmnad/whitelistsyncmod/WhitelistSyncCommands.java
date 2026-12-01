package net.rmnad.whitelistsyncmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.command.permission.Permission;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.rmnad.core.sync.SyncCommands;

public class WhitelistSyncCommands {

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("wl")
                        .requires(source -> source.getPermissions().hasPermission(new Permission.Level(PermissionLevel.ADMINS)))
                        .then(registerSync())
                        .then(registerPush())
                        .then(registerRestart())
        );
    }

    // Forward the shared command result to the sender; failures surface as command errors.
    private static void reply(CommandContext<ServerCommandSource> context, SyncCommands.Result result) throws CommandSyntaxException {
        if (!result.isSuccess()) {
            throw new SimpleCommandExceptionType(new LiteralMessage(result.getMessage())).create();
        }
        context.getSource().sendFeedback(() -> Text.literal(result.getMessage()), false);
    }

    static ArgumentBuilder<ServerCommandSource, ?> registerSync() {
        return CommandManager.literal("sync")
                .executes(context -> {
                    for (SyncCommands.Result result : SyncCommands.syncAll()) {
                        reply(context, result);
                    }
                    return 0;
                })
                .then(CommandManager.literal("whitelist").executes(context -> {
                    reply(context, SyncCommands.syncWhitelist());
                    return 0;
                }))
                .then(CommandManager.literal("ops").executes(context -> {
                    reply(context, SyncCommands.syncOps());
                    return 0;
                }))
                .then(CommandManager.literal("banned-players").executes(context -> {
                    reply(context, SyncCommands.syncBannedPlayers());
                    return 0;
                }))
                .then(CommandManager.literal("banned-ips").executes(context -> {
                    reply(context, SyncCommands.syncBannedIps());
                    return 0;
                }));
    }

    static ArgumentBuilder<ServerCommandSource, ?> registerPush() {
        return CommandManager.literal("push")
                .executes(context -> {
                    for (SyncCommands.Result result : SyncCommands.pushAll()) {
                        reply(context, result);
                    }
                    return 0;
                })
                .then(CommandManager.literal("whitelist").executes(context -> {
                    reply(context, SyncCommands.pushWhitelist());
                    return 0;
                }))
                .then(CommandManager.literal("ops").executes(context -> {
                    reply(context, SyncCommands.pushOps());
                    return 0;
                }))
                .then(CommandManager.literal("banned-players").executes(context -> {
                    reply(context, SyncCommands.pushBannedPlayers());
                    return 0;
                }))
                .then(CommandManager.literal("banned-ips").executes(context -> {
                    reply(context, SyncCommands.pushBannedIps());
                    return 0;
                }));
    }

    static ArgumentBuilder<ServerCommandSource, ?> registerRestart() {
        return CommandManager.literal("restart")
                .executes(context -> {
                    SyncCommands.restart();
                    return 0;
                });
    }
}
