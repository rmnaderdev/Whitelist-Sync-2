package net.rmnad.core.models;

import java.util.UUID;

/**
 * Platform-neutral reference to a player (uuid + name). Platform modules map
 * their native player/profile types to this before calling SyncActions.
 */
public class PlayerRef {

    private final UUID uuid;
    private final String name;

    public PlayerRef(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }
}
