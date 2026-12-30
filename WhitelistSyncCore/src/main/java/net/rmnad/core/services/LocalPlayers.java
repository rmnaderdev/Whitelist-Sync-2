package net.rmnad.core.services;

import net.rmnad.core.models.OppedPlayer;
import net.rmnad.core.models.WhitelistedPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The players in one of the server's list files, to compare with the database.
 *
 * Entries can lack a name: the Bukkit plugins used to save players that way when Mojang
 * refused to look up their names.
 */
final class LocalPlayers {

    private final Map<String, String> namesByUuid = new HashMap<>();

    static LocalPlayers whitelisted(List<WhitelistedPlayer> players) {
        LocalPlayers local = new LocalPlayers();
        for (WhitelistedPlayer player : players) {
            local.namesByUuid.put(player.getUuid(), player.getName());
        }
        return local;
    }

    static LocalPlayers opped(List<OppedPlayer> players) {
        LocalPlayers local = new LocalPlayers();
        for (OppedPlayer player : players) {
            local.namesByUuid.put(player.getUuid(), player.getName());
        }
        return local;
    }

    boolean contains(UUID uuid) {
        return namesByUuid.containsKey(uuid.toString());
    }

    /** Whether the player is in the file without a name, and the database has one. */
    boolean lacksName(UUID uuid, String databaseName) {
        return contains(uuid) && !hasName(namesByUuid.get(uuid.toString())) && hasName(databaseName);
    }

    static boolean hasName(String name) {
        return name != null && !name.trim().isEmpty();
    }
}
