package net.rmnad.core.testutil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * The vanilla-json file readers resolve ./whitelist.json, ./ops.json,
 * ./banned-players.json and ./banned-ips.json against the process working
 * directory. The Gradle test task runs with its working directory pointed at
 * a scratch folder (see WhitelistSyncCore/build.gradle), so tests can write
 * crafted server files there via this helper and clean them up afterwards.
 */
public final class ServerFiles {

    public static final String[] ALL = {
            "whitelist.json", "ops.json", "banned-players.json", "banned-ips.json"
    };

    private ServerFiles() {}

    public static void write(String fileName, String json) {
        try {
            Files.write(new File(fileName).toPath(), json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException("failed writing test fixture " + fileName, e);
        }
    }

    public static void clearAll() {
        for (String name : ALL) {
            new File(name).delete();
        }
    }
}
