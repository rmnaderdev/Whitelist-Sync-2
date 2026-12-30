package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.Log;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Turns (uuid, name) pairs from the sync database into OfflinePlayers that keep both.
 *
 * The Bukkit API can only look a player up by one of the two. By UUID, a player who never
 * joined this server has no name, and is saved to whitelist.json/ops.json without one. By
 * name, the server asks Mojang, which blocks servers that look up hundreds of players.
 *
 * CraftServer itself has a public getOfflinePlayer overload that takes a complete profile
 * and looks nothing up. The profile class differs between server versions, so the overload
 * is found by its shape: its one parameter can be constructed from a UUID and a name.
 */
final class OfflinePlayerResolver {

    // Both null when this server has no such overload.
    private static Method byProfile;
    private static Constructor<?> newProfile;

    static {
        for (Method method : Bukkit.getServer().getClass().getMethods()) {
            if (!method.getName().equals("getOfflinePlayer") || method.getParameterTypes().length != 1) continue;
            try {
                newProfile = method.getParameterTypes()[0].getConstructor(UUID.class, String.class);
                byProfile = method;
                break;
            } catch (NoSuchMethodException ignored) {
                // The overloads of the Bukkit API, which take a String or a UUID.
            }
        }
        if (byProfile == null) {
            Log.warning("This server can't create players from a UUID and name. Names of synced players are looked up at Mojang instead.");
        }
    }

    private OfflinePlayerResolver() {}

    /** Can block on a Mojang lookup on servers without the overload, so never call it on the main thread. */
    static OfflinePlayer resolve(UUID uuid, String name) {
        if (name == null || name.isEmpty()) {
            return Bukkit.getOfflinePlayer(uuid);
        }
        if (byProfile != null) {
            try {
                return (OfflinePlayer) byProfile.invoke(Bukkit.getServer(), newProfile.newInstance(uuid, name));
            } catch (ReflectiveOperationException e) {
                Log.error("Could not create a player from " + name + " (" + uuid + "), looking up the name instead.", e);
            }
        }
        return lookUp(uuid, name);
    }

    private static OfflinePlayer lookUp(UUID uuid, String name) {
        @SuppressWarnings("deprecation")
        OfflinePlayer byName = Bukkit.getOfflinePlayer(name);
        if (uuid.equals(byName.getUniqueId())) {
            return byName;
        }
        Log.warning("Could not resolve a complete profile for " + name + " (" + uuid + "), so it is saved without a name.");
        return Bukkit.getOfflinePlayer(uuid);
    }
}
