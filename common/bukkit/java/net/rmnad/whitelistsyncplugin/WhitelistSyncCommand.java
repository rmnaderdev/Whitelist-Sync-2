package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.sync.SyncCommands;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /wl command — thin wrapper around the shared SyncCommands implementation.
 */
public class WhitelistSyncCommand implements CommandExecutor, TabCompleter {

    private static final String USAGE = "Usage: /wl <sync|push|restart> [whitelist|ops|banned-players|banned-ips]";
    private static final List<String> SUBCOMMANDS = Arrays.asList("sync", "push", "restart");
    private static final List<String> LISTS = Arrays.asList("whitelist", "ops", "banned-players", "banned-ips");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(USAGE);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "sync":
            case "push":
                if (args.length < 2) {
                    List<SyncCommands.Result> results = "sync".equals(sub) ? SyncCommands.syncAll() : SyncCommands.pushAll();
                    results.forEach(result -> sender.sendMessage(result.getMessage()));
                    return true;
                }
                sender.sendMessage(runListCommand(sub, args[1]));
                return true;
            case "restart":
                SyncCommands.restart();
                sender.sendMessage("Whitelist sync thread restarted.");
                return true;
            default:
                sender.sendMessage(USAGE);
                return true;
        }
    }

    private String runListCommand(String sub, String list) {
        SyncCommands.Result result;
        switch (list.toLowerCase(Locale.ROOT)) {
            case "whitelist":
                result = "sync".equals(sub) ? SyncCommands.syncWhitelist() : SyncCommands.pushWhitelist();
                break;
            case "ops":
                result = "sync".equals(sub) ? SyncCommands.syncOps() : SyncCommands.pushOps();
                break;
            case "banned-players":
                result = "sync".equals(sub) ? SyncCommands.syncBannedPlayers() : SyncCommands.pushBannedPlayers();
                break;
            case "banned-ips":
                result = "sync".equals(sub) ? SyncCommands.syncBannedIps() : SyncCommands.pushBannedIps();
                break;
            default:
                return USAGE;
        }
        return result.getMessage();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> candidates = args.length == 1 ? SUBCOMMANDS
                : (args.length == 2 && !"restart".equalsIgnoreCase(args[0]) ? LISTS : new ArrayList<>());
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String candidate : candidates) {
            if (candidate.startsWith(prefix)) matches.add(candidate);
        }
        return matches;
    }
}
