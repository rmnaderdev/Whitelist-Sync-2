package net.rmnad.e2e;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.Network;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * One server and database are shared by all tests, so each test uses its own player.
 * Names are lowercase because an offline-mode server lowercases names it can't resolve.
 * Players are matched by name, not UUID: the server still asks Mojang first, so a name
 * that belongs to a real account gets that account's UUID.
 */
@Testcontainers
class WhitelistSyncE2ETest {

    private static final Duration SYNC_TIMEOUT = Duration.ofSeconds(20);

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
            [postgresql]
            postgresIp = "postgres"
            postgresPort = 5432
            postgresDbName = "whitelistsync"
            postgresUsername = "whitelistsync"
            postgresPassword = "whitelistsync"
            """)
            .withNetwork(NETWORK)
            .dependsOn(DATABASE);

    @Test
    void serverBootsWithModConnectedToDatabase() {
        String logs = SERVER.getLogs();

        assertTrue(logs.contains("Hello from Whitelist Sync 2!"), "mod was not loaded");
        assertTrue(logs.contains("Setup PostgreSQL database!"), "mod did not set up the database");

        List<String> errors = logs.lines()
                .filter(line -> line.contains("/ERROR]") || line.contains("/FATAL]"))
                .toList();
        assertEquals(List.of(), errors, "server logged errors");
    }

    @Test
    void whitelistAddCommandIsWrittenToDatabase() throws Exception {
        SERVER.command("whitelist", "add", "cmdadd");

        await("cmdadd is whitelisted in the database", () -> Boolean.TRUE.equals(databaseState("cmdadd")));
    }

    @Test
    void whitelistRemoveCommandIsWrittenToDatabase() throws Exception {
        SERVER.command("whitelist", "add", "cmdremove");
        await("cmdremove is in whitelist.json", () -> isLocallyWhitelisted("cmdremove"));

        SERVER.command("whitelist", "remove", "cmdremove");

        await("cmdremove is not whitelisted in the database", () -> Boolean.FALSE.equals(databaseState("cmdremove")));
    }

    @Test
    void databaseChangesArePulledToServer() throws Exception {
        setDatabaseState("dbplayer", true);
        await("dbplayer is added to whitelist.json", () -> isLocallyWhitelisted("dbplayer"));

        setDatabaseState("dbplayer", false);
        await("dbplayer is removed from whitelist.json", () -> !isLocallyWhitelisted("dbplayer"));
    }

    private static boolean isLocallyWhitelisted(String player) {
        return SERVER.whitelistJson().contains("\"" + player + "\"");
    }

    /** The player's whitelisted flag, or null when the database has no row for them. */
    private static Boolean databaseState(String player) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement("SELECT whitelisted FROM whitelist WHERE name = ?")) {
            statement.setString(1, player);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getBoolean(1) : null;
            }
        }
    }

    private static void setDatabaseState(String player, boolean whitelisted) throws SQLException {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement("INSERT INTO whitelist(uuid, name, whitelisted) VALUES (?, ?, ?) "
                     + "ON CONFLICT (uuid) DO UPDATE SET whitelisted = EXCLUDED.whitelisted")) {
            statement.setString(1, UUID.nameUUIDFromBytes(player.getBytes(StandardCharsets.UTF_8)).toString());
            statement.setString(2, player);
            statement.setBoolean(3, whitelisted);
            statement.executeUpdate();
        }
    }

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(DATABASE.getJdbcUrl(), DATABASE.getUsername(), DATABASE.getPassword());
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
