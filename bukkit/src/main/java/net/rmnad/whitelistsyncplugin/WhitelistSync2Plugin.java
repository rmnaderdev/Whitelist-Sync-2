package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.callbacks.IServerControl;

public class WhitelistSync2Plugin extends AbstractWhitelistSyncPlugin {

    @Override
    protected IServerControl createServerControl() {
        return new BukkitServerControl(this);
    }
}
