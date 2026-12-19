// --- about start ---
// desc: Tests that building a lazy view reads nothing, rejects null arguments and never closes a non-closeable source.
// outline: buildingReadsNothing, nullArguments, nonCloseableSource
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class LazyEnumerableBuildTest {

    private static final List<String> ITEMS = List.of("a", "b", "c");

    @Test
    void fromReadsNothingWhenBuilt() {
        PullCountingIterable<String> source = new PullCountingIterable<>(ITEMS);

        LazyEnumerable<String> view = LazyEnumerable.from(source);

        assertNotNull(view);
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void fromNullThrowsNamingSource() {
        NullPointerException e =
                assertThrows(NullPointerException.class, () -> LazyEnumerable.from(null));
        assertTrue(e.getMessage().contains("source"));
    }

    @Test
    void everyStepReadsNothingAndCallsNoCallbackWhenBuilt() {
        AtomicInteger callbacks = new AtomicInteger();
        List<java.util.function.Function<LazyEnumerable<String>, LazyEnumerable<?>>> steps =
                List.of(v -> v.filter(x -> callbacks.incrementAndGet() > 0),
                        v -> v.reject(x -> callbacks.incrementAndGet() > 0),
                        v -> v.map(x -> callbacks.incrementAndGet()),
                        v -> v.flatMap(x -> {
                            callbacks.incrementAndGet();
                            return List.of(x);
                        }),
                        v -> v.tapEach(x -> callbacks.incrementAndGet()),
                        v -> v.concat(ITEMS), v -> v.take(2), v -> v.skip(1),
                        v -> v.takeWhile(x -> callbacks.incrementAndGet() > 0),
                        v -> v.takeUntil(x -> callbacks.incrementAndGet() > 0),
                        v -> v.skipWhile(x -> callbacks.incrementAndGet() > 0),
                        v -> v.skipUntil(x -> callbacks.incrementAndGet() > 0),
                        v -> v.keepOpen());
        assertEquals(13, steps.size());
        for (var step : steps) {
            PullCountingIterable<String> source = new PullCountingIterable<>(ITEMS);

            step.apply(LazyEnumerable.from(source));

            assertEquals(0, source.iteratorCalls());
            assertEquals(0, source.hasNextCalls());
            assertEquals(0, source.nextCalls());
        }
        assertEquals(0, callbacks.get());
    }

    @Test
    void chainOfAllStepsReadsNothingWhenBuilt() {
        PullCountingIterable<String> source = new PullCountingIterable<>(ITEMS);
        AtomicInteger callbacks = new AtomicInteger();

        LazyEnumerable<?> chain = LazyEnumerable.from(source)
                .filter(x -> callbacks.incrementAndGet() > 0)
                .reject(x -> callbacks.incrementAndGet() < 0)
                .tapEach(x -> callbacks.incrementAndGet())
                .skipWhile(x -> callbacks.incrementAndGet() < 0)
                .takeWhile(x -> callbacks.incrementAndGet() > 0)
                .concat(ITEMS).skip(1).take(4)
                .flatMap(x -> List.of(x)).map(x -> x + "!");

        assertNotNull(chain);
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
        assertEquals(0, callbacks.get());
    }

    @Test
    void stepsOnEmptySourceReadNothingWhenBuilt() {
        PullCountingIterable<String> source = new PullCountingIterable<>(List.of());

        LazyEnumerable.from(source).filter(x -> true).map(x -> x).take(1);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.hasNextCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void nullCallbacksThrowNamingTheParameterAndReadNothing() {
        PullCountingIterable<String> source = new PullCountingIterable<>(ITEMS);
        LazyEnumerable<String> view = LazyEnumerable.from(source);

        assertNpeNaming("test", () -> view.filter(null));
        assertNpeNaming("test", () -> view.reject(null));
        assertNpeNaming("mapper", () -> view.map(null));
        assertNpeNaming("mapper", () -> view.flatMap(null));
        assertNpeNaming("action", () -> view.tapEach(null));
        assertNpeNaming("items", () -> view.concat(null));
        assertNpeNaming("test", () -> view.takeWhile(null));
        assertNpeNaming("test", () -> view.takeUntil(null));
        assertNpeNaming("test", () -> view.skipWhile(null));
        assertNpeNaming("test", () -> view.skipUntil(null));
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void nonCloseableSourceIsReadWithoutCloseOrError() {
        PullCountingIterable<String> source = new PullCountingIterable<>(ITEMS);

        List<String> result = LazyEnumerable.from(source).map(x -> x + "1").toList();

        assertEquals(3, result.size());
        assertEquals(Arrays.asList("a1", "b1", "c1"), result);
        assertEquals(1, source.iteratorCalls());
    }

    @Test
    void closeableTypedAsIterableIsClosedOnce() {
        Iterable<String> source = new CloseCountingSource<>(ITEMS);

        List<String> result = LazyEnumerable.from(source).toList();

        assertEquals(3, result.size());
        assertEquals(Arrays.asList("a", "b", "c"), result);
        assertEquals(1, ((CloseCountingSource<String>) source).closeCount());
    }

    private static void assertNpeNaming(String name, Executable call) {
        NullPointerException e = assertThrows(NullPointerException.class, call);
        assertTrue(e.getMessage().contains(name));
    }
}
