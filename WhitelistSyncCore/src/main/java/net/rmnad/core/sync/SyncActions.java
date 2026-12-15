package net.rmnad.core.sync;

import net.rmnad.core.Log;
import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.services.BaseService;

/**
 * Central push-direction actions (local server -> database). Platform modules
 * call these from their vanilla command intercepts instead of touching
 * {@link WhitelistSyncCore#whitelistService} directly, so feature-flag checks
 * and logging live in exactly one place.
 */
public final class SyncActions {

    private SyncActions() {}

    private static BaseService service() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) {
            Log.error("Whitelist service is not initialized, cannot record change.");
        }
        return service;
    }

    public static void whitelistAdd(PlayerRef player) {
        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being added to the whitelist.");
            service.addWhitelistPlayer(player.getUuid(), player.getName());
        } catch (Exception e) {
            Log.error("Error handling whitelist add command: " + e.getMessage());
        }
    }

    public static void whitelistRemove(PlayerRef player) {
        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being removed from the whitelist.");
            service.removeWhitelistPlayer(player.getUuid(), player.getName());
        } catch (Exception e) {
            Log.error("Error handling whitelist remove command: " + e.getMessage());
        }
    }

    public static void opAdd(PlayerRef player) {
        if (!WhitelistSyncCore.CONFIG.syncOpList) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being opped.");
            service.addOppedPlayer(player.getUuid(), player.getName());
        } catch (Exception e) {
            Log.error("Error handling op command: " + e.getMessage());
        }
    }

    public static void opRemove(PlayerRef player) {
        if (!WhitelistSyncCore.CONFIG.syncOpList) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being deopped.");
            service.removeOppedPlayer(player.getUuid(), player.getName());
        } catch (Exception e) {
            Log.error("Error handling deop command: " + e.getMessage());
        }
    }

    public static void bannedPlayerAdd(PlayerRef player, String reason) {
        if (!WhitelistSyncCore.isBannedPlayerSyncEnabled()) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being banned. Reason: " + (reason != null ? reason : "No reason provided."));
            service.addBannedPlayer(player.getUuid(), player.getName(), reason);
        } catch (Exception e) {
            Log.error("Error handling ban command: " + e.getMessage());
        }
    }

    public static void bannedPlayerRemove(PlayerRef player) {
        if (!WhitelistSyncCore.isBannedPlayerSyncEnabled()) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] Player " + player.getName() + " is being unbanned.");
            service.removeBannedPlayer(player.getUuid(), player.getName());
        } catch (Exception e) {
            Log.error("Error handling pardon command: " + e.getMessage());
        }
    }

    public static void bannedIpAdd(String ip, String reason) {
        if (!WhitelistSyncCore.isBannedIpSyncEnabled()) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] IP " + ip + " is being banned.");
            service.addBannedIp(ip, reason);
        } catch (Exception e) {
            Log.error("Error handling ban-ip command: " + e.getMessage());
        }
    }

    public static void bannedIpRemove(String ip) {
        if (!WhitelistSyncCore.isBannedIpSyncEnabled()) return;

        BaseService service = service();
        if (service == null) return;

        try {
            Log.debug("[Intercept] IP " + ip + " is being unbanned.");
            service.removeBannedIp(ip);
        } catch (Exception e) {
            Log.error("Error handling pardon-ip command: " + e.getMessage());
        }
    }
}
