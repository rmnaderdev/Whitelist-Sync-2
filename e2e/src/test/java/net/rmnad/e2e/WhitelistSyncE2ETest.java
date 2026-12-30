package net.rmnad.e2e;

import net.rmnad.e2e.MinecraftServer.CommandSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/** One server and database are shared by all tests, so each test uses its own entries. */
@Testcontainers
class WhitelistSyncE2ETest {

    private static final Duration SYNC_TIMEOUT = Duration.ofSeconds(20);

    // Forge 1.7.10 logs this about its own jar on every start.
    private static final String HARMLESS_ERROR = "FML appears to be missing any signature data";

    private static final Network NETWORK = Network.newNetwork();

    @Container
    private static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:17-alpine")
            .withNetwork(NETWORK)
            .withNetworkAliases("postgres")
            .withDatabaseName("whitelistsync")
            .withUsername("whitelistsync")
            .withPassword("whitelistsync");

    @Container
    private static final MinecraftServer SERVER = new MinecraftServer("""
            [general]
            databaseMode = "POSTGRESQL"
            syncTimer = 2
            syncOpList = true
            syncBannedPlayers = true
            syncBannedIps = true
            [postgresql]
            postgresIp = "postgres"
            postgresPort = 5432
            postgresDbName = "whitelistsync"
            postgresUsername = "whitelistsync"
            postgresPassword = "whitelistsync"
            """)
            .withNetwork(NETWORK)
            .dependsOn(DATABASE);

    private static Connection connection;

    @BeforeAll
    static void connect() throws Exception {
        // Docker's port forwarding can be briefly unresponsive on a busy machine.
        DriverManager.setLoginTimeout(5);
        await("the test can connect to the database", () -> {
            try {
                connection = DriverManager.getConnection(DATABASE.getJdbcUrl(), DATABASE.getUsername(), DATABASE.getPassword());
                return true;
            } catch (SQLException e) {
                return false;
            }
        });
    }

    @AfterAll
    static void disconnect() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    @Test
    void serverBootsWithModConnectedToDatabase() {
        String logs = SERVER.getLogs();

        assertTrue(logs.contains("Hello from Whitelist Sync 2!"), "mod was not loaded");
        assertTrue(logs.contains("Setup PostgreSQL database!"), "mod did not set up the database");

        List<String> errors = logs.lines()
                .filter(line -> line.contains("ERROR]") || line.contains("FATAL]"))
                .filter(line -> !line.contains(HARMLESS_ERROR))
                // Expected: the universal plugin declares no api-version. Paper 1.17 and 1.18
                // log this notice as an error, other versions as a warning.
                .filter(line -> !line.contains("Initializing Legacy Material Support."))
                .toList();
        assertEquals(List.of(), errors, "server logged errors");
    }

    @ParameterizedTest
    @CsvSource({
            "WHITELIST, CONSOLE", "OPS, CONSOLE", "BANNED_PLAYERS, CONSOLE", "BANNED_IPS, CONSOLE",
            "WHITELIST, RCON", "OPS, RCON", "BANNED_PLAYERS, RCON", "BANNED_IPS, RCON"})
    void commandsAreWrittenToDatabase(SyncedList list, CommandSource source) throws Exception {
        String entry = list.entry(source.ordinal() + 1);

        SERVER.run(source, list.addCommand(entry));
        await(entry + " is in " + list.file, () -> isInServerFile(list, entry));
        await(entry + " is active in the database", () -> Boolean.TRUE.equals(list.databaseState(connection, entry)));

        SERVER.run(source, list.removeCommand(entry));
        await(entry + " is inactive in the database", () -> Boolean.FALSE.equals(list.databaseState(connection, entry)));
    }

    @ParameterizedTest
    @EnumSource
    void databaseChangesArePulledToServer(SyncedList list) throws Exception {
        String entry = list.entry(3);

        list.insert(connection, entry);
        await(entry + " is added to " + list.file, () -> isInServerFile(list, entry));

        list.deactivate(connection, entry);
        await(entry + " is removed from " + list.file, () -> !isInServerFile(list, entry));
    }

    /** The server can't find this UUID by the player's name, so the name has to come from the database. */
    @ParameterizedTest
    @EnumSource(names = {"WHITELIST", "OPS"})
    void pulledPlayersKeepTheirDatabaseName(SyncedList list) throws Exception {
        String entry = list.entry(5);

        list.insert(connection, entry, UUID.randomUUID());

        await(entry + " is added to " + list.file, () -> isInServerFile(list, entry));
    }

    @ParameterizedTest
    @EnumSource(names = {"WHITELIST", "OPS"})
    void playersSavedWithoutNameGetItFromDatabase(SyncedList list) throws Exception {
        String entry = list.entry(6);
        UUID uuid = UUID.randomUUID();
        list.insert(connection, "", uuid);
        await(uuid + " is added to " + list.file, () -> isInServerFile(list, uuid.toString()));

        list.rename(connection, uuid, entry);

        await(entry + " is in " + list.file, () -> isInServerFile(list, entry));
    }

    @Test
    void wlPushWritesLocalWhitelistToDatabase() throws Exception {
        String entry = SyncedList.WHITELIST.entry(4);
        SyncedList.WHITELIST.insert(connection, entry);
        await(entry + " is in whitelist.json", () -> isInServerFile(SyncedList.WHITELIST, entry));
        SyncedList.WHITELIST.delete(connection, entry);

        String reply = SERVER.rcon("wl push whitelist");

        assertTrue(reply.contains("Pushed local whitelist to database."), reply);
        assertEquals(true, SyncedList.WHITELIST.databaseState(connection, entry));
    }

    @Test
    void wlSyncReportsSuccess() throws Exception {
        String reply = SERVER.rcon("wl sync whitelist");

        assertTrue(reply.contains("Local whitelist up to date with database."), reply);
    }

    /** Commands and a pull use the same database lock, which once froze Bukkit-family servers. */
    @Test
    void commandsDuringLargePullDoNotFreezeServer() throws Exception {
        int lastPulled = 400;
        for (int i = 101; i <= lastPulled; i++) {
            SyncedList.WHITELIST.insert(connection, SyncedList.WHITELIST.entry(i));
        }

        // Longer than one sync interval, so some commands arrive while the entries are pulled.
        String lastAdded = null;
        for (int i = 501; i <= 520; i++) {
            lastAdded = SyncedList.WHITELIST.entry(i);
            SERVER.run(CommandSource.CONSOLE, SyncedList.WHITELIST.addCommand(lastAdded));
        }

        String added = lastAdded;
        await(added + " is active in the database",
                () -> Boolean.TRUE.equals(SyncedList.WHITELIST.databaseState(connection, added)));
        String pulled = SyncedList.WHITELIST.entry(lastPulled);
        await(pulled + " is in whitelist.json", () -> isInServerFile(SyncedList.WHITELIST, pulled));
    }

    private static boolean isInServerFile(SyncedList list, String entry) throws Exception {
        return SERVER.listFile(list.file).contains("\"" + entry + "\"");
    }

    private static void await(String description, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + SYNC_TIMEOUT.toNanos();
        while (!condition.call()) {
            if (System.nanoTime() > deadline) {
                fail("Timed out after " + SYNC_TIMEOUT.toSeconds() + "s waiting until " + description);
            }
            Thread.sleep(250);
        }
    }
}
