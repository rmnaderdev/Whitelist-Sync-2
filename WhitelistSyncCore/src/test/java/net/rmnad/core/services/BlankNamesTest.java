package net.rmnad.core.services;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.callbacks.IServerControl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Bukkit plugins used to save players without a name when Mojang refused to look it up. */
class BlankNamesTest {

    private static final String BLANK = "00000000-0000-0000-0000-000000000001";
    private static final String MISSING = "00000000-0000-0000-0000-000000000002";
    private static final String NAMED = "00000000-0000-0000-0000-000000000003";
    private static final String NEW = "00000000-0000-0000-0000-000000000004";
    private static final String REMOVED = "00000000-0000-0000-0000-000000000005";
    private static final String BLANK_EVERYWHERE = "00000000-0000-0000-0000-000000000006";

    private static final List<String> LIST_FILES = Arrays.asList("whitelist.json", "ops.json", "banned-players.json");

    @TempDir
    Path tempDir;

    private final RecordingServerControl server = new RecordingServerControl();

    @BeforeEach
    void writeListFiles() throws IOException {
        WhitelistSyncCore.CONFIG.syncOpList = true;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = true;
        WhitelistSyncCore.CONFIG.webSyncBannedPlayers = true;
        // The readers use the working directory, which build.gradle points to a temporary one.
        for (String file : LIST_FILES) {
            String json = "[" + String.join(",",
                    entry(BLANK, "\"name\":\"\","),
                    entry(MISSING, ""),
                    entry(NAMED, "\"name\":\"named\","),
                    entry(REMOVED, "\"name\":\"\","),
                    entry(BLANK_EVERYWHERE, "\"name\":\"\",")) + "]";
            Files.write(Paths.get(file), json.getBytes(StandardCharsets.UTF_8));
        }
    }

    // Has the fields of all three files. Each reader only looks at its own.
    private static String entry(String uuid, String name) {
        return "{\"uuid\":\"" + uuid + "\"," + name
                + "\"level\":4,\"created\":\"now\",\"source\":\"test\",\"expires\":\"forever\"}";
    }

    @AfterEach
    void cleanUp() throws IOException {
        for (String file : LIST_FILES) {
            Files.deleteIfExists(Paths.get(file));
        }
        WhitelistSyncCore.CONFIG.syncOpList = false;
        WhitelistSyncCore.CONFIG.syncBannedPlayers = false;
        WhitelistSyncCore.CONFIG.webSyncBannedPlayers = false;
    }

    private static final List<String> EXPECTED_WHITELIST_CHANGES = Arrays.asList(
            "whitelist " + BLANK + " blank",
            "whitelist " + MISSING + " missing",
            "whitelist " + NEW + " new",
            "unwhitelist " + REMOVED + " removed");

    // An op without a name needs its own call: Bukkit ignores opping someone twice.
    private static final List<String> EXPECTED_OP_CHANGES = Arrays.asList(
            "restore op " + BLANK + " blank",
            "restore op " + MISSING + " missing",
            "op " + NEW + " new",
            "deop " + REMOVED + " removed");

    @Test
    void sqlitePullRestoresNames() throws SQLException {
        SqLiteService service = sqlite();
        try {
            insertPlayers(service, "whitelist", "whitelisted");
            insertPlayers(service, "op", "isOp");

            assertTrue(service.pullDatabaseWhitelistToLocal());
            assertEquals(EXPECTED_WHITELIST_CHANGES, server.takeChanges());

            assertTrue(service.pullDatabaseOpsToLocal());
            assertEquals(EXPECTED_OP_CHANGES, server.takeChanges());
        } finally {
            service.close();
        }
    }

    @Test
    void sqlitePushKeepsNamesInDatabase() throws SQLException {
        SqLiteService service = sqlite();
        try {
            for (String columns : Arrays.asList("whitelist(whitelisted", "op(isOp", "bannedPlayers(banned")) {
                execute(service, "INSERT INTO " + columns + ", uuid, name) VALUES (1, '" + BLANK + "', 'blank')");
            }

            assertTrue(service.pushLocalWhitelistToDatabase());
            assertTrue(service.pushLocalOpsToDatabase());
            assertTrue(service.pushLocalBannedPlayersToDatabase());

            for (String table : Arrays.asList("whitelist", "op", "bannedPlayers")) {
                assertEquals(Arrays.asList("blank", "named"), names(service, table), table);
            }
        } finally {
            service.close();
        }
    }

    @Test
    void webPullRestoresNames() throws IOException {
        try (FakeWebApi api = new FakeWebApi()) {
            api.responses.put("/api/whitelist", webPlayers("isWhitelisted"));
            api.responses.put("/api/op", webPlayers("isOpped"));
            WebService service = api.service(server);

            assertTrue(service.pullDatabaseWhitelistToLocal());
            assertEquals(EXPECTED_WHITELIST_CHANGES, server.takeChanges());

            assertTrue(service.pullDatabaseOpsToLocal());
            assertEquals(EXPECTED_OP_CHANGES, server.takeChanges());
        }
    }

    @Test
    void webPushLeavesOutPlayersWithoutName() throws IOException {
        try (FakeWebApi api = new FakeWebApi()) {
            WebService service = api.service(server);

            assertTrue(service.pushLocalWhitelistToDatabase());
            assertTrue(service.pushLocalOpsToDatabase());
            assertTrue(service.pushLocalBannedPlayersToDatabase());

            for (String path : Arrays.asList("/api/whitelist/push", "/api/op/push", "/api/bannedplayer/push")) {
                Map<?, ?>[] pushed = new Gson().fromJson(api.requests.get(path), Map[].class);
                assertEquals(1, pushed.length, path);
                assertEquals("named", pushed[0].get("name"), path);
            }
        }
    }

    // --- SQLite ---------------------------------------------------------------

    private SqLiteService sqlite() {
        WhitelistSyncCore.CONFIG.sqliteDatabasePath = tempDir.resolve("test.db").toString();
        SqLiteService service = new SqLiteService(server);
        assertTrue(service.initializeDatabase());
        return service;
    }

    private static void insertPlayers(SqLiteService service, String table, String activeColumn) throws SQLException {
        execute(service, "INSERT INTO " + table + "(uuid, name, " + activeColumn + ") VALUES "
                + "('" + BLANK + "', 'blank', 1), ('" + MISSING + "', 'missing', 1), ('" + NAMED + "', 'named', 1), "
                + "('" + NEW + "', 'new', 1), ('" + REMOVED + "', 'removed', 0), ('" + BLANK_EVERYWHERE + "', '', 1)");
    }

    private static void execute(SqLiteService service, String sql) throws SQLException {
        try (Statement statement = service.getConnection().createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private static List<String> names(SqLiteService service, String table) throws SQLException {
        Connection connection = service.getConnection();
        List<String> names = new ArrayList<>();
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT name FROM " + table + " ORDER BY uuid")) {
            while (result.next()) {
                names.add(result.getString(1));
            }
        }
        return names;
    }

    // --- Web ------------------------------------------------------------------

    private static String webPlayers(String activeField) {
        return "[" + String.join(",",
                webPlayer(BLANK, "blank", activeField, true),
                webPlayer(MISSING, "missing", activeField, true),
                webPlayer(NAMED, "named", activeField, true),
                webPlayer(NEW, "new", activeField, true),
                webPlayer(REMOVED, "removed", activeField, false),
                webPlayer(BLANK_EVERYWHERE, "", activeField, true)) + "]";
    }

    private static String webPlayer(String uuid, String name, String activeField, boolean active) {
        return "{\"uuid\":\"" + uuid + "\",\"name\":\"" + name + "\",\"" + activeField + "\":" + active + "}";
    }

    /** Answers with the given responses and keeps the request bodies, both by path. */
    private static final class FakeWebApi implements AutoCloseable {

        final Map<String, String> responses = new ConcurrentHashMap<>();
        final Map<String, String> requests = new ConcurrentHashMap<>();
        private final HttpServer http;

        FakeWebApi() throws IOException {
            http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            http.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                ByteArrayOutputStream request = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                for (int read; (read = exchange.getRequestBody().read(buffer)) != -1; ) {
                    request.write(buffer, 0, read);
                }
                requests.put(path, request.toString("UTF-8"));
                byte[] response = responses.getOrDefault(path, "[]").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            http.start();
        }

        WebService service(IServerControl serverControl) {
            WhitelistSyncCore.CONFIG.webApiHost = "http://127.0.0.1:" + http.getAddress().getPort();
            WhitelistSyncCore.CONFIG.webApiKey = "test";
            return new WebService(serverControl);
        }

        @Override
        public void close() {
            http.stop(0);
        }
    }

    private static final class RecordingServerControl implements IServerControl {

        private List<String> changes = new ArrayList<>();

        /** The changes since the last call, in the order of the player's UUIDs. */
        List<String> takeChanges() {
            List<String> taken = changes;
            changes = new ArrayList<>();
            Collections.sort(taken, (a, b) -> uuidOf(a).compareTo(uuidOf(b)));
            return taken;
        }

        private static String uuidOf(String change) {
            String[] words = change.split(" ");
            return words[words.length - 2];
        }

        @Override public void addWhitelistPlayer(UUID uuid, String name) { changes.add("whitelist " + uuid + " " + name); }
        @Override public void removeWhitelistPlayer(UUID uuid, String name) { changes.add("unwhitelist " + uuid + " " + name); }
        @Override public void addOpPlayer(UUID uuid, String name) { changes.add("op " + uuid + " " + name); }
        @Override public void removeOpPlayer(UUID uuid, String name) { changes.add("deop " + uuid + " " + name); }
        @Override public void restoreOpPlayerName(UUID uuid, String name) { changes.add("restore op " + uuid + " " + name); }
        @Override public void addBannedPlayer(UUID uuid, String name, String reason) { changes.add("ban " + uuid + " " + name); }
        @Override public void removeBannedPlayer(UUID uuid, String name) { changes.add("unban " + uuid + " " + name); }
        @Override public void addBannedIp(String ip, String reason) {}
        @Override public void removeBannedIp(String ip) {}
        @Override public void checkWhitelistEnabled() {}
        @Override public void versionCheck() {}
    }
}
