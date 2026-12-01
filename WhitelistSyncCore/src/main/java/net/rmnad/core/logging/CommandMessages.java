package net.rmnad.core.logging;

public class CommandMessages {

    // /wl command responses (shared by SyncCommands across all platforms)
    public static final String SERVICE_NOT_READY = "Whitelist service is not initialized, please check console for details.";
    public static final String SYNC_DB_ERROR = "Error syncing whitelist database, please check console for details.";
    public static final String PUSH_DB_ERROR = "Error pushing local whitelist to database, please check console for details.";
    public static final String SYNC_WHITELIST_OK = "Local whitelist up to date with database.";
    public static final String SYNC_OPS_OK = "Local op list up to date with database.";
    public static final String SYNC_BANNED_PLAYERS_OK = "Local banned players up to date with database.";
    public static final String SYNC_BANNED_IPS_OK = "Local banned ips up to date with database.";
    public static final String PUSH_WHITELIST_OK = "Pushed local whitelist to database.";
    public static final String PUSH_OPS_OK = "Pushed local op list to database.";
    public static final String PUSH_BANNED_PLAYERS_OK = "Pushed local banned players to database.";
    public static final String PUSH_BANNED_IPS_OK = "Pushed local banned ips to database.";

    public static String AddedToWhitelist(String playerName) {
        return String.format("Added %s to whitelist database.", playerName);
    }

    public static String AlreadyWhitelist(String playerName) {
        return String.format("%s is already whitelisted.", playerName);
    }

    public static String RemovedFromWhitelist(String playerName) {
        return String.format("Removed %s from whitelist database.", playerName);
    }

    public static String NotWhitelisted(String playerName) {
        return String.format("%s is not whitelisted.", playerName);
    }


    public static String AddedToOpList(String playerName) {
        return String.format("Opped %s in database.", playerName);
    }

    public static String AlreadyInOpList(String playerName) {
        return String.format("%s is already opped.", playerName);
    }

    public static String RemovedFromOpList(String playerName) {
        return String.format("Deopped %s from database.", playerName);
    }

    public static String NotInOpList(String playerName) {
        return String.format("%s is not opped.", playerName);
    }


    public static String BannedPlayer(String playerName) {
        return String.format("Banned %s in database.", playerName);
    }

    public static String AlreadyBanned(String playerName) {
        return String.format("%s is already banned.", playerName);
    }

    public static String UnbannedPlayer(String playerName) {
        return String.format("Unbanned %s from database.", playerName);
    }

    public static String NotBanned(String playerName) {
        return String.format("%s is not banned.", playerName);
    }

    public static String BannedIP(String ip) {
        return String.format("Banned IP %s in database.", ip);
    }

    public static String AlreadyBannedIP(String ip) {
        return String.format("IP %s is already banned.", ip);
    }

    public static String UnbannedIP(String ip) {
        return String.format("Unbanned IP %s from database.", ip);
    }

    public static String NotBannedIP(String ip) {
        return String.format("IP %s is not banned.", ip);
    }
}
