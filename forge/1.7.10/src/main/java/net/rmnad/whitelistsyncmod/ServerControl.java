package net.rmnad.whitelistsyncmod;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.IPBanEntry;
import net.minecraft.server.management.ServerConfigurationManager;
import net.minecraft.server.management.UserListBansEntry;
import net.rmnad.core.Log;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;
import net.rmnad.core.services.VersionChecker;
import net.rmnad.core.sync.MainThreadChanges;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Applies changes from the database to the server. Many 1.7.10 methods have no readable
 * name in the mappings, so each func_* call says what it does.
 */
public class ServerControl implements IServerControl {

    private final MinecraftServer server;
    // The player lists are plain HashMaps, so only the server thread may change them, and
    // Forge 1.7.10 has no scheduler for that. This class is created from the server started
    // event, which runs on the server thread.
    private final MainThreadChanges changes = new MainThreadChanges();

    public ServerControl(MinecraftServer server) {
        this.server = server;
    }

    /** Call once per tick on the server thread. */
    void onServerTick() {
        changes.applyPending();
    }

    private ServerConfigurationManager playerList() {
        return server.getConfigurationManager();
    }

    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        // func_152601_d: add to whitelist
        changes.apply("whitelist:" + uuid, () -> playerList().func_152601_d(new GameProfile(uuid, name)));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        // func_152597_c: remove from whitelist
        changes.apply("whitelist:" + uuid, () -> playerList().func_152597_c(new GameProfile(uuid, name)));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        // func_152605_a: op
        changes.apply("op:" + uuid, () -> playerList().func_152605_a(new GameProfile(uuid, name)));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        // func_152610_b: deop
        changes.apply("op:" + uuid, () -> playerList().func_152610_b(new GameProfile(uuid, name)));
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        changes.apply("ban:" + uuid, () -> {
            // func_152608_h: banned players, func_152687_a: add entry
            playerList().func_152608_h().func_152687_a(
                    new UserListBansEntry(new GameProfile(uuid, name), null, null, null, reason));

            // If the player is online, kick them
            for (EntityPlayerMP player : copyOf(playerList().playerEntityList)) {
                if (uuid.equals(player.getUniqueID())) {
                    player.playerNetServerHandler.kickPlayerFromServer("You are banned from this server.");
                }
            }
        });
    }

    @Override
    public void removeBannedPlayer(UUID uuid, String name) {
        // func_152608_h: banned players, func_152684_c: remove entry
        changes.apply("ban:" + uuid, () -> playerList().func_152608_h().func_152684_c(new GameProfile(uuid, name)));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        changes.apply("ban-ip:" + ip, () -> {
            // func_152687_a: add entry
            playerList().getBannedIPs().func_152687_a(new IPBanEntry(ip, null, null, null, reason));

            // Kick online players connected from this IP
            for (EntityPlayerMP player : copyOf(playerList().getPlayerList(ip))) {
                player.playerNetServerHandler.kickPlayerFromServer("You have been IP banned.");
            }
        });
    }

    @Override
    public void removeBannedIp(String ip) {
        // func_152684_c: remove entry
        changes.apply("ban-ip:" + ip, () -> playerList().getBannedIPs().func_152684_c(ip));
    }

    // Kicking a player removes them from the server's list, so loop over a copy.
    // The game's lists are untyped in 1.7.10.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<EntityPlayerMP> copyOf(List players) {
        return new ArrayList<EntityPlayerMP>(players);
    }

    @Override
    public void checkWhitelistEnabled() {
        changes.apply("whitelist-enabled", () -> {
            if (!playerList().isWhiteListEnabled()) {
                Log.info(LogMessages.WARN_WHITELIST_NOT_ENABLED);
                playerList().setWhiteListEnabled(true);
            }
        });
    }

    @Override
    public boolean hasPendingChanges() {
        return changes.hasPending();
    }

    @Override
    public void versionCheck() {
        try {
            // If this fails, let the server continue to start up.
            new VersionChecker().checkVersion(Tags.VERSION, server.getMinecraftVersion());
        } catch (Exception ignore) {}
    }
}
