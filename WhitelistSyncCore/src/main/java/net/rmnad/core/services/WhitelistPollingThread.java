package net.rmnad.core.services;

import net.rmnad.core.Log;
import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;

public class WhitelistPollingThread extends Thread {

    private final BaseService service;
    private final boolean errorOnSetup;
    private final IServerControl serverControl;

    public WhitelistPollingThread(
            BaseService service,
            boolean errorOnSetup,
            IServerControl serverControl) {

        this.setName("WhitelistPollingThread");
        this.setDaemon(true);
        this.service = service;
        this.errorOnSetup = errorOnSetup;
        this.serverControl = serverControl;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(1000);
        } catch (InterruptedException ignored) {
            Log.debug("WhitelistPollingThread interrupted. Exiting.");
            return;
        }

        Log.info(LogMessages.SYNC_THREAD_STARTING);

        if (this.errorOnSetup) {
            Log.error(LogMessages.ERROR_INITIALIZING_WHITELIST_SYNC_DATABASE);
            return;
        }

        while (true) {
            try {
                // A pull compares the database with the server's list files, so let the
                // changes from the previous one land first.
                if (!serverControl.hasPendingChanges()) {
                    pullDatabaseToLocal();
                }
            } catch (Exception e) {
                Log.error(LogMessages.ERROR_WHITELIST_SYNC_THREAD, e);
            }

            try {
                Thread.sleep(WhitelistSyncCore.CONFIG.syncTimer * 1000L);
            } catch (InterruptedException ignored) {
                Log.debug("WhitelistPollingThread interrupted. Exiting.");
                return;
            }
        }
    }

    private void pullDatabaseToLocal() {
        service.pullDatabaseWhitelistToLocal();

        if (WhitelistSyncCore.CONFIG.syncOpList) {
            service.pullDatabaseOpsToLocal();
        }

        if (WhitelistSyncCore.CONFIG.syncBannedPlayers) {
            service.pullDatabaseBannedPlayersToLocal();
        }

        if (WhitelistSyncCore.CONFIG.syncBannedIps) {
            service.pullDatabaseBannedIpsToLocal();
        }
    }
}
