package net.rmnad.core.sync;

import net.rmnad.core.callbacks.IServerControl;

import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Makes the changes of another {@link IServerControl} run on the main thread, through
 * {@link MainThreadChanges}. For the mod loaders: Minecraft's player lists are plain
 * HashMaps, so only the main thread may change them.
 */
public final class MainThreadServerControl implements IServerControl {

    private final IServerControl target;
    private final Executor mainThread;
    private final MainThreadChanges changes = new MainThreadChanges();
    // Whether the main thread already has a task from us, so there is never more than one.
    private final AtomicBoolean scheduled = new AtomicBoolean();

    /**
     * Must be created on the main thread.
     *
     * @param mainThread runs tasks later on the main thread. Must keep working while an
     *                   empty server is paused (Minecraft 1.21.2+), which tick events do not.
     */
    public MainThreadServerControl(IServerControl target, Executor mainThread) {
        this.target = target;
        this.mainThread = mainThread;
    }

    private void apply(String entry, Runnable change) {
        if (!changes.apply(entry, change)) {
            schedule();
        }
    }

    private void schedule() {
        if (scheduled.compareAndSet(false, true)) {
            mainThread.execute(this::applyPending);
        }
    }

    // Applies one tick's worth, then lets the server continue before the next.
    private void applyPending() {
        scheduled.set(false);
        changes.applyPending();
        if (changes.hasPending()) {
            schedule();
        }
    }

    @Override
    public void addWhitelistPlayer(UUID uuid, String name) {
        apply("whitelist:" + uuid, () -> target.addWhitelistPlayer(uuid, name));
    }

    @Override
    public void removeWhitelistPlayer(UUID uuid, String name) {
        apply("whitelist:" + uuid, () -> target.removeWhitelistPlayer(uuid, name));
    }

    @Override
    public void addOpPlayer(UUID uuid, String name) {
        apply("op:" + uuid, () -> target.addOpPlayer(uuid, name));
    }

    @Override
    public void removeOpPlayer(UUID uuid, String name) {
        apply("op:" + uuid, () -> target.removeOpPlayer(uuid, name));
    }

    @Override
    public void addBannedPlayer(UUID uuid, String name, String reason) {
        apply("ban:" + uuid, () -> target.addBannedPlayer(uuid, name, reason));
    }

    @Override
    public void removeBannedPlayer(UUID uuid, String name) {
        apply("ban:" + uuid, () -> target.removeBannedPlayer(uuid, name));
    }

    @Override
    public void addBannedIp(String ip, String reason) {
        apply("ban-ip:" + ip, () -> target.addBannedIp(ip, reason));
    }

    @Override
    public void removeBannedIp(String ip) {
        apply("ban-ip:" + ip, () -> target.removeBannedIp(ip));
    }

    @Override
    public void checkWhitelistEnabled() {
        apply("whitelist-enabled", target::checkWhitelistEnabled);
    }

    // Changes nothing on the server, and waits for a web request.
    @Override
    public void versionCheck() {
        target.versionCheck();
    }

    @Override
    public boolean hasPendingChanges() {
        return changes.hasPending();
    }
}
