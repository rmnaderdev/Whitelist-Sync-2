package net.rmnad.core.json;

import net.rmnad.core.models.BannedPlayer;
import net.rmnad.core.testutil.ServerFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BannedPlayersFileReaderTest {

    @AfterEach
    void cleanServerFiles() {
        ServerFiles.clearAll();
    }

    @Test
    void readsFullVanillaBanRecord() {
        ServerFiles.write("banned-players.json", "[{\n"
                + "  \"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\",\n"
                + "  \"name\": \"Notch\",\n"
                + "  \"created\": \"2026-12-15 10:00:00 +0100\",\n"
                + "  \"source\": \"(Unknown)\",\n"
                + "  \"expires\": \"forever\",\n"
                + "  \"reason\": \"griefing\"\n"
                + "}]");

        ArrayList<BannedPlayer> players = BannedPlayersFileReader.getBannedPlayers();

        assertEquals(1, players.size());
        BannedPlayer ban = players.get(0);
        assertEquals("069a79f4-44e9-4726-a5be-fca90e38aaf5", ban.getUuid());
        assertEquals("Notch", ban.getName());
        assertEquals("griefing", ban.getReason());
    }

    @Test
    void missingReasonIsNullRatherThanAnError() {
        // Vanilla writes a default reason, but hand-edited or foreign-format
        // files may omit it — the reader explicitly tolerates that.
        ServerFiles.write("banned-players.json", "[{\n"
                + "  \"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\",\n"
                + "  \"name\": \"Notch\",\n"
                + "  \"created\": \"2026-12-15 10:00:00 +0100\",\n"
                + "  \"source\": \"(Unknown)\",\n"
                + "  \"expires\": \"forever\"\n"
                + "}]");

        ArrayList<BannedPlayer> players = BannedPlayersFileReader.getBannedPlayers();

        assertEquals(1, players.size());
        assertNull(players.get(0).getReason());
    }

    @Test
    void missingFileYieldsEmptyList() {
        assertTrue(BannedPlayersFileReader.getBannedPlayers().isEmpty());
    }

    @Test
    void missingVanillaConstantsAreTolerated() {
        // created/source/expires are written by vanilla but never consumed by
        // the sync — foreign tools omitting them must not kill the entry.
        ServerFiles.write("banned-players.json",
                "[{\"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\", \"name\": \"Notch\", \"reason\": \"x\"}]");

        ArrayList<BannedPlayer> players = BannedPlayersFileReader.getBannedPlayers();

        assertEquals(1, players.size());
        assertEquals("Notch", players.get(0).getName());
    }
}
