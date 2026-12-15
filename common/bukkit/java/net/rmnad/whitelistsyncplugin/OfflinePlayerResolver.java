package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.Log;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.UUID;

/**
 * Resolves (uuid, name) pairs from the sync database to complete OfflinePlayer
 * profiles.
 *
 * Bukkit.getOfflinePlayer(uuid) yields a profile with a null/empty name for
 * players who have never joined this server — which is the common case for a
 * sync target. Persisting that profile writes entries without a usable "name"
 * field to whitelist.json/ops.json, and those entries fail to parse when the
 * file is reloaded, silently dropping the player on restart. Resolution by
 * name may perform a blocking Mojang lookup, so this must only be called from
 * the core's background threads, never on the server thread.
 */
final class OfflinePlayerResolver {

    private OfflinePlayerResolver() {}

    static OfflinePlayer resolve(UUID uuid, String name) {
        OfflinePlayer player = Bukkit.getOfflinePlayer(uuid);
        if (player.getName() != null && !player.getName().isEmpty()) {
            // Known to this server (usercache or previous join) — complete profile.
            return player;
        }

        if (name != null && !name.isEmpty()) {
            // Deprecated because it is potentially blocking — acceptable here
            // since the core invokes IServerControl on its background threads.
            @SuppressWarnings("deprecation")
            OfflinePlayer byName = Bukkit.getOfflinePlayer(name);
            if (uuid.equals(byName.getUniqueId())) {
                return byName;
            }
            // Mismatch: the player was renamed (old names no longer resolve)
            // and the fallback offline-mode uuid does not match the real one.
            Log.warning("Could not resolve a complete profile for " + name + " (" + uuid + ") — renamed player or offline-mode mismatch; the entry may lose its name on restart.");
        }

        return player;
    }
}
