package net.rmnad.whitelistsyncplugin;

import com.google.common.net.InetAddresses;
import io.papermc.paper.ban.BanListType;
import net.kyori.adventure.text.Component;
import net.rmnad.core.Log;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;
import net.rmnad.core.services.VersionChecker;
import net.rmnad.core.sync.MainThreadChanges;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.ban.IpBanList;
import org.bukkit.ban.ProfileBanList;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.time.Instant;
import java.util.UUID;

public class PaperServerControl implements IServerControl {

    private final Plugin plugin;
    // The Bukkit API is not thread-safe, so changes must run on the main thread.
    private final MainThreadChanges mainThread = new MainThreadChanges();

    public PaperServerControl(Plugin plugin) {
        this.plugin = plugin;
        // Bukkit stops this task when the plugin is disabled.
        Bukkit.getScheduler().runTaskTimer(plugin, mainThread::applyPending, 1L, 1L);
    }

    private ProfileBanList profileBanList() {
        return Bukkit.getBanList(BanListType.PROFILE);
    }

    private IpBanList ipBanList() {
        return Bukkit.getBanList(BanListType.IP);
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
            // Profile bans store uuid + name, unlike the legacy name ban.
            // (Instant) null disambiguates the Instant/Duration overloads.
            profileBanList().addBan(Bukkit.createProfile(uuid, name), reason, (Instant) null, "WhitelistSync2");

            // If the player is online, kick them
            Player onlinePlayer = Bukkit.getPlayer(uuid);
            if (onlinePlayer != null) {
                onlinePlayer.kick(Component.text("You are banned from this server."
                        + (reason != null && !reason.isEmpty() ? " Reason: " + reason : "")));
            }
        });
    }

    @Override
    public void removeBannedPlayer(UUID uuid, String name) {
        mainThread.apply("ban:" + uuid, () -> profileBanList().pardon(Bukkit.createProfile(uuid, name)));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        mainThread.apply("ban-ip:" + ip, () -> {
            // InetAddresses.forString parses without a DNS lookup; the typed
            // IpBanList keys on InetAddress rather than String.
            ipBanList().addBan(InetAddresses.forString(ip), reason, (Instant) null, "WhitelistSync2");

            // If any online player connects from this IP, kick them
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.getAddress() != null
                        && ip.equals(onlinePlayer.getAddress().getAddress().getHostAddress())) {
                    onlinePlayer.kick(Component.text("Your IP is banned from this server."));
                }
            }
        });
    }

    @Override
    public void removeBannedIp(String ip) {
        mainThread.apply("ban-ip:" + ip, () -> ipBanList().pardon(InetAddresses.forString(ip)));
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
                    plugin.getPluginMeta().getVersion(), minecraftVersion);
        } catch (Exception ignore) {}
    }
}
