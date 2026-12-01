package net.rmnad.whitelistsyncmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.rmnad.core.sync.SyncCommands;

public class WhitelistSyncCommands {

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                LiteralArgumentBuilder.<CommandSourceStack>literal("wl")
                        .requires(cs -> cs.permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.ADMINS)))
                        .then(registerSync())
                        .then(registerPush())
                        .then(registerRestart())
        );
    }

    // Forward the shared command result to the sender; failures surface as command errors.
    private static void reply(CommandContext<CommandSourceStack> context, SyncCommands.Result result) throws CommandSyntaxException {
        if (!result.isSuccess()) {
            throw new SimpleCommandExceptionType(new LiteralMessage(result.getMessage())).create();
        }
        context.getSource().sendSuccess(() -> Component.literal(result.getMessage()), false);
    }

    static ArgumentBuilder<CommandSourceStack, ?> registerSync() {
        return Commands.literal("sync")
                .executes(context -> {
                    for (SyncCommands.Result result : SyncCommands.syncAll()) {
                        reply(context, result);
                    }
                    return 0;
                })
                .then(Commands.literal("whitelist").executes(context -> {
                    reply(context, SyncCommands.syncWhitelist());
                    return 0;
                }))
                .then(Commands.literal("ops").executes(context -> {
                    reply(context, SyncCommands.syncOps());
                    return 0;
                }))
                .then(Commands.literal("banned-players").executes(context -> {
                    reply(context, SyncCommands.syncBannedPlayers());
                    return 0;
                }))
                .then(Commands.literal("banned-ips").executes(context -> {
                    reply(context, SyncCommands.syncBannedIps());
                    return 0;
                }));
    }

    static ArgumentBuilder<CommandSourceStack, ?> registerPush() {
        return Commands.literal("push")
                .executes(context -> {
                    for (SyncCommands.Result result : SyncCommands.pushAll()) {
                        reply(context, result);
                    }
                    return 0;
                })
                .then(Commands.literal("whitelist").executes(context -> {
                    reply(context, SyncCommands.pushWhitelist());
                    return 0;
                }))
                .then(Commands.literal("ops").executes(context -> {
                    reply(context, SyncCommands.pushOps());
                    return 0;
                }))
                .then(Commands.literal("banned-players").executes(context -> {
                    reply(context, SyncCommands.pushBannedPlayers());
                    return 0;
                }))
                .then(Commands.literal("banned-ips").executes(context -> {
                    reply(context, SyncCommands.pushBannedIps());
                    return 0;
                }));
    }

    static ArgumentBuilder<CommandSourceStack, ?> registerRestart() {
        return Commands.literal("restart")
                .executes(context -> {
                    SyncCommands.restart();
                    return 0;
                });
    }
}
