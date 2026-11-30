package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.callbacks.IServerControl;

public class WhitelistSync2PaperPlugin extends AbstractWhitelistSyncPlugin {

    @Override
    protected IServerControl createServerControl() {
        return new PaperServerControl(this);
    }
}
