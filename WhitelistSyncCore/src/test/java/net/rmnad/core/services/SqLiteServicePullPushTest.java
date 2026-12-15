package net.rmnad.core.services;

import net.rmnad.core.WhitelistSyncCore;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The pull-merge is the heart of the sync: every poll interval the service
 * diffs the database against the server's local json files and applies only
 * the difference via IServerControl. These tests pin down the four quadrants
 * of that diff (present/absent x flagged/unflagged) plus idempotency — if
 * the diff regresses, servers either miss entries or get spammed with
 * redundant applies on every single poll.
 */
class SqLiteServicePullPushTest {

    private static final String UUID_NOTCH = "069a79f4-44e9-4726-a5be-fca90e38aaf5";
    private static final String JSON_NOTCH =
            "{\"uuid\": \"" + UUID_NOTCH + "\", \"name\": \"Notch\"}";

    @TempDir
    File tempDir;

    private FakeServerControl serverControl;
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

        serverControl = new FakeServerControl();
        service = new SqLiteService(serverControl);
        assertTrue(service.initializeDatabase());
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

    private void insertWhitelistRow(String uuid, String name, int whitelisted) throws Exception {
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("INSERT OR REPLACE INTO whitelist(uuid, name, whitelisted) VALUES ('"
                    + uuid + "', '" + name + "', " + whitelisted + ")");
        }
    }

    private void insertOpRow(String uuid, String name, int isOp) throws Exception {
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("INSERT OR REPLACE INTO op(uuid, name, isOp) VALUES ('"
                    + uuid + "', '" + name + "', " + isOp + ")");
        }
    }

    private void insertBanRow(String uuid, String name, String reason, int banned) throws Exception {
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("INSERT OR REPLACE INTO bannedPlayers(uuid, name, reason, banned) VALUES ('"
                    + uuid + "', '" + name + "', "
                    + (reason == null ? "NULL" : "'" + reason + "'") + ", " + banned + ")");
        }
    }

    private void insertIpRow(String ip, String reason, int banned) throws Exception {
        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("INSERT OR REPLACE INTO bannedIps(ip, reason, banned) VALUES ('"
                    + ip + "', '" + reason + "', " + banned + ")");
        }
    }

    // ---------- pull: whitelist diff quadrants ----------

    @Test
    void pullAppliesDatabaseEntriesMissingLocally() throws Exception {
        insertWhitelistRow(UUID_NOTCH, "Notch", 1);
        ServerFiles.write("whitelist.json", "[]");

        assertTrue(service.pullDatabaseWhitelistToLocal());

        FakeServerControl.Call call = serverControl.single("addWhitelistPlayer");
        assertEquals(UUID.fromString(UUID_NOTCH), call.args[0]);
        assertEquals("Notch", call.args[1]);
    }

    @Test
    void pullIsIdempotentWhenLocalAlreadyMatches() throws Exception {
        insertWhitelistRow(UUID_NOTCH, "Notch", 1);
        ServerFiles.write("whitelist.json", "[" + JSON_NOTCH + "]");

        assertTrue(service.pullDatabaseWhitelistToLocal());

        // The poll loop fires this every sync interval; without the diff the
        // server would re-apply every entry on every single pass.
        assertEquals(0, serverControl.count("addWhitelistPlayer"));
    }

    @Test
    void pullRemovesLocallyPresentEntriesFlaggedOffInDatabase() throws Exception {
        insertWhitelistRow(UUID_NOTCH, "Notch", 0);
        ServerFiles.write("whitelist.json", "[" + JSON_NOTCH + "]");

        assertTrue(service.pullDatabaseWhitelistToLocal());

        FakeServerControl.Call call = serverControl.single("removeWhitelistPlayer");
        assertEquals(UUID.fromString(UUID_NOTCH), call.args[0]);
    }

    @Test
    void pullDoesNothingForEntriesAbsentInBoth() throws Exception {
        insertWhitelistRow(UUID_NOTCH, "Notch", 0);
        ServerFiles.write("whitelist.json", "[]");

        assertTrue(service.pullDatabaseWhitelistToLocal());

        assertEquals(0, serverControl.count("addWhitelistPlayer"));
        assertEquals(0, serverControl.count("removeWhitelistPlayer"));
    }

    // ---------- pull: ops / bans / ips ----------

    @Test
    void pullAppliesOppedPlayersMissingLocally() throws Exception {
        insertOpRow(UUID_NOTCH, "Notch", 1);
        ServerFiles.write("ops.json", "[]");

        assertTrue(service.pullDatabaseOpsToLocal());

        FakeServerControl.Call call = serverControl.single("addOpPlayer");
        assertEquals(UUID.fromString(UUID_NOTCH), call.args[0]);
        assertEquals("Notch", call.args[1]);
    }

    @Test
    void pullAppliesBannedPlayersWithReason() throws Exception {
        insertBanRow(UUID_NOTCH, "Notch", "griefing", 1);
        ServerFiles.write("banned-players.json", "[]");

        assertTrue(service.pullDatabaseBannedPlayersToLocal());

        FakeServerControl.Call call = serverControl.single("addBannedPlayer");
        assertEquals(UUID.fromString(UUID_NOTCH), call.args[0]);
        assertEquals("Notch", call.args[1]);
        assertEquals("griefing", call.args[2]);
    }

    @Test
    void pullUnbansLocallyBannedPlayersFlaggedOff() throws Exception {
        insertBanRow(UUID_NOTCH, "Notch", null, 0);
        ServerFiles.write("banned-players.json", "[{\n"
                + "  \"uuid\": \"" + UUID_NOTCH + "\",\n"
                + "  \"name\": \"Notch\",\n"
                + "  \"created\": \"2026-12-15 10:00:00 +0100\",\n"
                + "  \"source\": \"(Unknown)\",\n"
                + "  \"expires\": \"forever\",\n"
                + "  \"reason\": \"griefing\"\n"
                + "}]");

        assertTrue(service.pullDatabaseBannedPlayersToLocal());

        assertEquals(1, serverControl.count("removeBannedPlayer"));
    }

    @Test
    void pullAppliesBannedIpsWithReason() throws Exception {
        insertIpRow("192.168.0.1", "botnet", 1);
        ServerFiles.write("banned-ips.json", "[]");

        assertTrue(service.pullDatabaseBannedIpsToLocal());

        FakeServerControl.Call call = serverControl.single("addBannedIp");
        assertEquals("192.168.0.1", call.args[0]);
        assertEquals("botnet", call.args[1]);
    }

    @Test
    void pullIsRejectedWhenFeatureFlagDisabled() {
        WhitelistSyncCore.CONFIG.syncOpList = false;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = false;
        WhitelistSyncCore.CONFIG.syncBannedIps = false;

        assertFalse(service.pullDatabaseOpsToLocal());
        assertFalse(service.pullDatabaseBannedPlayersToLocal());
        assertFalse(service.pullDatabaseBannedIpsToLocal());
    }

    // ---------- push: local files -> database ----------

    @Test
    void pushWritesEveryLocalWhitelistEntryToDatabase() throws Exception {
        ServerFiles.write("whitelist.json", "[" + JSON_NOTCH + "]");

        assertTrue(service.pushLocalWhitelistToDatabase());

        try (Connection conn = service.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT uuid, whitelisted FROM whitelist WHERE uuid='" + UUID_NOTCH + "'")) {
            assertTrue(rs.next(), "pushed row must exist");
            assertEquals(1, rs.getInt("whitelisted"));
        }
    }

    @Test
    void pushIsReflectedInDatabaseReads() {
        ServerFiles.write("whitelist.json", "[" + JSON_NOTCH + "]");

        service.pushLocalWhitelistToDatabase();

        assertEquals(1, service.getWhitelistedPlayersFromDatabase().size());
    }
}
