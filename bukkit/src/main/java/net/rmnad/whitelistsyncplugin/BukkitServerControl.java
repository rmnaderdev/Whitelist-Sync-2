package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.Log;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;
import net.rmnad.core.services.VersionChecker;
import net.rmnad.core.sync.MainThreadChanges;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

public class BukkitServerControl implements IServerControl {

    private final Plugin plugin;
    // The Bukkit API is not thread-safe, so changes must run on the main thread.
    private final MainThreadChanges mainThread = new MainThreadChanges();

    public BukkitServerControl(Plugin plugin) {
        this.plugin = plugin;
        // Bukkit stops this task when the plugin is disabled.
        Bukkit.getScheduler().runTaskTimer(plugin, mainThread::applyPending, 1L, 1L);
    }

    // Players are resolved before queueing, on the core's background thread, because
    // that can block (see OfflinePlayerResolver).
    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        OfflinePlayer player = OfflinePlayerResolver.resolve(uuid, name);
        mainThread.apply("whitelist:" + uuid, () -> player.setWhitelisted(true));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        OfflinePlayer player = OfflinePlayerResolver.resolve(uuid, name);
        mainThread.apply("whitelist:" + uuid, () -> player.setWhitelisted(false));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        OfflinePlayer player = OfflinePlayerResolver.resolve(uuid, name);
        mainThread.apply("op:" + uuid, () -> player.setOp(true));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        OfflinePlayer player = OfflinePlayerResolver.resolve(uuid, name);
        mainThread.apply("op:" + uuid, () -> player.setOp(false));
    }

    @Override
    public void restoreOpPlayerName(UUID uuid, String name) {
        OfflinePlayer player = OfflinePlayerResolver.resolve(uuid, name);
        mainThread.apply("op:" + uuid, () -> {
            // Bukkit ignores setOp(true) for a player who is already opped.
            player.setOp(false);
            player.setOp(true);
        });
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        mainThread.apply("ban:" + uuid, () -> {
            // Legacy name bans are the only player-ban API present on every
            // version this universal jar targets (1.7.10+). Deprecated on modern
            // servers but still functional — the paper module uses the modern
            // profile ban API instead. Uses the synced name directly, so the
            // ban entry never suffers the null-name problem of uuid-only
            // offline players.
            if (name == null || name.isEmpty()) {
                Log.warning("Cannot apply ban for " + uuid + " without a player name.");
                return;
            }
            Bukkit.getBanList(BanList.Type.NAME).addBan(name, reason, null, "WhitelistSync2");

            // If the player is online, kick them
            Player onlinePlayer = Bukkit.getPlayer(uuid);
            if (onlinePlayer != null) {
                onlinePlayer.kickPlayer("You are banned from this server."
                        + (reason != null && !reason.isEmpty() ? " Reason: " + reason : ""));
            }
        });
    }

    @Override
    public void removeBannedPlayer(UUID uuid, String name) {
        mainThread.apply("ban:" + uuid, () -> {
            if (name == null || name.isEmpty()) {
                Log.warning("Cannot remove ban for " + uuid + " without a player name.");
                return;
            }
            Bukkit.getBanList(BanList.Type.NAME).pardon(name);
        });
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        mainThread.apply("ban-ip:" + ip, () -> {
            Bukkit.getBanList(BanList.Type.IP).addBan(ip, reason, null, "WhitelistSync2");

            // If any online player connects from this IP, kick them
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.getAddress() != null
                        && ip.equals(onlinePlayer.getAddress().getAddress().getHostAddress())) {
                    onlinePlayer.kickPlayer("Your IP is banned from this server.");
                }
            }
        });
    }

    @Override
    public void removeBannedIp(String ip) {
        mainThread.apply("ban-ip:" + ip, () -> Bukkit.getBanList(BanList.Type.IP).pardon(ip));
    }

    @Override
    public void checkWhitelistEnabled() {
        mainThread.apply("whitelist-enabled", () -> {
            if (!Bukkit.getServer().hasWhitelist()) {
                Log.info(LogMessages.WARN_WHITELIST_NOT_ENABLED);
                Bukkit.getServer().setWhitelist(true);
            }
        });
    }

    @Override
    public boolean hasPendingChanges() {
        return mainThread.hasPending();
    }

    @Override
    public void versionCheck() {
        try {
            // If this fails, let the server continue to start up.
            // getBukkitVersion() looks like "1.21.8-R0.1-SNAPSHOT" — keep the MC part.
            String minecraftVersion = Bukkit.getBukkitVersion().split("-")[0];
            new VersionChecker().checkVersion(
                    plugin.getDescription().getVersion(), minecraftVersion);
        } catch (Exception ignore) {}
    }
}
