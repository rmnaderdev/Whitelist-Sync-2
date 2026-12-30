package net.rmnad.e2e;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** The four lists the mod syncs: vanilla commands, server file and database table of each. */
enum SyncedList {
    WHITELIST("whitelist add %s", "whitelist remove %s", "whitelist.json", "whitelist", "whitelisted"),
    OPS("op %s", "deop %s", "ops.json", "op", "isOp"),
    BANNED_PLAYERS("ban %s", "pardon %s", "banned-players.json", "bannedPlayers", "banned"),
    BANNED_IPS("ban-ip %s", "pardon-ip %s", "banned-ips.json", "bannedIps", "banned");

    private final String addCommand;
    private final String removeCommand;
    final String file;
    private final String table;
    private final String activeColumn;

    SyncedList(String addCommand, String removeCommand, String file, String table, String activeColumn) {
        this.addCommand = addCommand;
        this.removeCommand = removeCommand;
        this.file = file;
        this.table = table;
        this.activeColumn = activeColumn;
    }

    String addCommand(String entry) {
        return String.format(addCommand, entry);
    }

    String removeCommand(String entry) {
        return String.format(removeCommand, entry);
    }

    /**
     * An entry unique to this list and the given test number. Names are lowercase because
     * an offline-mode server lowercases names it can't resolve; IPs are from a
     * documentation-only range.
     */
    String entry(int test) {
        return this == BANNED_IPS ? "203.0.113." + test : "e2e_" + ordinal() + "_" + test;
    }

    /** Whether the entry is active in the database, or null when it has no row. */
    Boolean databaseState(Connection connection, String entry) throws SQLException {
        // By name, not UUID: the server may ask Mojang first, and a name that belongs to
        // a real account then gets that account's UUID.
        String sql = "SELECT " + activeColumn + " FROM " + table + " WHERE " + keyColumn() + " = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entry);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getBoolean(1) : null;
            }
        }
    }

    /** With the UUID an offline-mode server derives from the name. */
    void insert(Connection connection, String entry) throws SQLException {
        insert(connection, entry, UUID.nameUUIDFromBytes(("OfflinePlayer:" + entry).getBytes(StandardCharsets.UTF_8)));
    }

    void insert(Connection connection, String entry, UUID uuid) throws SQLException {
        boolean isIp = this == BANNED_IPS;
        String sql = "INSERT INTO " + table + "(" + keyColumn() + ", " + activeColumn + (isIp ? "" : ", uuid")
                + ") VALUES (?, true" + (isIp ? "" : ", ?") + ")";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entry);
            if (!isIp) {
                statement.setString(2, uuid.toString());
            }
            statement.executeUpdate();
        }
    }

    void deactivate(Connection connection, String entry) throws SQLException {
        execute(connection, "UPDATE " + table + " SET " + activeColumn + " = false WHERE " + keyColumn() + " = ?", entry);
    }

    void rename(Connection connection, UUID uuid, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("UPDATE " + table + " SET name = ? WHERE uuid = ?")) {
            statement.setString(1, name);
            statement.setString(2, uuid.toString());
            statement.executeUpdate();
        }
    }

    void delete(Connection connection, String entry) throws SQLException {
        execute(connection, "DELETE FROM " + table + " WHERE " + keyColumn() + " = ?", entry);
    }

    private String keyColumn() {
        return this == BANNED_IPS ? "ip" : "name";
    }

    private static void execute(Connection connection, String sql, String entry) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entry);
            statement.executeUpdate();
        }
    }
}
