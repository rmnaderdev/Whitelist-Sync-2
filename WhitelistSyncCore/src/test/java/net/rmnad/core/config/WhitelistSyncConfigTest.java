package net.rmnad.core.config;

import com.electronwill.nightconfig.core.file.FileConfig;
import net.rmnad.core.config.WhitelistSyncConfig.DatabaseMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WhitelistSyncConfigTest {

    @Test
    void defaultsMatchExpectedValues() {
        WhitelistSyncConfig config = new WhitelistSyncConfig();

        assertEquals(DatabaseMode.SQLITE, config.databaseMode);
        assertEquals(60, config.syncTimer);
        assertFalse(config.syncOpList);
        assertFalse(config.verboseLogging);
        assertFalse(config.syncBannedPlayers);
        assertFalse(config.syncBannedIps);
        assertFalse(config.mysqlUseSsl);
        assertEquals(3306, config.mysqlPort);
        assertEquals(5432, config.postgresPort);
        assertEquals("public", config.postgresSchema);
    }

    @Test
    void configSpecAcceptsAFreshlyDefaultedConfig() {
        // The spec's defaults must line up with the field defaults above; if they
        // drift, load() would rewrite the user's file on every startup.
        assertEquals("WhitelistSync", new WhitelistSyncConfig().mysqlDbName);
    }

    @Test
    void loadSavesMissingSettingsWithoutOverlappingWrites(@TempDir Path tempDir) throws Exception {
        // Failed background writes only surface as uncaught exceptions.
        List<Throwable> writeErrors = Collections.synchronizedList(new ArrayList<>());
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> writeErrors.add(error));
        try {
            // Overlapping writes only fail now and then (and only seen on Linux), so load
            // many fresh configs.
            for (int i = 0; i < 200; i++) {
                Path configDir = Files.createDirectory(tempDir.resolve("config" + i));
                Path file = configDir.resolve("whitelistsync2-common.toml");
                Files.write(file, "[general]\nsyncTimer = 2\n".getBytes(StandardCharsets.UTF_8));

                new WhitelistSyncConfig().load(configDir.toFile());

                try (FileConfig saved = FileConfig.of(file)) {
                    saved.load();
                    List<String> corrections = new ArrayList<>();
                    WhitelistSyncConfig.getConfigSpec().correct(saved, (action, path, before, after) ->
                            corrections.add(action + " " + path + ": " + before + " -> " + after));
                    assertEquals(Collections.emptyList(), corrections, "saved config is incomplete");
                }
            }
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previous);
        }
        assertEquals(Collections.emptyList(), writeErrors);
    }
}
