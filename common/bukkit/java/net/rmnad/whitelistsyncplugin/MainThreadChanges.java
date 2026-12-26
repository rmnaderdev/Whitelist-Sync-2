package net.rmnad.whitelistsyncplugin;

import net.rmnad.core.Log;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Applies changes from the sync database on the main thread, since the Bukkit API is
 * not thread-safe and the core calls in from its sync threads.
 *
 * Never waits for the main thread: the caller can hold the sync service's lock, and the
 * main thread needs that lock when it handles a command, so waiting freezes the server.
 */
final class MainThreadChanges {

    // The server rewrites the whole list file for every change, so thousands of changes
    // in one tick would stall it for many seconds.
    private static final long MAX_NANOS_PER_TICK = TimeUnit.MILLISECONDS.toNanos(10);

    // Only the latest change per entry, so an old change can't undo a newer one.
    // Guarded by its own lock, which is never held while a change runs.
    private final Map<String, Runnable> pending = new LinkedHashMap<>();
    // Whether a change taken from the queue may still be running. Same lock.
    private boolean applying;

    /** Must be created while the plugin is enabled. Bukkit stops the task on disable. */
    MainThreadChanges(Plugin plugin) {
        Bukkit.getScheduler().runTaskTimer(plugin, this::applyPending, 1L, 1L);
    }

    /**
     * Runs the change now on the main thread, otherwise soon after on a later tick.
     *
     * @param entry what is changed, such as "op:" and a UUID; replaces a pending change with the same entry
     */
    void apply(String entry, Runnable change) {
        if (!Bukkit.isPrimaryThread()) {
            synchronized (pending) {
                pending.put(entry, change);
            }
            return;
        }
        synchronized (pending) {
            pending.remove(entry);
        }
        run(change);
    }

    boolean hasPending() {
        synchronized (pending) {
            return applying || !pending.isEmpty();
        }
    }

    private void applyPending() {
        long start = System.nanoTime();
        Runnable change;
        while ((change = next()) != null) {
            run(change);
            if (System.nanoTime() - start >= MAX_NANOS_PER_TICK) return;
        }
    }

    private Runnable next() {
        synchronized (pending) {
            Iterator<Runnable> changes = pending.values().iterator();
            applying = changes.hasNext();
            if (!applying) return null;
            Runnable change = changes.next();
            changes.remove();
            return change;
        }
    }

    private static void run(Runnable change) {
        try {
            change.run();
        } catch (RuntimeException e) {
            Log.error("Error applying a synced change to the server", e);
        }
    }
}
