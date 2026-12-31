// --- about start ---
// desc: Tests the per-thread level count: balance, the limit boundary, restore after a failure,
//     idle after the outermost leave, and independence of two overlapping threads.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonTooDeepException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class JsonDepthTest {

    private static final int LIMIT = 3;
    private static final long WAIT_SECONDS = 10;

    @AfterEach
    void drain() {
        while (!JsonDepth.isIdle()) {
            JsonDepth.leave();
        }
    }

    @Test
    void threadStartsIdle() {
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void enterAndLeaveBalanceToIdle() {
        JsonDepth.enter(LIMIT);
        JsonDepth.enter(LIMIT);
        assertFalse(JsonDepth.isIdle());

        JsonDepth.leave();
        assertFalse(JsonDepth.isIdle());
        JsonDepth.leave();

        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void limitLevelsPass() {
        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.enter(LIMIT);
        }

        assertFalse(JsonDepth.isIdle());
    }

    @Test
    void oneLevelPastTheLimitFailsWithCodeAndContext() {
        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.enter(LIMIT);
        }

        DiwanContractsJsonTooDeepException error =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> JsonDepth.enter(LIMIT));

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, error.errorCode());
        assertEquals(Map.of("depth", LIMIT + 1, "limit", LIMIT), error.context());
    }

    @Test
    void failedEnterLeavesTheCountAsItWas() {
        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.enter(LIMIT);
        }
        assertThrows(DiwanContractsJsonTooDeepException.class, () -> JsonDepth.enter(LIMIT));
        assertThrows(DiwanContractsJsonTooDeepException.class, () -> JsonDepth.enter(LIMIT));

        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.leave();
        }

        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void failedEnterOnAnIdleThreadLeavesItIdle() {
        assertThrows(DiwanContractsJsonTooDeepException.class, () -> JsonDepth.enter(0));

        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void goodCallSucceedsAfterAFailedOne() {
        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.enter(LIMIT);
        }
        assertThrows(DiwanContractsJsonTooDeepException.class, () -> JsonDepth.enter(LIMIT));
        for (int level = 1; level <= LIMIT; level++) {
            JsonDepth.leave();
        }

        assertDoesNotThrow(() -> JsonDepth.enter(LIMIT));
    }

    @Test
    void twoOverlappingThreadsKeepSeparateCounts() throws InterruptedException {
        CountDownLatch bothEntered = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread first = worker(LIMIT, bothEntered, release, failure);
        Thread second = worker(1, bothEntered, release, failure);

        first.start();
        second.start();
        boolean overlapped = bothEntered.await(WAIT_SECONDS, TimeUnit.SECONDS);
        release.countDown();
        first.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS));
        second.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS));

        assertTrue(overlapped, "both threads should hold their levels at the same time");
        assertFalse(first.isAlive(), "first thread did not finish");
        assertFalse(second.isAlive(), "second thread did not finish");
        assertNull(failure.get());
        assertTrue(JsonDepth.isIdle());
    }

    private static Thread worker(
            int levels,
            CountDownLatch entered,
            CountDownLatch release,
            AtomicReference<Throwable> failure) {
        Thread thread = new Thread(() -> {
            try {
                for (int level = 1; level <= levels; level++) {
                    JsonDepth.enter(LIMIT);
                }
                entered.countDown();
                if (!release.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("release timed out");
                }
                for (int level = 1; level <= levels; level++) {
                    JsonDepth.leave();
                }
                if (!JsonDepth.isIdle()) {
                    throw new IllegalStateException("thread not idle after its outermost leave");
                }
            } catch (Throwable error) {
                failure.compareAndSet(null, error);
                entered.countDown();
            }
        });
        thread.setDaemon(true);
        return thread;
    }
}
