package net.rmnad.core.json;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.rmnad.core.Log;
import net.rmnad.core.models.BannedPlayer;
import okio.Path;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Class to read json data from the server's banned-players.json file
 */
public class BannedPlayersFileReader {

    public static ArrayList<BannedPlayer> getBannedPlayers() {
        Path serverRootPath = Path.get(".");

        ArrayList<BannedPlayer> bannedPlayers = new ArrayList<>();

        // Get Json data
        getBannedPlayersFromFile(serverRootPath).forEach((element) -> {
            // Entries are parsed independently so one malformed record cannot
            // kill the whole file; created/source/expires are vanilla-written
            // constants the sync never consumes, so they are read tolerantly.
            try {
                JsonObject record = element.getAsJsonObject();

                if (!record.has("uuid") || !record.has("name")) {
                    Log.warning("Skipping malformed banned-players.json entry (missing uuid or name): " + element);
                    return;
                }

                String uuid = record.get("uuid").getAsString();
                String name = record.get("name").getAsString();
                String created = record.has("created") ? record.get("created").getAsString() : null;
                String source = record.has("source") ? record.get("source").getAsString() : null;
                String expires = record.has("expires") ? record.get("expires").getAsString() : null;
                String reason = record.has("reason") ? record.get("reason").getAsString() : null;

                // Create DTO
                BannedPlayer bannedPlayer = new BannedPlayer();
                bannedPlayer.setUuid(uuid);
                bannedPlayer.setName(name);
                bannedPlayer.setCreated(created);
                bannedPlayer.setSource(source);
                bannedPlayer.setExpires(expires);
                bannedPlayer.setReason(reason);

                bannedPlayers.add(bannedPlayer);
            } catch (RuntimeException e) {
                Log.warning("Skipping malformed banned-players.json entry: " + element, e);
            }
        });

        return bannedPlayers;
    }

    private static JsonArray getBannedPlayersFromFile(Path serverRootPath) {
        JsonArray bannedPlayers = new JsonArray();
        try (FileReader reader = new FileReader(serverRootPath + "/banned-players.json")) {
            // Read data as Json array from server directory
            JsonArray parsed = new Gson().fromJson(reader, JsonArray.class);
            if (parsed != null) {
                bannedPlayers = parsed;
            }
        } catch (FileNotFoundException e) {
            Log.error("banned-players.json file not found.", e);
        } catch (JsonParseException | IllegalStateException e) {
            Log.error("banned-players.json parse error.", e);
        } catch (IOException e) {
            Log.error("banned-players.json read error.", e);
        }

        return bannedPlayers;
    }
}
