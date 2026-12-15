package net.rmnad.core.sync;

import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.models.PlayerRef;
import net.rmnad.core.services.BaseService;
import net.rmnad.core.testutil.FakeBaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The intercept actions are the write-path of the whole sync: a vanilla
 * command fired on one server must land in the database so the others can
 * pick it up. These tests pin down the feature-flag gates — a regression
 * here silently desynchronizes servers.
 */
class SyncActionsTest {

    private static final UUID UUID_NOTCH = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
    private static final PlayerRef NOTCH = new PlayerRef(UUID_NOTCH, "Notch");

    private FakeBaseService service;
    private BaseService previousService;

    @BeforeEach
    void installFakeService() {
        service = new FakeBaseService();
        previousService = WhitelistSyncCore.whitelistService;
        WhitelistSyncCore.whitelistService = service;

        WhitelistSyncCore.CONFIG.syncOpList = false;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = false;
        WhitelistSyncCore.CONFIG.syncBannedIps = false;
    }

    @AfterEach
    void restoreService() {
        WhitelistSyncCore.whitelistService = previousService;
    }

    @Test
    void whitelistAddIsForwardedToTheService() {
        SyncActions.whitelistAdd(NOTCH);

        FakeBaseService.Call call = service.single("addWhitelistPlayer");
        assertEquals(UUID_NOTCH, call.args[0]);
        assertEquals("Notch", call.args[1]);
    }

    @Test
    void whitelistRemoveIsForwardedToTheService() {
        SyncActions.whitelistRemove(NOTCH);
        assertEquals(1, service.count("removeWhitelistPlayer"));
    }

    @Test
    void opAddIsDroppedWhenOpSyncIsDisabled() {
        SyncActions.opAdd(NOTCH);
        assertEquals(0, service.count("addOppedPlayer"));
    }

    @Test
    void opAddIsForwardedWhenOpSyncIsEnabled() {
        WhitelistSyncCore.CONFIG.syncOpList = true;

        SyncActions.opAdd(NOTCH);
        assertEquals(1, service.count("addOppedPlayer"));
    }

    @Test
    void opRemoveIsDroppedWhenOpSyncIsDisabled() {
        WhitelistSyncCore.CONFIG.syncOpList = false;
        SyncActions.opRemove(NOTCH);
        assertEquals(0, service.count("removeOppedPlayer"));
    }

    @Test
    void bannedPlayerAddIsDroppedWhenBanSyncIsDisabled() {
        SyncActions.bannedPlayerAdd(NOTCH, "griefing");
        assertEquals(0, service.count("addBannedPlayer"));
    }

    @Test
    void bannedPlayerAddIsForwardedWithReasonWhenEnabled() {
        WhitelistSyncCore.CONFIG.syncBannedPlayers = true;

        SyncActions.bannedPlayerAdd(NOTCH, "griefing");

        FakeBaseService.Call call = service.single("addBannedPlayer");
        assertEquals(UUID_NOTCH, call.args[0]);
        assertEquals("griefing", call.args[2]);
    }

    @Test
    void bannedPlayerRemoveIsDroppedWhenBanSyncIsDisabled() {
        SyncActions.bannedPlayerRemove(NOTCH);
        assertEquals(0, service.count("removeBannedPlayer"));
    }

    @Test
    void bannedIpAddIsDroppedWhenIpSyncIsDisabled() {
        SyncActions.bannedIpAdd("192.168.0.1", "botnet");
        assertEquals(0, service.count("addBannedIp"));
    }

    @Test
    void bannedIpAddIsForwardedWhenEnabled() {
        WhitelistSyncCore.CONFIG.syncBannedIps = true;

        SyncActions.bannedIpAdd("192.168.0.1", "botnet");

        FakeBaseService.Call call = service.single("addBannedIp");
        assertEquals("192.168.0.1", call.args[0]);
        assertEquals("botnet", call.args[1]);
    }

    @Test
    void bannedIpRemoveIsForwardedWhenEnabled() {
        WhitelistSyncCore.CONFIG.syncBannedIps = true;

        SyncActions.bannedIpRemove("192.168.0.1");
        assertEquals(1, service.count("removeBannedIp"));
    }

    @Test
    void missingServiceDoesNotThrowIntoTheCommandPipeline() {
        // The intercept runs inside the server's command execution — an
        // exception there would leak into vanilla command handling.
        WhitelistSyncCore.whitelistService = null;

        assertDoesNotThrow(() -> SyncActions.whitelistAdd(NOTCH));
        assertDoesNotThrow(() -> {
            WhitelistSyncCore.CONFIG.syncOpList = true;
            SyncActions.opAdd(NOTCH);
        });
    }
}
