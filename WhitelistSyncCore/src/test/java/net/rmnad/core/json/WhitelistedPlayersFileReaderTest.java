package net.rmnad.core.json;

import net.rmnad.core.models.WhitelistedPlayer;
import net.rmnad.core.testutil.ServerFiles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WhitelistedPlayersFileReaderTest {

    @AfterEach
    void cleanServerFiles() {
        ServerFiles.clearAll();
    }

    @Test
    void readsUuidAndNameOfEveryEntry() {
        ServerFiles.write("whitelist.json", "[\n"
                + "  {\"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\", \"name\": \"Notch\"},\n"
                + "  {\"uuid\": \"61699b2e-d327-4a01-9f1e-0ea8c3f06bc6\", \"name\": \"Dinnerbone\"}\n"
                + "]");

        ArrayList<WhitelistedPlayer> players = WhitelistedPlayersFileReader.getWhitelistedPlayers();

        assertEquals(2, players.size());
        assertEquals("069a79f4-44e9-4726-a5be-fca90e38aaf5", players.get(0).getUuid());
        assertEquals("Notch", players.get(0).getName());
        assertEquals("61699b2e-d327-4a01-9f1e-0ea8c3f06bc6", players.get(1).getUuid());
        assertEquals("Dinnerbone", players.get(1).getName());
    }

    @Test
    void missingFileYieldsEmptyListNotAnException() {
        // Fresh servers may not have created whitelist.json yet; the reader
        // must tolerate that (the sync thread calls it every poll interval).
        ArrayList<WhitelistedPlayer> players = WhitelistedPlayersFileReader.getWhitelistedPlayers();
        assertTrue(players.isEmpty());
    }

    @Test
    void malformedJsonYieldsEmptyListNotAnException() {
        ServerFiles.write("whitelist.json", "{ this is not valid json");
        assertTrue(WhitelistedPlayersFileReader.getWhitelistedPlayers().isEmpty());
    }

    @Test
    void emptyArrayYieldsEmptyList() {
        ServerFiles.write("whitelist.json", "[]");
        assertTrue(WhitelistedPlayersFileReader.getWhitelistedPlayers().isEmpty());
    }

    @Test
    void entryWithoutNameIsSkippedButValidSiblingsStillLoad() {
        // Regression test for a crash found while testing PR #41: entries
        // without a name field exist in the wild (written when a player's
        // name cannot be resolved), and the unconditional getAsString() used
        // to throw an NPE out of the reader — one bad entry killed the whole
        // pull for every other entry. Vanilla drops such entries on load
        // too, so skipping them mirrors server semantics.
        ServerFiles.write("whitelist.json", "["
                + "{\"uuid\": \"069a79f4-44e9-4726-a5be-fca90e38aaf5\"},"
                + "{\"uuid\": \"61699b2e-d327-4a01-9f1e-0ea8c3f06bc6\", \"name\": \"Dinnerbone\"}"
                + "]");

        ArrayList<WhitelistedPlayer> players = WhitelistedPlayersFileReader.getWhitelistedPlayers();

        assertEquals(1, players.size());
        assertEquals("Dinnerbone", players.get(0).getName());
    }

    @Test
    void nonObjectArrayElementIsSkippedRatherThanCrashing() {
        // Hand-edited files can contain anything — e.g. a bare string where
        // an object belongs. That must not kill the valid entries either.
        ServerFiles.write("whitelist.json", "["
                + "\"not an object\","
                + "{\"uuid\": \"61699b2e-d327-4a01-9f1e-0ea8c3f06bc6\", \"name\": \"Dinnerbone\"}"
                + "]");

        ArrayList<WhitelistedPlayer> players = WhitelistedPlayersFileReader.getWhitelistedPlayers();

        assertEquals(1, players.size());
        assertEquals("Dinnerbone", players.get(0).getName());
    }
}
