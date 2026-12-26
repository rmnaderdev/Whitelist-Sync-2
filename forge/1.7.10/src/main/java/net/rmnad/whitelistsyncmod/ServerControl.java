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

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Applies changes from the database to the server. Many 1.7.10 methods have no readable
 * name in the mappings, so each func_* call says what it does.
 */
public class ServerControl implements IServerControl {

    private final MinecraftServer server;
    // Created from the server started event, which runs on the server thread.
    private final Thread serverThread = Thread.currentThread();
    private final Queue<Runnable> pendingChanges = new ConcurrentLinkedQueue<>();

    public ServerControl(MinecraftServer server) {
        this.server = server;
    }

    // The player lists are plain HashMaps, so only the server thread may change them, but
    // the core calls in from its sync threads. Forge 1.7.10 has no scheduler for this.
    // Never wait for the change here: the caller can hold the sync service's lock, and the
    // server thread needs that lock when it handles a command.
    private void runOnServerThread(Runnable change) {
        pendingChanges.add(change);
        if (Thread.currentThread() == serverThread) {
            runPendingChanges();
        }
    }

    /** Applies the queued changes in order. Only call this on the server thread. */
    void runPendingChanges() {
        Runnable change;
        while ((change = pendingChanges.poll()) != null) {
            try {
                change.run();
            } catch (RuntimeException e) {
                Log.error("Error applying a synced change to the server", e);
            }
        }
    }

    private ServerConfigurationManager playerList() {
        return server.getConfigurationManager();
    }

    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        // func_152601_d: add to whitelist
        runOnServerThread(() -> playerList().func_152601_d(new GameProfile(uuid, name)));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        // func_152597_c: remove from whitelist
        runOnServerThread(() -> playerList().func_152597_c(new GameProfile(uuid, name)));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        // func_152605_a: op
        runOnServerThread(() -> playerList().func_152605_a(new GameProfile(uuid, name)));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        // func_152610_b: deop
        runOnServerThread(() -> playerList().func_152610_b(new GameProfile(uuid, name)));
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        runOnServerThread(() -> {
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
        runOnServerThread(() -> playerList().func_152608_h().func_152684_c(new GameProfile(uuid, name)));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        runOnServerThread(() -> {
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
        runOnServerThread(() -> playerList().getBannedIPs().func_152684_c(ip));
    }

    // Kicking a player removes them from the server's list, so loop over a copy.
    // The game's lists are untyped in 1.7.10.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<EntityPlayerMP> copyOf(List players) {
        return new ArrayList<EntityPlayerMP>(players);
    }

    @Override
    public void checkWhitelistEnabled() {
        runOnServerThread(() -> {
            if (!playerList().isWhiteListEnabled()) {
                Log.info(LogMessages.WARN_WHITELIST_NOT_ENABLED);
                playerList().setWhiteListEnabled(true);
            }
        });
    }

    @Override
    public void versionCheck() {
        try {
            // If this fails, let the server continue to start up.
            new VersionChecker().checkVersion(Tags.VERSION, server.getMinecraftVersion());
        } catch (Exception ignore) {}
    }
}
