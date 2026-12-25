package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.sync.SyncCommands;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

/**
 * /wl command — thin wrapper around the shared SyncCommands implementation.
 */
public class WhitelistSyncCommand implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        SyncCommands.execute(args).forEach(result -> sender.sendMessage(result.getMessage()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return SyncCommands.complete(args);
    }
}
