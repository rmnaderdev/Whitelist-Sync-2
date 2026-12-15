package net.rmnad.core.services;

import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.models.BannedPlayer;
import net.rmnad.core.models.WhitelistedPlayer;
import net.rmnad.core.testutil.FakeServerControl;
import net.rmnad.core.testutil.ServerFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Write-path and schema tests against a real sqlite database in a temp dir —
 * the soft-delete semantics (removals are rows with flag 0, not DELETEs) are
 * the load-bearing detail of the whole sync: they are how other servers
 * learn that a player was removed.
 */
class SqLiteServiceTest {

    private static final UUID UUID_NOTCH = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @TempDir
    File tempDir;

    private SqLiteService service;
    private boolean prevSyncOp;
    private boolean prevSyncBans;
    private boolean prevSyncIps;
    private String prevDbPath;

    @BeforeEach
    void setUp() {
        prevSyncOp = WhitelistSyncCore.CONFIG.syncOpList;
        prevSyncBans = WhitelistSyncCore.CONFIG.syncBannedPlayers;
        prevSyncIps = WhitelistSyncCore.CONFIG.syncBannedIps;
        prevDbPath = WhitelistSyncCore.CONFIG.sqliteDatabasePath;

        WhitelistSyncCore.CONFIG.syncOpList = true;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = true;
        WhitelistSyncCore.CONFIG.syncBannedIps = true;
        WhitelistSyncCore.CONFIG.sqliteDatabasePath =
                new File(tempDir, "test.db").getAbsolutePath();

        service = new SqLiteService(new FakeServerControl());
        assertTrue(service.initializeDatabase(), "database init must succeed");
    }

    @AfterEach
    void tearDown() {
        service.close();
        WhitelistSyncCore.CONFIG.syncOpList = prevSyncOp;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = prevSyncBans;
        WhitelistSyncCore.CONFIG.syncBannedIps = prevSyncIps;
        WhitelistSyncCore.CONFIG.sqliteDatabasePath = prevDbPath;
        ServerFiles.clearAll();
    }

    // ---------- schema ----------

    @Test
    void initializeCreatesAllTablesWhenFlagsEnabled() throws Exception {
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String table : new String[] {"whitelist", "op", "bannedPlayers", "bannedIps"}) {
                try (ResultSet rs = stmt.executeQuery(
                        "SELECT name FROM sqlite_master WHERE type='table' AND name='" + table + "'")) {
                    assertTrue(rs.next(), "table " + table + " must exist");
                }
            }
        }
    }

    @Test
    void initializeSkipsOpAndBanTablesWhenFlagsDisabled() throws Exception {
        WhitelistSyncCore.CONFIG.syncOpList = false;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = false;
        WhitelistSyncCore.CONFIG.syncBannedIps = false;

        File dbFile = new File(tempDir, "minimal.db");
        WhitelistSyncCore.CONFIG.sqliteDatabasePath = dbFile.getAbsolutePath();
        SqLiteService minimal = new SqLiteService(new FakeServerControl());
        try {
            assertTrue(minimal.initializeDatabase());
            try (Connection conn = minimal.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(
                         "SELECT name FROM sqlite_master WHERE type='table'")) {
                ArrayList<String> tables = new ArrayList<>();
                while (rs.next()) tables.add(rs.getString(1));
                assertTrue(tables.contains("whitelist"));
                assertFalse(tables.contains("op"), "op table must not be created when syncOpList is off");
                assertFalse(tables.contains("bannedPlayers"));
                assertFalse(tables.contains("bannedIps"));
            }
        } finally {
            minimal.close();
        }
    }

    // ---------- whitelist write path ----------

    @Test
    void addedWhitelistPlayerIsReadableFromDatabase() {
        assertTrue(service.addWhitelistPlayer(UUID_NOTCH, "Notch"));

        ArrayList<WhitelistedPlayer> players = service.getWhitelistedPlayersFromDatabase();
        assertEquals(1, players.size());
        assertEquals(UUID_NOTCH.toString(), players.get(0).getUuid());
        assertEquals("Notch", players.get(0).getName());
    }

    @Test
    void removeWhitelistPlayerSoftDeletesRatherThanDeleting() throws Exception {
        service.addWhitelistPlayer(UUID_NOTCH, "Notch");
        assertTrue(service.removeWhitelistPlayer(UUID_NOTCH, "Notch"));

        // Not visible in the whitelisted=1 view anymore...
        assertTrue(service.getWhitelistedPlayersFromDatabase().isEmpty());

        // ...but the row must still exist with flag 0 — a hard DELETE would
        // make removals invisible to other servers polling the same database.
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT whitelisted FROM whitelist WHERE uuid='" + UUID_NOTCH + "'")) {
            assertTrue(rs.next(), "row must survive as a tombstone");
            assertEquals(0, rs.getInt("whitelisted"));
        }
    }

    // ---------- op write path ----------

    @Test
    void opRoundtripAndTombstone() {
        assertTrue(service.addOppedPlayer(UUID_NOTCH, "Notch"));
        assertEquals(1, service.getOppedPlayersFromDatabase().size());

        assertTrue(service.removeOppedPlayer(UUID_NOTCH, "Notch"));
        assertTrue(service.getOppedPlayersFromDatabase().isEmpty());
    }

    @Test
    void opWritesAreRejectedWhenFlagDisabled() {
        WhitelistSyncCore.CONFIG.syncOpList = false;

        assertFalse(service.addOppedPlayer(UUID_NOTCH, "Notch"));
        assertFalse(service.removeOppedPlayer(UUID_NOTCH, "Notch"));
    }

    // ---------- banned players write path ----------

    @Test
    void bannedPlayerRoundtripKeepsReason() {
        assertTrue(service.addBannedPlayer(UUID_NOTCH, "Notch", "griefing"));

        ArrayList<BannedPlayer> bans = service.getBannedPlayersFromDatabase();
        assertEquals(1, bans.size());
        assertEquals("griefing", bans.get(0).getReason());
    }

    @Test
    void bannedPlayerWritesAreRejectedWhenFlagDisabled() {
        WhitelistSyncCore.CONFIG.syncBannedPlayers = false;

        assertFalse(service.addBannedPlayer(UUID_NOTCH, "Notch", "griefing"));
        assertFalse(service.removeBannedPlayer(UUID_NOTCH, "Notch"));
    }

    // ---------- banned ips write path ----------

    @Test
    void bannedIpRoundtrip() {
        assertTrue(service.addBannedIp("192.168.0.1", "botnet"));
        assertEquals(1, service.getBannedIpsFromDatabase().size());
        assertEquals("192.168.0.1", service.getBannedIpsFromDatabase().get(0));

        assertTrue(service.removeBannedIp("192.168.0.1"));
        assertTrue(service.getBannedIpsFromDatabase().isEmpty());
    }

    @Test
    void bannedIpWritesAreRejectedWhenFlagDisabled() {
        WhitelistSyncCore.CONFIG.syncBannedIps = false;

        assertFalse(service.addBannedIp("192.168.0.1", "botnet"));
        assertFalse(service.removeBannedIp("192.168.0.1"));
    }
}
