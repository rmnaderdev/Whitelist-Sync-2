package net.rmnad.core.json;

import net.rmnad.core.models.BannedIp;
import net.rmnad.core.testutil.ServerFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BannedIpsFileReaderTest {

    @AfterEach
    void cleanServerFiles() {
        ServerFiles.clearAll();
    }

    @Test
    void readsIpAndReason() {
        ServerFiles.write("banned-ips.json", "[{\n"
                + "  \"ip\": \"192.168.0.1\",\n"
                + "  \"created\": \"2026-12-15 10:00:00 +0100\",\n"
                + "  \"source\": \"(Unknown)\",\n"
                + "  \"expires\": \"forever\",\n"
                + "  \"reason\": \"botnet\"\n"
                + "}]");

        ArrayList<BannedIp> ips = BannedIpsFileReader.getBannedIps();

        assertEquals(1, ips.size());
        assertEquals("192.168.0.1", ips.get(0).getIp());
        assertEquals("botnet", ips.get(0).getReason());
    }

    @Test
    void missingFileYieldsEmptyList() {
        assertTrue(BannedIpsFileReader.getBannedIps().isEmpty());
    }
}
