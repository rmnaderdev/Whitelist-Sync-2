package net.rmnad.core.sync;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The test thread plays the main thread. */
class MainThreadChangesTest {

    private final MainThreadChanges changes = new MainThreadChanges();
    private final List<String> applied = new ArrayList<>();

    @Test
    void changesFromOtherThreadsWaitForTheNextTick() throws Exception {
        fromSyncThread(() -> {
            changes.apply("op:a", () -> applied.add("a"));
            changes.apply("op:b", () -> applied.add("b"));
        });
        assertEquals(Collections.emptyList(), applied);

        changes.applyPending();
        assertEquals(Arrays.asList("a", "b"), applied);
    }

    @Test
    void onlyTheLatestChangeOfAnEntryIsApplied() throws Exception {
        fromSyncThread(() -> {
            changes.apply("op:a", () -> applied.add("op"));
            changes.apply("op:a", () -> applied.add("deop"));
        });

        changes.applyPending();
        assertEquals(Collections.singletonList("deop"), applied);
    }

    @Test
    void changeOnTheMainThreadRunsNowAndReplacesThePendingOne() throws Exception {
        fromSyncThread(() -> changes.apply("op:a", () -> applied.add("old")));

        changes.apply("op:a", () -> applied.add("new"));
        changes.applyPending();

        assertEquals(Collections.singletonList("new"), applied);
    }

    @Test
    void slowChangesAreSpreadOverTicks() throws Exception {
        fromSyncThread(() -> {
            for (String name : Arrays.asList("a", "b")) {
                changes.apply("op:" + name, () -> {
                    long end = System.nanoTime() + MainThreadChanges.MAX_NANOS_PER_TICK;
                    while (System.nanoTime() < end) Thread.yield();
                    applied.add(name);
                });
            }
        });

        changes.applyPending();
        assertEquals(Collections.singletonList("a"), applied);
        changes.applyPending();
        assertEquals(Arrays.asList("a", "b"), applied);
    }

    @Test
    void changesArePendingUntilTheLastOneHasFinished() throws Exception {
        assertFalse(changes.hasPending());
        List<Boolean> pendingWhileRunning = new ArrayList<>();
        fromSyncThread(() -> changes.apply("op:a", () -> pendingWhileRunning.add(changes.hasPending())));
        assertTrue(changes.hasPending());

        changes.applyPending();
        assertEquals(Collections.singletonList(true), pendingWhileRunning);
        assertFalse(changes.hasPending());
    }

    @Test
    void failingChangeDoesNotStopTheOthers() throws Exception {
        fromSyncThread(() -> {
            changes.apply("op:a", () -> { throw new IllegalStateException("test"); });
            changes.apply("op:b", () -> applied.add("b"));
        });

        changes.applyPending();
        changes.applyPending();
        assertEquals(Collections.singletonList("b"), applied);
    }

    private static void fromSyncThread(Runnable action) throws InterruptedException {
        Thread thread = new Thread(action);
        thread.start();
        thread.join();
    }
}
