package net.rmnad.core.sync;

import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.logging.CommandMessages;
import net.rmnad.core.services.BaseService;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of the /wl sync|push|restart commands, shared by every
 * platform. Each method returns a {@link Result} carrying the user-facing
 * message plus a success flag, so platforms only wire these up to their
 * command framework (reply vs. throw).
 */
public final class SyncCommands {

    private SyncCommands() {}

    public static final class Result {
        private final boolean success;
        private final String message;

        public Result(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }

    private static Result of(boolean success, String okMessage, String errorMessage) {
        return new Result(success, success ? okMessage : errorMessage);
    }

    private static Result notReady() {
        return new Result(false, CommandMessages.SERVICE_NOT_READY);
    }

    public static Result syncWhitelist() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pullDatabaseWhitelistToLocal(), CommandMessages.SYNC_WHITELIST_OK, CommandMessages.SYNC_DB_ERROR);
    }

    public static Result syncOps() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pullDatabaseOpsToLocal(), CommandMessages.SYNC_OPS_OK, CommandMessages.SYNC_DB_ERROR);
    }

    public static Result syncBannedPlayers() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pullDatabaseBannedPlayersToLocal(), CommandMessages.SYNC_BANNED_PLAYERS_OK, CommandMessages.SYNC_DB_ERROR);
    }

    public static Result syncBannedIps() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pullDatabaseBannedIpsToLocal(), CommandMessages.SYNC_BANNED_IPS_OK, CommandMessages.SYNC_DB_ERROR);
    }

    public static Result pushWhitelist() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pushLocalWhitelistToDatabase(), CommandMessages.PUSH_WHITELIST_OK, CommandMessages.PUSH_DB_ERROR);
    }

    public static Result pushOps() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pushLocalOpsToDatabase(), CommandMessages.PUSH_OPS_OK, CommandMessages.PUSH_DB_ERROR);
    }

    public static Result pushBannedPlayers() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pushLocalBannedPlayersToDatabase(), CommandMessages.PUSH_BANNED_PLAYERS_OK, CommandMessages.PUSH_DB_ERROR);
    }

    public static Result pushBannedIps() {
        BaseService service = WhitelistSyncCore.whitelistService;
        if (service == null) return notReady();
        return of(service.pushLocalBannedIpsToDatabase(), CommandMessages.PUSH_BANNED_IPS_OK, CommandMessages.PUSH_DB_ERROR);
    }

    // sync all lists that are enabled in the config
    public static List<Result> syncAll() {
        List<Result> results = new ArrayList<>();
        results.add(syncWhitelist());
        if (WhitelistSyncCore.CONFIG.syncOpList) results.add(syncOps());
        if (WhitelistSyncCore.isBannedPlayerSyncEnabled()) results.add(syncBannedPlayers());
        if (WhitelistSyncCore.isBannedIpSyncEnabled()) results.add(syncBannedIps());
        return results;
    }

    // push all lists that are enabled in the config
    public static List<Result> pushAll() {
        List<Result> results = new ArrayList<>();
        results.add(pushWhitelist());
        if (WhitelistSyncCore.CONFIG.syncOpList) results.add(pushOps());
        if (WhitelistSyncCore.isBannedPlayerSyncEnabled()) results.add(pushBannedPlayers());
        if (WhitelistSyncCore.isBannedIpSyncEnabled()) results.add(pushBannedIps());
        return results;
    }

    public static void restart() {
        WhitelistSyncCore.RestartSyncThread();
    }
}
