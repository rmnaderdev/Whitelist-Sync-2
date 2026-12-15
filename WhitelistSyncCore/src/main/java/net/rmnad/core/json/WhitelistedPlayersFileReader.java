package net.rmnad.core.json;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.rmnad.core.Log;
import net.rmnad.core.models.WhitelistedPlayer;
import okio.Path;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;


/**
 * Class to read json data from the server's whitelist.json file
 */
public class WhitelistedPlayersFileReader {

    // Get Arraylist of whitelisted players on server.
    public static ArrayList<WhitelistedPlayer> getWhitelistedPlayers() {
        Path serverRootPath = Path.get(".");

        ArrayList<WhitelistedPlayer> users = new ArrayList<>();

        // Get Json data
        getWhitelistedPlayersFromFile(serverRootPath).forEach((element) -> {
            // One malformed entry must not kill the whole file: entries are
            // parsed independently, and unusable ones are skipped with a
            // warning. Entries without a name do exist in the wild (written
            // when a player's name could not be resolved) and vanilla itself
            // drops them on load, so treating them as absent mirrors server
            // semantics.
            try {
                JsonObject record = element.getAsJsonObject();

                if (!record.has("uuid") || !record.has("name")) {
                    Log.warning("Skipping malformed whitelist.json entry (missing uuid or name): " + element);
                    return;
                }

                String uuid = record.get("uuid").getAsString();
                String name = record.get("name").getAsString();

                // Create DTO
                WhitelistedPlayer whitelistedPlayer = new WhitelistedPlayer();
                whitelistedPlayer.setUuid(uuid);
                whitelistedPlayer.setName(name);


                users.add(whitelistedPlayer);
            } catch (RuntimeException e) {
                Log.warning("Skipping malformed whitelist.json entry: " + element, e);
            }
        });

        return users;
    }

    private static JsonArray getWhitelistedPlayersFromFile(Path serverRootPath) {
        JsonArray whitelist = new JsonArray();
        try (FileReader reader = new FileReader(serverRootPath + "/whitelist.json")) {
            // Read data as Json array from server directory
            JsonArray parsed = new Gson().fromJson(reader, JsonArray.class);
            if (parsed != null) {
                whitelist = parsed;
            }

            Log.debug("getWhitelistedPlayersFromFile returned an array of " + whitelist.size() + " entries.");
        } catch (FileNotFoundException e) {
            Log.error("whitelist.json file not found.", e);
        } catch (JsonParseException | IllegalStateException e) {
            Log.error("whitelist.json parse error.", e);
        } catch (IOException e) {
            Log.error("whitelist.json read error.", e);
        }

        return whitelist;
    }

}
