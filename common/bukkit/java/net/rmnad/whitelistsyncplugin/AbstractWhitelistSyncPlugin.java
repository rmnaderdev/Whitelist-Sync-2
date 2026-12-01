package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.Log;
import net.rmnad.core.WhitelistSyncCore;
import net.rmnad.core.callbacks.IServerControl;
import net.rmnad.core.logging.LogMessages;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

// Shared plugin wiring for the bukkit/paper modules — the only per-module
// difference is which IServerControl implementation gets created.
public abstract class AbstractWhitelistSyncPlugin extends JavaPlugin {

    protected abstract IServerControl createServerControl();

    @Override
    public void onEnable() {
        Log.setLogger(new BukkitLogger(getLogger()));
        Log.info(LogMessages.HELLO_MESSAGE);

        getServer().getPluginManager().registerEvents(new CommandListener(), this);

        WhitelistSyncCommand wlCommand = new WhitelistSyncCommand();
        PluginCommand wl = getCommand("wl");
        if (wl != null) {
            wl.setExecutor(wlCommand);
            wl.setTabCompleter(wlCommand);
        }

        // Plugins keep their config in plugins/<name>/ rather than config/.
        WhitelistSyncCore.LoadConfig(getDataFolder());
        WhitelistSyncCore.SetupWhitelistSync(createServerControl());
    }

    @Override
    public void onDisable() {
        WhitelistSyncCore.ShutdownWhitelistSync();
    }
}
