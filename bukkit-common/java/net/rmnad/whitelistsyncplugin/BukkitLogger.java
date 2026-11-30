package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.WhitelistSyncLogger;

import java.util.logging.Level;
import java.util.logging.Logger;

// Ideas borrowed from Dynmap's Logging implementation
public class BukkitLogger implements WhitelistSyncLogger {

    private final Logger logger;

    public BukkitLogger(Logger logger) {
        this.logger = logger;
    }

    @Override
    public void info(String msg) {
        logger.info(msg);
    }

    @Override
    public void debug(String msg) {
        logger.info(msg);
    }

    @Override
    public void error(Throwable e) {
        logger.log(Level.SEVERE, "Exception occurred", e);
    }

    @Override
    public void error(String msg) {
        logger.severe(msg);
    }

    @Override
    public void error(String msg, Throwable e) {
        logger.log(Level.SEVERE, msg, e);
    }

    @Override
    public void warning(String msg) {
        logger.warning(msg);
    }

    @Override
    public void warning(String msg, Throwable e) {
        logger.log(Level.WARNING, msg, e);
    }
}
