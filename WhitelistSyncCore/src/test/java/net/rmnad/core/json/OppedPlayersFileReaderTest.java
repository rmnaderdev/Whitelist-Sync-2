package net.rmnad.core.json;

import net.rmnad.core.models.OppedPlayer;
import net.rmnad.core.testutil.ServerFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OppedPlayersFileReaderTest {

    @AfterEach
    void cleanServerFiles() {
        ServerFiles.clearAll();
    }

    @Test
    void readsUuidNameLevelAndBypassFlag() {
        ServerFiles.write("ops.json", "[{\n"
                + "  \"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\",\n"
                + "  \"name\": \"Notch\",\n"
                + "  \"level\": 4,\n"
                + "  \"bypassesPlayerLimit\": true\n"
                + "}]");

        ArrayList<OppedPlayer> players = OppedPlayersFileReader.getOppedPlayers();

        assertEquals(1, players.size());
        OppedPlayer op = players.get(0);
        assertEquals("069a79f4-44e9-4726-a5be-fca90e38aaf5", op.getUuid());
        assertEquals("Notch", op.getName());
        assertEquals(4, op.getLevel());
        assertTrue(op.getBypassesPlayerLimit());
    }

    @Test
    void missingFileYieldsEmptyList() {
        assertTrue(OppedPlayersFileReader.getOppedPlayers().isEmpty());
    }

    @Test
    void missingLevelAndBypassFlagAreTolerated() {
        // Only uuid+name reach the database; the vanilla-written level and
        // bypass flag are optional for the sync and must not kill the entry.
        ServerFiles.write("ops.json", "[{\"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\", \"name\": \"Notch\"}]");

        ArrayList<OppedPlayer> players = OppedPlayersFileReader.getOppedPlayers();

        assertEquals(1, players.size());
        assertEquals("Notch", players.get(0).getName());
        assertEquals(0, players.get(0).getLevel());
    }
}
