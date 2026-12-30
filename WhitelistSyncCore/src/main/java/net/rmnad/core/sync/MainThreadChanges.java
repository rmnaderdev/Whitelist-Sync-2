package net.rmnad.core.sync;

import net.rmnad.core.Log;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Applies changes from the sync database on the server's main thread, for platforms whose
 * player lists are not thread-safe. The core calls in from its sync threads.
 *
 * Never waits for the main thread: the caller can hold the sync service's lock, and the
 * main thread needs that lock when it handles a command, so waiting freezes the server.
 */
public final class MainThreadChanges {

    // The server rewrites the whole list file for every change, so thousands of changes
    // in one tick would stall it for many seconds.
    static final long MAX_NANOS_PER_TICK = TimeUnit.MILLISECONDS.toNanos(10);

    private final Thread mainThread = Thread.currentThread();

    // Only the latest change per entry, so an old change can't undo a newer one.
    // Guarded by its own lock, which is never held while a change runs.
    private final Map<String, Runnable> pending = new LinkedHashMap<>();
    // Whether a change taken from the queue may still be running. Same lock.
    private boolean applying;

    /** Must be created on the main thread. */
    public MainThreadChanges() {}

    /**
     * Runs the change now when called on the main thread, otherwise on a later tick.
     *
     * @param entry what is changed, such as "op:" and a UUID; replaces a pending change with the same entry
     * @return whether the change ran now
     */
    public boolean apply(String entry, Runnable change) {
        if (Thread.currentThread() != mainThread) {
            synchronized (pending) {
                pending.put(entry, change);
            }
            return false;
        }
        synchronized (pending) {
            pending.remove(entry);
        }
        run(change);
        return true;
    }

    /** For {@link net.rmnad.core.callbacks.IServerControl#hasPendingChanges()}. */
    public boolean hasPending() {
        synchronized (pending) {
            return applying || !pending.isEmpty();
        }
    }

    /** Applies pending changes until this tick's time is used up. Call once per tick on the main thread. */
    public void applyPending() {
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
