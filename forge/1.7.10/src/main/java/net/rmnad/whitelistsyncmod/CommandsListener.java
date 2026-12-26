package net.rmnad.whitelistsyncmod;

import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.server.CommandBanIp;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraftforge.event.CommandEvent;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.sync.SyncActions;

import java.util.function.Consumer;

/**
 * Records the changes vanilla commands make into the sync database. The event fires for
 * players, console and RCON, after the permission check and just before the command runs,
 * so the argument checks here copy the ones in the vanilla commands.
 */
public class CommandsListener {

    // Lowest priority: skips commands that another mod cancelled.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCommand(CommandEvent event) {
        String[] args = event.parameters;
        ServerConfigurationManager playerList = MinecraftServer.getServer().getConfigurationManager();

        switch (event.command.getCommandName()) {
            case "whitelist":
                if (args.length < 2) return;
                if (args[0].equals("add")) {
                    record(findProfile(args[1]), SyncActions::whitelistAdd);
                } else if (args[0].equals("remove")) {
                    // func_152599_k: whitelist, func_152706_a: find by name
                    record(playerList.func_152599_k().func_152706_a(args[1]), SyncActions::whitelistRemove);
                }
                break;
            case "op":
                if (args.length == 1) record(findProfile(args[0]), SyncActions::opAdd);
                break;
            case "deop":
                // func_152603_m: ops, func_152700_a: find by name
                if (args.length == 1) record(playerList.func_152603_m().func_152700_a(args[0]), SyncActions::opRemove);
                break;
            case "ban":
                if (args.length >= 1) {
                    record(findProfile(args[0]), player -> SyncActions.bannedPlayerAdd(player, reason(event.sender, args)));
                }
                break;
            case "pardon":
                // func_152608_h: banned players, func_152703_a: find by name
                if (args.length == 1) record(playerList.func_152608_h().func_152703_a(args[0]), SyncActions::bannedPlayerRemove);
                break;
            case "ban-ip":
                if (args.length >= 1) {
                    String ip = resolveIp(playerList, args[0]);
                    if (ip != null) SyncActions.bannedIpAdd(ip, reason(event.sender, args));
                }
                break;
            case "pardon-ip":
                if (args.length == 1 && isIp(args[0])) SyncActions.bannedIpRemove(args[0]);
                break;
            default:
                break;
        }
    }

    // The profile is null when the name is unknown, in which case the command fails too.
    private static void record(GameProfile profile, Consumer<PlayerRef> action) {
        if (profile != null) {
            action.accept(new PlayerRef(profile.getId(), profile.getName()));
        }
    }

    // Looks a name up the way the vanilla commands do: known players first, then Mojang.
    private static GameProfile findProfile(String name) {
        // func_152358_ax: profile cache, func_152655_a: find by name
        return name.isEmpty() ? null : MinecraftServer.getServer().func_152358_ax().func_152655_a(name);
    }

    // /ban-ip accepts either an IP or an online player's name.
    private static String resolveIp(ServerConfigurationManager playerList, String target) {
        if (isIp(target)) {
            return target;
        }
        // func_152612_a: find online player by name
        EntityPlayerMP player = playerList.func_152612_a(target);
        return player == null ? null : player.getPlayerIP();
    }

    private static boolean isIp(String text) {
        // field_147211_a: the IP pattern the vanilla commands use
        return CommandBanIp.field_147211_a.matcher(text).matches();
    }

    private static String reason(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            return null;
        }
        // func_147178_a: join the arguments from an index, replacing selectors such as @p
        return CommandBase.func_147178_a(sender, args, 1).getUnformattedText();
    }
}
