package net.rmnad.whitelistsyncplugin;

import net.kyori.adventure.text.Component;
import net.rmnad.core.Log;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;
import net.rmnad.core.services.VersionChecker;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.ban.ProfileBanList;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.profile.PlayerProfile;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

public class PaperServerControl implements IServerControl {

    private final Plugin plugin;

    public PaperServerControl(Plugin plugin) {
        this.plugin = plugin;
    }

    // The Bukkit API is not thread-safe, while the core calls these methods from
    // its polling/socket threads. Marshal every mutation onto the main thread
    // and block until applied, so the service sees the same synchronous
    // behavior as on the mod loaders.
    private void runOnMainThread(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
            return;
        }
        try {
            Bukkit.getScheduler().callSyncMethod(plugin, () -> {
                task.run();
                return null;
            }).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Log.error("Interrupted while applying change on the server thread", e);
        } catch (ExecutionException e) {
            Log.error("Error applying change on the server thread", e);
        }
    }

    private ProfileBanList profileBanList() {
        return Bukkit.getBanList(BanList.Type.PROFILE);
    }

    // getOfflinePlayer(uuid) has no name for a player this server has never
    // seen, which would write a nameless whitelist/ops entry. Use the name
    // lookup instead when it resolves to the same uuid. Called before
    // marshalling to the main thread: the name lookup can block on a Mojang request.
    @SuppressWarnings("deprecation")
    private static OfflinePlayer resolvePlayer(UUID uuid, String name) {
        OfflinePlayer byUuid = Bukkit.getOfflinePlayer(uuid);
        if (byUuid.getName() != null || name == null) return byUuid;
        OfflinePlayer byName = Bukkit.getOfflinePlayer(name);
        return uuid.equals(byName.getUniqueId()) ? byName : byUuid;
    }

    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        OfflinePlayer player = resolvePlayer(uuid, name);
        runOnMainThread(() -> player.setWhitelisted(true));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        runOnMainThread(() -> Bukkit.getOfflinePlayer(uuid).setWhitelisted(false));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        OfflinePlayer player = resolvePlayer(uuid, name);
        runOnMainThread(() -> player.setOp(true));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        runOnMainThread(() -> Bukkit.getOfflinePlayer(uuid).setOp(false));
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        runOnMainThread(() -> {
            // Profile bans store uuid + name, unlike the legacy name ban.
            // (Instant) null disambiguates the Instant/Duration overloads.
            profileBanList().addBan(Bukkit.createPlayerProfile(uuid, name), reason, (Instant) null, "WhitelistSync2");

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
        runOnMainThread(() -> profileBanList().pardon(Bukkit.createPlayerProfile(uuid, name)));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        runOnMainThread(() -> {
            Bukkit.getBanList(BanList.Type.IP).addBan(ip, reason, null, "WhitelistSync2");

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
        runOnMainThread(() -> Bukkit.getBanList(BanList.Type.IP).pardon(ip));
    }

    @Override
    public void checkWhitelistEnabled() {
        runOnMainThread(() -> {
            if (!Bukkit.getServer().hasWhitelist()) {
                Log.info(LogMessages.WARN_WHITELIST_NOT_ENABLED);
                Bukkit.getServer().setWhitelist(true);
            }
        });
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
