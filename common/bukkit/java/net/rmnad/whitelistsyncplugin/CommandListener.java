package net.rmnad.whitelistsyncplugin;

import com.google.common.net.InetAddresses;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.sync.SyncActions;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.RemoteServerCommandEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Locale;

/**
 * Observes vanilla commands (player, console and RCON) and records the changes they
 * make into the sync database — the Bukkit equivalent of the loader modules'
 * command intercepts. Events are only observed, never cancelled.
 */
public class CommandListener implements Listener {

    // MONITOR + ignoreCancelled: run last and skip when another plugin vetoed
    // the command, since it then never actually executes.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        handle(event.getMessage(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onServerCommand(ServerCommandEvent event) {
        handle("/" + event.getCommand(), null);
    }

    // RCON commands need their own handler: RemoteServerCommandEvent extends
    // ServerCommandEvent but has a separate HandlerList, so the listener above
    // never receives them.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRemoteCommand(RemoteServerCommandEvent event) {
        handle("/" + event.getCommand(), null);
    }

    // The intercepted commands are op-only in vanilla, but permission plugins
    // like LuckPerms commonly hand the command permission nodes to mods/admins
    // without making them server ops. A player who can execute /ban through a
    // permission but is not op must still be picked up by the sync — and a
    // player with neither must not, since the command itself will reject them.
    // Covers both node families: minecraft.command.* (vanilla commands on
    // modern servers) and bukkit.command.* (CraftBukkit's own command
    // implementations on legacy versions). All of these nodes default to op,
    // so hasPermission alone would suffice — the explicit isOp is belt and
    // braces against permission plugins overriding defaults.
    private boolean canUseCommand(Player player, String command) {
        if (player.isOp()) return true;
        if (player.hasPermission("minecraft.command." + command)) return true;
        String legacy = null;
        switch (command) {
            case "op":        legacy = "bukkit.command.op.give"; break;
            case "deop":      legacy = "bukkit.command.op.take"; break;
            case "ban":       legacy = "bukkit.command.ban.player"; break;
            case "pardon":    legacy = "bukkit.command.unban.player"; break;
            case "ban-ip":    legacy = "bukkit.command.ban.ip"; break;
            case "pardon-ip": legacy = "bukkit.command.unban.ip"; break;
            case "whitelist": legacy = "bukkit.command.whitelist"; break;
            default: break;
        }
        return legacy != null && player.hasPermission(legacy);
    }

    private void handle(String message, Player player) {
        String raw = message.startsWith("/") ? message.substring(1) : message;
        String[] parts = raw.split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return;

        // strip namespace prefix ("minecraft:ban", "bukkit:ban", "spigot:ban")
        String command = parts[0];
        int namespace = command.indexOf(':');
        if (namespace >= 0) command = command.substring(namespace + 1);
        command = command.toLowerCase(Locale.ROOT);

        // player == null means console or RCON — always allowed.
        if (player != null && !canUseCommand(player, command)) return;

        switch (command) {
            case "whitelist":
                if (parts.length >= 3 && "add".equalsIgnoreCase(parts[1])) {
                    SyncActions.whitelistAdd(resolvePlayer(parts[2]));
                } else if (parts.length >= 3 && "remove".equalsIgnoreCase(parts[1])) {
                    SyncActions.whitelistRemove(resolvePlayer(parts[2]));
                }
                break;
            case "op":
                if (parts.length >= 2) SyncActions.opAdd(resolvePlayer(parts[1]));
                break;
            case "deop":
                if (parts.length >= 2) SyncActions.opRemove(resolvePlayer(parts[1]));
                break;
            case "ban":
                if (parts.length >= 2) SyncActions.bannedPlayerAdd(resolvePlayer(parts[1]), joinReason(parts, 2));
                break;
            case "pardon":
                if (parts.length >= 2) SyncActions.bannedPlayerRemove(resolvePlayer(parts[1]));
                break;
            case "ban-ip":
                if (parts.length >= 2) {
                    String ip = resolveIp(parts[1]);
                    if (ip != null) SyncActions.bannedIpAdd(ip, joinReason(parts, 2));
                }
                break;
            case "pardon-ip":
                if (parts.length >= 2) SyncActions.bannedIpRemove(parts[1]);
                break;
            default:
                break;
        }
    }

    // Resolves a name to (uuid, name) the same way the vanilla command does.
    private PlayerRef resolvePlayer(String name) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(name);
        return new PlayerRef(player.getUniqueId(), name);
    }

    // /ban-ip accepts either a literal IP or an online player's name.
    private String resolveIp(String target) {
        if (InetAddresses.isInetAddress(target)) {
            return target;
        }
        Player online = Bukkit.getPlayer(target);
        if (online != null && online.getAddress() != null) {
            return online.getAddress().getAddress().getHostAddress();
        }
        return null;
    }

    private String joinReason(String[] parts, int from) {
        if (parts.length <= from) return null;
        StringBuilder reason = new StringBuilder(parts[from]);
        for (int i = from + 1; i < parts.length; i++) {
            reason.append(' ').append(parts[i]);
        }
        return reason.toString();
    }
}
