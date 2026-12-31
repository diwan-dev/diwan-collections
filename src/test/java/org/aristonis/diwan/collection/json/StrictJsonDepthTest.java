// --- about start ---
// desc: Tests the depth limit of the strict JSON encoder: the 512 boundary, self-holding
//     collections and Arrayables, a Jsonable that re-encodes through a new instance, restore
//     after a failure, idle after the outermost call, pretty mode, and two overlapping threads.
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.aristonis.diwan.contracts.error.DiwanContractsErrorCode;
import org.aristonis.diwan.contracts.support.Arrayable;
import org.aristonis.diwan.contracts.support.JsonEncoder;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.aristonis.diwan.contracts.support.exception.DiwanContractsJsonTooDeepException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class StrictJsonDepthTest {

    private static final int LIMIT = 512;
    private static final int SHALLOW = 100;
    private static final long WAIT_SECONDS = 10;

    private final StrictJsonEncoder encoder = new StrictJsonEncoder();

    @AfterEach
    void drain() {
        while (!JsonDepth.isIdle()) {
            JsonDepth.leave();
        }
    }

    @Test
    void maxDepthIsTheContractDefault() {
        assertEquals(LIMIT, encoder.maxDepth());
    }

    @Test
    void listNestedAtTheLimitEncodes() {
        String text = encoder.encode(JsonFixtures.deepList(LIMIT));

        assertEquals(2 * LIMIT + 1, text.length());
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void listOneLevelPastTheLimitFails() {
        DiwanContractsJsonTooDeepException e =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> encoder.encode(JsonFixtures.deepList(LIMIT + 1)));

        assertTooDeep(e);
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void mapOneLevelPastTheLimitFails() {
        DiwanContractsJsonTooDeepException e =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> encoder.encode(JsonFixtures.deepMap(LIMIT + 1)));

        assertTooDeep(e);
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void mapNestedAtTheLimitEncodes() {
        assertDoesNotThrow(() -> encoder.encode(JsonFixtures.deepMap(LIMIT)));
    }

    @Test
    void prettyModeFollowsTheSameLimit() {
        assertDoesNotThrow(() -> encoder.encodePretty(JsonFixtures.deepList(LIMIT)));
        assertDoesNotThrow(() -> encoder.encodePretty(JsonFixtures.deepMap(LIMIT)));

        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encodePretty(JsonFixtures.deepList(LIMIT + 1))));
        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encodePretty(JsonFixtures.deepMap(LIMIT + 1))));
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void mapHoldingItselfEndsInTooDeep() {
        Map<String, Object> self = new LinkedHashMap<>();
        self.put("self", self);

        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encode(self)));
        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encodePretty(self)));
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void listHoldingItselfEndsInTooDeep() {
        List<Object> self = new ArrayList<>();
        self.add(self);

        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encode(self)));
        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encodePretty(self)));
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void arrayableReturningAMapHoldingItselfEndsInTooDeep() {
        SelfHoldingArrayable self = new SelfHoldingArrayable();

        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encode(self)));
        assertTooDeep(assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encodePretty(self)));
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void jsonableReEncodingThroughANewInstanceEndsInTooDeep() {
        Jsonable self = new SelfReferencing();

        DiwanContractsJsonTooDeepException e =
                assertThrows(DiwanContractsJsonTooDeepException.class,
                        () -> encoder.encode(Collections.singletonList(self)));

        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, e.errorCode());
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void goodCallSucceedsAfterAFailedCallOnTheSameThread() {
        assertThrows(DiwanContractsJsonTooDeepException.class,
                () -> encoder.encode(JsonFixtures.deepList(LIMIT + 1)));
        assertTrue(JsonDepth.isIdle());

        String text = encoder.encode(JsonFixtures.deepList(LIMIT));

        assertEquals(2 * LIMIT + 1, text.length());
        assertTrue(JsonDepth.isIdle());
    }

    @Test
    void twoThreadsEncodeAtTheSameTime() throws InterruptedException {
        CountDownLatch bothInside = new CountDownLatch(2);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<Boolean> idleAfter = new AtomicReference<>(Boolean.TRUE);
        Runnable work = () -> {
            try {
                Jsonable waiting = new RendezvousJsonable(bothInside);
                List<Object> value = new ArrayList<>(JsonFixtures.deepList(SHALLOW));
                value.add(waiting);
                encoder.encode(value);
                if (!JsonDepth.isIdle()) {
                    idleAfter.set(Boolean.FALSE);
                }
            } catch (Throwable t) {
                failure.compareAndSet(null, t);
            }
        };
        Thread first = new Thread(work, "depth-1");
        Thread second = new Thread(work, "depth-2");

        first.start();
        second.start();
        first.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS));
        second.join(TimeUnit.SECONDS.toMillis(WAIT_SECONDS));
        boolean finished = !first.isAlive() && !second.isAlive();
        if (!finished) {
            first.interrupt();
            second.interrupt();
        }

        assertTrue(finished, "a worker thread did not finish in time");
        assertNull(failure.get());
        assertEquals(Boolean.TRUE, idleAfter.get());
        assertEquals(0, bothInside.getCount());
    }

    private static void assertTooDeep(DiwanContractsJsonTooDeepException e) {
        assertEquals(DiwanContractsErrorCode.JSON_TOO_DEEP, e.errorCode());
        assertEquals(LIMIT, e.context().get("limit"));
        Object depth = e.context().get("depth");
        assertTrue(depth instanceof Integer && (Integer) depth > LIMIT,
                "depth must be above the limit but was " + depth);
    }

    /** An Arrayable whose map holds the Arrayable itself. */
    private static final class SelfHoldingArrayable implements Arrayable<String, Object> {

        @Override
        public Map<String, Object> toMap() {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("self", this);
            return map;
        }
    }

    /** A Jsonable that writes itself again, as a list, through a new encoder instance. */
    private static final class SelfReferencing implements Jsonable {

        @Override
        public String toJson() {
            return toJson(new StrictJsonEncoder());
        }

        @Override
        public String toJson(JsonEncoder enc) {
            return new StrictJsonEncoder().encode(Collections.singletonList(this));
        }
    }

    /** A Jsonable that waits until both threads reached it, so their counts overlap. */
    private static final class RendezvousJsonable implements Jsonable {

        private final CountDownLatch bothInside;

        RendezvousJsonable(CountDownLatch bothInside) {
            this.bothInside = bothInside;
        }

        @Override
        public String toJson() {
            bothInside.countDown();
            try {
                if (!bothInside.await(WAIT_SECONDS, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("the other thread never arrived");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while waiting", e);
            }
            return "0";
        }
    }
}
