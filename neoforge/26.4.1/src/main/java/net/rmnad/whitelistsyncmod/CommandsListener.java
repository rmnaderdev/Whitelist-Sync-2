package net.rmnad.whitelistsyncmod;

import com.google.common.net.InetAddresses;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseBox;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.players.NameAndId;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.CommandEvent;
import net.rmnad.core.Log;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.sync.SyncActions;

import java.util.Collection;

@EventBusSubscriber(modid = WhitelistSync2.MODID)
public class CommandsListener {

    @SubscribeEvent
    public static void onCommandEvent(CommandEvent event) {
        // Commands are parsed with a ParseContext as source since 26.4, so bind the real sender.
        ParseBox.Result result = event.getParseResults();
        CommandContext<?> parsed = result.getParseResults().getContext().build(result.commandString());
        @SuppressWarnings("unchecked")
        CommandContext<CommandSourceStack> context = ((CommandContext<CommandSourceStack>) parsed).copyFor(event.getExecutionContext());
        String command = context.getInput();

        // Ignore if player does not have permission
        if (!context.getSource().permissions().hasPermission(new Permission.HasCommandLevel(PermissionLevel.ADMINS)))
            return;

        if (command.startsWith("whitelist add")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");

                for (var target : targets) {
                    SyncActions.whitelistAdd(new PlayerRef(target.id(), target.name()));
                }

            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling whitelist add command: " + e.getMessage());
            }
        }
        else if (command.startsWith("whitelist remove")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");

                for (var target : targets) {
                    SyncActions.whitelistRemove(new PlayerRef(target.id(), target.name()));
                }

            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling whitelist remove command: " + e.getMessage());
            }
        }
        else if (command.startsWith("op ")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");

                for (var target : targets) {
                    SyncActions.opAdd(new PlayerRef(target.id(), target.name()));
                }

            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling op command: " + e.getMessage());
            }
        }
        else if (command.startsWith("deop ")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");

                for (var target : targets) {
                    SyncActions.opRemove(new PlayerRef(target.id(), target.name()));
                }

            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling deop command: " + e.getMessage());
            }
        }
        else if (command.startsWith("ban-ip ")) {
            try {
                String target = StringArgumentType.getString(context, "target");
                String reason = null;
                try {
                    reason = MessageArgument.getMessage(context, "reason").getString();
                } catch (IllegalArgumentException e) {
                    // No reason provided
                }

                if (!InetAddresses.isInetAddress(target)) {
                    // Target is player, get player ip address
                    ServerPlayer player = context.getSource().getServer().getPlayerList().getPlayerByName(target);
                    if (player != null) {
                        target = player.getIpAddress();
                    } else {
                        return;
                    }
                }

                SyncActions.bannedIpAdd(target, reason);
            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling ban-ip command: " + e.getMessage());
            }
        }
        else if (command.startsWith("pardon-ip ")) {
            try {
                String target = StringArgumentType.getString(context, "target");

                SyncActions.bannedIpRemove(target);
            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling pardon-ip command: " + e.getMessage());
            }
        }
        else if (command.startsWith("ban ")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");
                String reason = null;
                try {
                    reason = MessageArgument.getMessage(context, "reason").getString();
                } catch (IllegalArgumentException e) {
                    // No reason provided
                }

                for (var target : targets) {
                    SyncActions.bannedPlayerAdd(new PlayerRef(target.id(), target.name()), reason);
                }
            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling ban command: " + e.getMessage());
            }
        }
        else if (command.startsWith("pardon ")) {
            try {
                Collection<NameAndId> targets = GameProfileArgument.getGameProfiles(context, "targets");

                for (var target : targets) {
                    SyncActions.bannedPlayerRemove(new PlayerRef(target.id(), target.name()));
                }
            } catch (Exception e) {
                event.setCanceled(true);
                Log.error("Error handling pardon command: " + e.getMessage());
            }
        }
    }

}
