package net.rmnad.core.sync;

import net.rmnad.core.callbacks.IServerControl;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The test thread plays the main thread. */
class MainThreadServerControlTest {

    private final List<String> applied = new ArrayList<>();
    private final Queue<Runnable> mainThreadTasks = new ArrayDeque<>();
    private long nanosPerChange = 0;

    private final IServerControl target = (IServerControl) Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{IServerControl.class}, (proxy, method, args) -> {
                long end = System.nanoTime() + nanosPerChange;
                while (System.nanoTime() < end) Thread.yield();
                applied.add(method.getName() + " " + args[0]);
                return null;
            });
    private final MainThreadServerControl control = new MainThreadServerControl(target, mainThreadTasks::add);

    @Test
    void changesFromSyncThreadUseOneMainThreadTask() throws Exception {
        fromSyncThread(() -> {
            control.addBannedIp("10.0.0.1", null);
            control.removeBannedIp("10.0.0.2");
        });
        assertEquals(Collections.emptyList(), applied);
        assertTrue(control.hasPendingChanges());
        assertEquals(1, mainThreadTasks.size());

        mainThreadTasks.remove().run();
        assertEquals(Arrays.asList("addBannedIp 10.0.0.1", "removeBannedIp 10.0.0.2"), applied);
        assertFalse(control.hasPendingChanges());
        assertEquals(0, mainThreadTasks.size());
    }

    @Test
    void slowChangesContinueInAnotherTaskUntilAllAreApplied() throws Exception {
        nanosPerChange = MainThreadChanges.MAX_NANOS_PER_TICK;
        fromSyncThread(() -> {
            control.addBannedIp("10.0.0.1", null);
            control.addBannedIp("10.0.0.2", null);
        });

        mainThreadTasks.remove().run();
        assertEquals(1, applied.size());
        while (!mainThreadTasks.isEmpty()) mainThreadTasks.remove().run();
        assertEquals(2, applied.size());
        assertFalse(control.hasPendingChanges());
    }

    @Test
    void changeOnTheMainThreadRunsNow() {
        control.addBannedIp("10.0.0.1", null);

        assertEquals(Collections.singletonList("addBannedIp 10.0.0.1"), applied);
        assertEquals(0, mainThreadTasks.size());
    }

    private static void fromSyncThread(Runnable action) throws InterruptedException {
        Thread thread = new Thread(action);
        thread.start();
        thread.join();
    }
}
