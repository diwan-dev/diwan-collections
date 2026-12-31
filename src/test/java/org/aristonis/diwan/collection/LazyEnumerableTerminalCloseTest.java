// --- about start ---
// desc: Tests when the new lazy members close an AutoCloseable source: one close at an early
//       stop or at the end, a throwing callback or source, close failures of each type and
//       keepOpen, for zip, chunk, sliding, chunkWhile, chunkBy and every new terminal.
// outline: closeTiming, plainSource, keepOpen*, callbackFailure*, stepIteratorAfterFailure,
//          sourceFailure*, closeFailure*, groupingStepsClose
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.FailingPassSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.LazyFixtures.ThrowingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsSourceCloseFailedException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

class LazyEnumerableTerminalCloseTest {

    private static final List<String> ONE = List.of("1");
    private static final List<String> THREE = List.of("1", "2", "3");
    private static final List<String> TWENTY = numbers(20);

    /** One member run over a source: what it gives, how many items it reads, what it throws. */
    private record Case(String name, List<String> items,
            Function<LazyEnumerable<String>, Object> run, Object result,
            Class<? extends Throwable> failure, int reads) {
    }

    private record Outcome(Object value, Throwable thrown) {
    }

    /** A member with a callback that throws; the calls counter shows how often it ran. */
    private interface Runner {
        Object run(LazyEnumerable<String> view, Throwable failure, AtomicInteger calls);
    }

    private record CallbackCase(String name, Runner runner) {
    }

    private static List<String> numbers(int count) {
        return IntStream.rangeClosed(1, count).mapToObj(Integer::toString).toList();
    }

    private static int n(String text) {
        return Integer.parseInt(text);
    }

    private static Case ok(String name, List<String> items, int reads,
            Function<LazyEnumerable<String>, Object> run, Object result) {
        return new Case(name, items, run, result, null, reads);
    }

    private static Case fails(String name, List<String> items, int reads,
            Function<LazyEnumerable<String>, Object> run, Class<? extends Throwable> failure) {
        return new Case(name, items, run, null, failure, reads);
    }

    private static <A> A boom(AtomicInteger calls, Throwable failure) {
        calls.incrementAndGet();
        if (failure instanceof Error error) {
            throw error;
        }
        throw (RuntimeException) failure;
    }

    private static List<Case> earlyCases() {
        return List.of(
                ok("findFirst(test)", TWENTY, 3,
                        v -> v.findFirst(x -> x.equals("3")), Optional.of("3")),
                ok("firstOrFail()", TWENTY, 1, v -> v.firstOrFail(), "1"),
                ok("firstOrFail(test)", TWENTY, 3, v -> v.firstOrFail(x -> x.equals("3")), "3"),
                fails("sole()", TWENTY, 2, v -> v.sole(),
                        DiwanCollectionsMultipleItemsFoundException.class),
                fails("sole(test)", TWENTY, 2, v -> v.sole(x -> n(x) > 0),
                        DiwanCollectionsMultipleItemsFoundException.class),
                ok("containsWhere", TWENTY, 3, v -> v.containsWhere(x -> x.equals("3")), true),
                ok("every", TWENTY, 3, v -> v.every(x -> n(x) < 3), false),
                ok("search", TWENTY, 3, v -> v.search(x -> x.equals("3")), OptionalLong.of(2)),
                ok("chunk.take", TWENTY, 4, v -> v.chunk(2).take(2).toList(),
                        List.of(List.of("1", "2"), List.of("3", "4"))),
                ok("sliding.take", TWENTY, 3, v -> v.sliding(2).take(2).toList(),
                        List.of(List.of("1", "2"), List.of("2", "3"))),
                ok("chunkWhile.take", TWENTY, 6,
                        v -> v.chunkWhile((x, run) -> n(x) % 3 != 0).take(2).toList(),
                        List.of(List.of("1", "2"), List.of("3", "4", "5"))),
                ok("chunkBy.take", TWENTY, 6,
                        v -> v.chunkBy(x -> n(x) / 3).take(2).toList(),
                        List.of(List.of("1", "2"), List.of("3", "4", "5"))),
                ok("chunk.findFirst", TWENTY, 3, v -> v.chunk(3).findFirst(),
                        Optional.of(List.of("1", "2", "3"))));
    }

    private static List<Case> endCases() {
        return List.of(
                ok("findFirst(none)", THREE, 3, v -> v.findFirst(x -> x.equals("9")),
                        Optional.empty()),
                fails("firstOrFail(none)", THREE, 3, v -> v.firstOrFail(x -> x.equals("9")),
                        DiwanCollectionsItemNotFoundException.class),
                ok("sole()", ONE, 1, v -> v.sole(), "1"),
                ok("sole(test)", THREE, 3, v -> v.sole(x -> x.equals("2")), "2"),
                fails("sole(none)", THREE, 3, v -> v.sole(x -> x.equals("9")),
                        DiwanCollectionsItemNotFoundException.class),
                ok("containsWhere(none)", THREE, 3, v -> v.containsWhere(x -> x.equals("9")),
                        false),
                ok("every(all)", THREE, 3, v -> v.every(x -> n(x) > 0), true),
                ok("search(none)", THREE, 3, v -> v.search(x -> x.equals("9")),
                        OptionalLong.empty()),
                ok("sum", THREE, 3, v -> v.sum(x -> n(x)), 6L),
                ok("sumDouble", THREE, 3, v -> v.sumDouble(x -> n(x)), 6.0),
                ok("sumDecimal(scale)", THREE, 3, v -> v.sumDecimal(x -> new BigDecimal(x), 2),
                        new BigDecimal("6.00")),
                ok("sumDecimal(scale, mode)", THREE, 3,
                        v -> v.sumDecimal(x -> new BigDecimal(x), 2, RoundingMode.DOWN),
                        new BigDecimal("6.00")),
                ok("avg", THREE, 3, v -> v.avg(x -> n(x)), OptionalDouble.of(2.0)),
                ok("min", THREE, 3, v -> v.<Integer>min(x -> n(x)), Optional.of(1)),
                ok("max", THREE, 3, v -> v.<Integer>max(x -> n(x)), Optional.of(3)),
                ok("reduce", THREE, 3, v -> v.reduce("", (a, x) -> a + x), "123"),
                ok("implode(glue)", THREE, 3, v -> v.implode("-"), "1-2-3"),
                ok("implode(text, glue)", THREE, 3, v -> v.implode(x -> x + x, "-"), "11-22-33"),
                ok("join", THREE, 3, v -> v.join(", ", " and "), "1, 2 and 3"),
                ok("zip", THREE, 3, v -> v.zip(List.of("a", "b", "c"), (x, y) -> x + y).toList(),
                        List.of("1a", "2b", "3c")),
                ok("chunk", THREE, 3, v -> v.chunk(2).toList(),
                        List.of(List.of("1", "2"), List.of("3"))),
                ok("sliding", THREE, 3, v -> v.sliding(2).toList(),
                        List.of(List.of("1", "2"), List.of("2", "3"))),
                ok("chunkWhile", THREE, 3,
                        v -> v.chunkWhile((x, run) -> !x.equals("2")).toList(),
                        List.of(List.of("1"), List.of("2", "3"))),
                ok("chunkBy", THREE, 3,
                        v -> v.chunkBy(x -> x.equals("1")).toList(),
                        List.of(List.of("1"), List.of("2", "3"))));
    }

    private static List<Case> allCases() {
        List<Case> all = new ArrayList<>(earlyCases());
        all.addAll(endCases());
        return all;
    }

    private static List<CallbackCase> callbackCases() {
        return List.of(
                new CallbackCase("findFirst", (v, f, c) -> v.findFirst(x -> boom(c, f))),
                new CallbackCase("firstOrFail", (v, f, c) -> v.firstOrFail(x -> boom(c, f))),
                new CallbackCase("sole", (v, f, c) -> v.sole(x -> boom(c, f))),
                new CallbackCase("containsWhere", (v, f, c) -> v.containsWhere(x -> boom(c, f))),
                new CallbackCase("every", (v, f, c) -> v.every(x -> boom(c, f))),
                new CallbackCase("search", (v, f, c) -> v.search(x -> boom(c, f))),
                new CallbackCase("sum", (v, f, c) -> v.sum(x -> boom(c, f))),
                new CallbackCase("sumDouble", (v, f, c) -> v.sumDouble(x -> boom(c, f))),
                new CallbackCase("sumDecimal", (v, f, c) -> v.sumDecimal(x -> boom(c, f), 2)),
                new CallbackCase("sumDecimal(mode)",
                        (v, f, c) -> v.sumDecimal(x -> boom(c, f), 2, RoundingMode.UP)),
                new CallbackCase("avg", (v, f, c) -> v.avg(x -> boom(c, f))),
                new CallbackCase("min", (v, f, c) -> v.<Integer>min(x -> boom(c, f))),
                new CallbackCase("max", (v, f, c) -> v.<Integer>max(x -> boom(c, f))),
                new CallbackCase("reduce", (v, f, c) -> v.reduce("", (a, x) -> boom(c, f))),
                new CallbackCase("implode", (v, f, c) -> v.implode(x -> boom(c, f), "-")),
                new CallbackCase("zip", (v, f, c) -> v.zip(THREE, (x, y) -> boom(c, f)).toList()),
                new CallbackCase("zipAll",
                        (v, f, c) -> v.zipAll(THREE, (x, y) -> boom(c, f)).toList()),
                new CallbackCase("chunkWhile",
                        (v, f, c) -> v.chunkWhile((x, run) -> boom(c, f)).toList()),
                new CallbackCase("chunkBy",
                        (v, f, c) -> v.chunkBy(x -> boom(c, f)).toList()));
    }

    private static List<Throwable> failures() {
        return List.of(new IllegalArgumentException("callback failed"),
                new AssertionError("callback failed"));
    }

    private static String label(String name, Throwable failure) {
        return name + " " + failure.getClass().getSimpleName();
    }

    private static Outcome attempt(Supplier<Object> run) {
        try {
            return new Outcome(run.get(), null);
        } catch (Throwable thrown) {
            return new Outcome(null, thrown);
        }
    }

    private static LazyEnumerable<String> view(Iterable<String> source, List<String> seen,
            boolean keepOpen) {
        LazyEnumerable<String> base = LazyEnumerable.from(source);
        if (keepOpen) {
            base = base.keepOpen();
        }
        return base.tapEach(seen::add);
    }

    private static void assertOutcome(Case member, Outcome outcome) {
        if (member.failure() != null) {
            assertInstanceOf(member.failure(), outcome.thrown(), member.name());
            return;
        }
        assertNull(outcome.thrown(), member.name());
        assertEquals(member.result(), outcome.value(), member.name());
    }

    private static void assertWrapped(Throwable thrown, IOException cause) {
        DiwanCollectionsSourceCloseFailedException error =
                assertInstanceOf(DiwanCollectionsSourceCloseFailedException.class, thrown);
        assertEquals(DiwanCollectionsErrorCode.SOURCE_CLOSE_FAILED, error.errorCode());
        assertEquals(ErrorKind.ENVIRONMENT, error.errorCode().kind());
        assertSame(cause, error.getCause());
    }

    // ---- close timing ----

    @TestFactory
    Stream<DynamicTest> everyMemberClosesOnceAtItsStopOrEnd() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            CloseCountingSource<String> source = new CloseCountingSource<>(member.items());
            List<String> seen = new ArrayList<>();

            Outcome outcome = attempt(() -> member.run().apply(view(source, seen, false)));

            assertOutcome(member, outcome);
            assertEquals(member.reads(), seen.size(), member.name());
            assertEquals(1, source.closeCount(), member.name());
        }));
    }

    @TestFactory
    Stream<DynamicTest> sourceThatIsNotAutoCloseableGivesNoError() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            PullCountingIterable<String> source = new PullCountingIterable<>(member.items());

            Outcome outcome = attempt(() -> member.run().apply(LazyEnumerable.from(source)));

            assertOutcome(member, outcome);
        }));
    }

    @Test
    void autoCloseableSourceTypedAsIterableIsClosed() {
        CloseCountingSource<String> closeable = new CloseCountingSource<>(THREE);
        Iterable<String> typed = closeable;

        String joined = LazyEnumerable.from(typed).implode("-");

        assertEquals("1-2-3", joined);
        assertEquals(1, closeable.closeCount());
    }

    @Test
    void emptySourceClosesOnceAtTheEndForEveryGroupingStep() {
        List<Function<LazyEnumerable<String>, Object>> steps = List.of(
                v -> v.chunk(2).toList(), v -> v.sliding(2).toList(),
                v -> v.chunkWhile((x, run) -> true).toList(),
                v -> v.chunkBy(x -> x).toList(),
                v -> v.zip(List.<String>of(), (x, y) -> x).toList(),
                v -> v.zipAll(List.<String>of(), (x, y) -> x).toList());

        for (Function<LazyEnumerable<String>, Object> step : steps) {
            CloseCountingSource<String> source = new CloseCountingSource<>(List.of());

            Object result = step.apply(LazyEnumerable.from(source));

            assertEquals(List.of(), result);
            assertEquals(1, source.closeCount());
        }
    }

    // ---- keepOpen ----

    @TestFactory
    Stream<DynamicTest> keepOpenNeverClosesAndLeavesTheSourceReadable() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            CloseCountingSource<String> source = new CloseCountingSource<>(member.items());
            List<String> independent = new ArrayList<>(member.items());
            List<String> seen = new ArrayList<>();

            Outcome outcome = attempt(() -> member.run().apply(view(source, seen, true)));

            assertOutcome(member, outcome);
            assertEquals(member.reads(), seen.size(), member.name());
            assertEquals(0, source.closeCount(), member.name());
            List<String> reread = new ArrayList<>();
            source.forEach(reread::add);
            assertEquals(independent, reread);
        }));
    }

    @Test
    void keepOpenSurvivesZipChunkSlidingAndChunkWhileBuiltAfterIt() {
        List<Function<LazyEnumerable<String>, Object>> steps = List.of(
                v -> v.zip(THREE, (x, y) -> x + y).toList(), v -> v.chunk(2).toList(),
                v -> v.sliding(2).toList(), v -> v.chunkWhile((x, run) -> true).toList(),
                v -> v.chunkBy(x -> x).toList());

        for (Function<LazyEnumerable<String>, Object> step : steps) {
            CloseCountingSource<String> source = new CloseCountingSource<>(THREE);

            Object result = step.apply(LazyEnumerable.from(source).keepOpen());

            assertFalse(((List<?>) result).isEmpty());
            assertEquals(0, source.closeCount());
        }
    }

    @Test
    void siblingChainWithoutKeepOpenClosesOnceWhileKeepOpenChainDoesNot() {
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
        LazyEnumerable<String> base = LazyEnumerable.from(source);

        List<?> kept = base.keepOpen().chunk(2).toList();

        assertEquals(2, kept.size());
        assertEquals(0, source.closeCount());
        List<?> sibling = base.chunk(2).toList();
        assertEquals(2, sibling.size());
        assertEquals(1, source.closeCount());
    }

    // ---- throwing callbacks ----

    @TestFactory
    Stream<DynamicTest> throwingCallbackClosesOnceAndRethrowsTheSameObject() {
        return callbackCases().stream().flatMap(member -> failures().stream()
                .map(failure -> dynamicTest(label(member.name(), failure),
                        () -> {
                            CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
                            AtomicInteger calls = new AtomicInteger();

                            Outcome outcome = attempt(() -> member.runner()
                                    .run(LazyEnumerable.from(source), failure, calls));

                            assertSame(failure, outcome.thrown());
                            assertEquals(1, calls.get());
                            assertEquals(1, source.closeCount());
                        })));
    }

    @TestFactory
    Stream<DynamicTest> throwingCallbackSuppressesTheCloseFailure() {
        return callbackCases().stream().flatMap(member -> failures().stream()
                .map(failure -> dynamicTest(label(member.name(), failure),
                        () -> {
                            IOException closeFailure = new IOException("close failed");
                            CloseCountingSource<String> source =
                                    new CloseCountingSource<>(THREE, closeFailure);

                            Outcome outcome = attempt(() -> member.runner().run(
                                    LazyEnumerable.from(source), failure, new AtomicInteger()));

                            assertSame(failure, outcome.thrown());
                            assertEquals(1, failure.getSuppressed().length);
                            assertSame(closeFailure, failure.getSuppressed()[0]);
                            assertEquals(1, source.closeCount());
                        })));
    }

    @TestFactory
    Stream<DynamicTest> throwingCallbackUnderKeepOpenDoesNotClose() {
        return callbackCases().stream().flatMap(member -> failures().stream()
                .map(failure -> dynamicTest(label(member.name(), failure),
                        () -> {
                            CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
                            AtomicInteger calls = new AtomicInteger();

                            Outcome outcome = attempt(() -> member.runner().run(
                                    LazyEnumerable.from(source).keepOpen(), failure, calls));

                            assertSame(failure, outcome.thrown());
                            assertEquals(1, calls.get());
                            assertEquals(0, source.closeCount());
                        })));
    }

    @TestFactory
    Stream<DynamicTest> stepIteratorStaysFinishedAfterACallbackFailure() {
        List<CallbackCase> steps = callbackCases().stream()
                .filter(c -> c.name().equals("zip") || c.name().equals("zipAll")
                        || c.name().equals("chunkWhile")
                        || c.name().equals("chunkBy")).toList();
        return steps.stream().flatMap(member -> failures().stream()
                .map(failure -> dynamicTest(label(member.name(), failure),
                        () -> {
                            CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
                            AtomicInteger calls = new AtomicInteger();
                            Iterator<?> iterator =
                                    stepIterator(member.name(), source, failure, calls);

                            Throwable thrown = assertThrows(Throwable.class, iterator::next);

                            assertSame(failure, thrown);
                            assertFalse(iterator.hasNext());
                            assertFalse(iterator.hasNext());
                            assertEquals(1, calls.get());
                            assertEquals(1, source.closeCount());
                        })));
    }

    private static Iterator<?> stepIterator(String name, Iterable<String> source,
            Throwable failure, AtomicInteger calls) {
        LazyEnumerable<String> view = LazyEnumerable.from(source);
        if (name.equals("zip")) {
            return view.zip(THREE, (x, y) -> boom(calls, failure)).iterator();
        }
        if (name.equals("zipAll")) {
            return view.zipAll(THREE, (x, y) -> boom(calls, failure)).iterator();
        }
        if (name.equals("chunkBy")) {
            return view.chunkBy(x -> boom(calls, failure)).iterator();
        }
        return view.chunkWhile((x, run) -> boom(calls, failure)).iterator();
    }

    // ---- throwing source ----

    @TestFactory
    Stream<DynamicTest> sourceHasNextFailureComesOutAsTheSameObject() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            AssertionError failure = new AssertionError("hasNext failed");
            FailingPassSource<String> source =
                    FailingPassSource.failingInHasNext(member.items(), 0, failure);

            Outcome outcome = attempt(() -> member.run().apply(LazyEnumerable.from(source)));

            assertSame(failure, outcome.thrown());
        }));
    }

    @TestFactory
    Stream<DynamicTest> sourceNextFailureComesOutAsTheSameObject() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            AssertionError failure = new AssertionError("next failed");
            FailingPassSource<String> source =
                    FailingPassSource.failingInNext(member.items(), 0, failure);

            Outcome outcome = attempt(() -> member.run().apply(LazyEnumerable.from(source)));

            assertSame(failure, outcome.thrown());
        }));
    }

    @TestFactory
    Stream<DynamicTest> failureUpstreamOfTheMemberClosesOnce() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            AssertionError failure = new AssertionError("upstream failed");
            CloseCountingSource<String> source = new CloseCountingSource<>(member.items());
            LazyEnumerable<String> view = LazyEnumerable.from(source).tapEach(x -> {
                throw failure;
            });

            Outcome outcome = attempt(() -> member.run().apply(view));

            assertSame(failure, outcome.thrown());
            assertEquals(1, source.closeCount());
        }));
    }

    @Test
    void otherIteratorFailureInZipClosesOnceAndRethrowsTheSameObject() {
        AssertionError failure = new AssertionError("other failed");
        CloseCountingSource<String> source = new CloseCountingSource<>(THREE);
        ThrowingSource<String> other = new ThrowingSource<>(failure);

        Outcome outcome = attempt(
                () -> LazyEnumerable.from(source).zip(other, (x, y) -> x + y).toList());

        assertSame(failure, outcome.thrown());
        assertEquals(1, source.closeCount());
    }

    // ---- throwing close ----

    @TestFactory
    Stream<DynamicTest> uncheckedCloseFailureComesOutAsTheSameObject() {
        List<Throwable> closeFailures = List.of(new IllegalStateException("close failed"),
                new AssertionError("close failed"));
        return allCases().stream().filter(member -> member.failure() == null)
                .flatMap(member -> closeFailures.stream()
                        .map(closeFailure -> dynamicTest(
                                member.name() + " " + closeFailure.getClass().getSimpleName(),
                                () -> {
                                    CloseCountingSource<String> source = new CloseCountingSource<>(
                                            member.items(), closeFailure);

                                    Outcome outcome = attempt(() -> member.run()
                                            .apply(LazyEnumerable.from(source)));

                                    assertSame(closeFailure, outcome.thrown());
                                    assertEquals(1, source.closeCount());
                                })));
    }

    @TestFactory
    Stream<DynamicTest> checkedCloseFailureBecomesSourceCloseFailedWithTheCause() {
        return allCases().stream().filter(member -> member.failure() == null)
                .map(member -> dynamicTest(member.name(), () -> {
                    IOException cause = new IOException("close failed");
                    CloseCountingSource<String> source =
                            new CloseCountingSource<>(member.items(), cause);

                    Outcome outcome = attempt(() -> member.run()
                            .apply(LazyEnumerable.from(source)));

                    assertWrapped(outcome.thrown(), cause);
                    assertEquals(1, source.closeCount());
                }));
    }

    @TestFactory
    Stream<DynamicTest> keepOpenSkipsAFailingClose() {
        return allCases().stream().map(member -> dynamicTest(member.name(), () -> {
            CloseCountingSource<String> source = new CloseCountingSource<>(member.items(),
                    new IOException("close failed"));

            Outcome outcome = attempt(() -> member.run()
                    .apply(LazyEnumerable.from(source).keepOpen()));

            assertOutcome(member, outcome);
            assertEquals(0, source.closeCount());
        }));
    }
}
