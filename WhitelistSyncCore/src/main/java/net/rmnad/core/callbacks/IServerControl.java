package net.rmnad.core.callbacks;

import java.util.UUID;

public interface IServerControl {
    void addWhitelistPlayer(UUID uuid, String name);
    void removeWhitelistPlayer(UUID uuid, String name);
    void addOpPlayer(UUID uuid, String name);
    void removeOpPlayer(UUID uuid, String name);

    /** Sets the name of a player who is already opped, but saved without one. */
    default void restoreOpPlayerName(UUID uuid, String name) {
        addOpPlayer(uuid, name);
    }

    void addBannedPlayer(UUID uuid, String name, String reason);
    void removeBannedPlayer(UUID uuid, String name);

    void addBannedIp(String ip, String reason);
    void removeBannedIp(String ip);

    void checkWhitelistEnabled();
    void versionCheck();

    /**
     * Whether changes from earlier calls are still being applied. The server's list files
     * may be half-written until then. Always false when the methods above apply right away.
     */
    default boolean hasPendingChanges() {
        return false;
    }
}
