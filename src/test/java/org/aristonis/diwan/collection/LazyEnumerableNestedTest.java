// --- about start ---
// desc: Tests inner lazy passes and streams on a lazy chain: concat and flatMap parts that are lazy views close once on an early stop, raw closeables are never closed, a re-iterable source read by inner passes, stream() opening late and closing with the stream, and a 10,000-deep concat chain.
// outline: concatLazyViewStop, flatMapLazyViewStop, rawConcatNotClosed, rawFlatMapNotClosed, innerPassesOfOneSource, innerPassFailure, tapEachFailureAfterFlatMap, streamOpensLate, streamTryWithResources, streamWithoutClose, streamMapFailure, deepConcat
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.junit.jupiter.api.Test;

class LazyEnumerableNestedTest {

    private static final int DEEP_CONCAT_COUNT = 10_000;

    private static void assertInnerMapFailureClosesBothSources(Function<Integer, Integer> thrower,
            Throwable expected) {
        CloseCountingSource<Integer> outer = new CloseCountingSource<>(List.of(1, 2));
        CloseCountingSource<Integer> inner = new CloseCountingSource<>(List.of(10, 20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(outer)
                .flatMap(i -> LazyEnumerable.from(inner).map(thrower));

        Throwable thrown = assertThrows(Throwable.class, view::toList);

        assertSame(expected, thrown);
        assertEquals(1, inner.closeCount());
        assertEquals(1, outer.closeCount());
    }

    private static void assertTapEachFailureClosesTheOpenInnerSource(Consumer<Integer> thrower,
            Throwable expected) {
        CloseCountingSource<Integer> inner = new CloseCountingSource<>(List.of(10, 20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(List.of(1, 2))
                .flatMap(i -> LazyEnumerable.from(inner)).tapEach(thrower);

        Throwable thrown = assertThrows(Throwable.class, view::toList);

        assertSame(expected, thrown);
        assertEquals(1, inner.closeCount());
    }

    @Test
    void runtimeExceptionInAnInnerPassComesOutAsTheSameInstanceAndClosesBothSources() {
        RuntimeException failure = new IllegalStateException("inner map failed");

        assertInnerMapFailureClosesBothSources(x -> {
            throw failure;
        }, failure);
    }

    @Test
    void assertionErrorInAnInnerPassComesOutAsTheSameInstanceAndClosesBothSources() {
        AssertionError failure = new AssertionError("inner map failed");

        assertInnerMapFailureClosesBothSources(x -> {
            throw failure;
        }, failure);
    }

    @Test
    void runtimeExceptionInTapEachAfterFlatMapClosesTheOpenInnerSourceOnce() {
        RuntimeException failure = new IllegalStateException("tap failed");

        assertTapEachFailureClosesTheOpenInnerSource(x -> {
            throw failure;
        }, failure);
    }

    @Test
    void assertionErrorInTapEachAfterFlatMapClosesTheOpenInnerSourceOnce() {
        AssertionError failure = new AssertionError("tap failed");

        assertTapEachFailureClosesTheOpenInnerSource(x -> {
            throw failure;
        }, failure);
    }

    @Test
    void concatOfLazyViewStoppedInsideItsPartClosesItsSourceOnce() {
        CloseCountingSource<Integer> b = new CloseCountingSource<>(List.of(3, 4, 5, 6));
        LazyEnumerable<Integer> view = LazyEnumerable.from(List.of(1, 2))
                .concat(LazyEnumerable.from(b)).take(3);

        List<Integer> read = view.toList();

        assertEquals(List.of(1, 2, 3), read);
        assertEquals(1, b.closeCount());
    }

    @Test
    void concatOfLazyViewReadToTheEndClosesItsSourceOnce() {
        CloseCountingSource<Integer> b = new CloseCountingSource<>(List.of(3, 4));

        List<Integer> read = LazyEnumerable.from(List.of(1, 2))
                .concat(LazyEnumerable.from(b)).toList();

        assertEquals(List.of(1, 2, 3, 4), read);
        assertEquals(1, b.closeCount());
    }

    @Test
    void flatMapOfLazyViewsStoppedInsideOneClosesThatSourceOnce() {
        CloseCountingSource<Integer> first = new CloseCountingSource<>(List.of(10, 20));
        CloseCountingSource<Integer> second = new CloseCountingSource<>(List.of(30, 40, 50));
        CloseCountingSource<Integer> third = new CloseCountingSource<>(List.of(60, 70));
        List<CloseCountingSource<Integer>> sources = List.of(first, second, third);

        List<Integer> read = LazyEnumerable.from(List.of(0, 1, 2))
                .flatMap(i -> LazyEnumerable.from(sources.get(i))).take(3).toList();

        assertEquals(List.of(10, 20, 30), read);
        assertEquals(1, first.closeCount());
        assertEquals(1, second.closeCount());
        assertEquals(0, third.closeCount());
    }

    @Test
    void concatOfRawCloseableIsClosedZeroTimesByTheChainWhenStopped() {
        CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(3, 4, 5));

        List<Integer> read = LazyEnumerable.from(List.of(1, 2)).concat(raw).take(3).toList();

        assertEquals(List.of(1, 2, 3), read);
        assertEquals(0, raw.closeCount());
    }

    @Test
    void concatOfRawCloseableIsClosedZeroTimesByTheChainWhenReadToTheEnd() {
        CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(3, 4, 5));

        List<Integer> read = LazyEnumerable.from(List.of(1, 2)).concat(raw).toList();

        assertEquals(List.of(1, 2, 3, 4, 5), read);
        assertEquals(0, raw.closeCount());
    }

    @Test
    void flatMapResultsOfRawCloseablesAreClosedZeroTimesByTheChain() {
        CloseCountingSource<Integer> first = new CloseCountingSource<>(List.of(10, 20));
        CloseCountingSource<Integer> second = new CloseCountingSource<>(List.of(30, 40));
        List<CloseCountingSource<Integer>> sources = List.of(first, second);

        List<Integer> read = LazyEnumerable.from(List.of(0, 1))
                .flatMap(sources::get).toList();

        assertEquals(List.of(10, 20, 30, 40), read);
        assertEquals(0, first.closeCount());
        assertEquals(0, second.closeCount());
    }

    @Test
    void innerPassesOfOneReiterableSourceEachCloseTheSourceWhileTheOuterPassKeepsReading() {
        CloseCountingSource<Integer> shared = new CloseCountingSource<>(List.of(10, 20, 30));
        Iterator<Integer> outer = LazyEnumerable.from(List.of(1, 2))
                .flatMap(i -> LazyEnumerable.from(shared)).iterator();
        List<Integer> read = new ArrayList<>();

        for (int i = 0; i < 4; i++) {
            assertTrue(outer.hasNext());
            read.add(outer.next());
        }

        assertEquals(List.of(10, 20, 30, 10), read);
        assertEquals(1, shared.closeCount());
        while (outer.hasNext()) {
            read.add(outer.next());
        }
        assertEquals(List.of(10, 20, 30, 10, 20, 30), read);
        assertEquals(2, shared.closeCount());
    }

    @Test
    void innerPassOfOneReiterableSourceStoppedByTakeIsClosedWithTheOuterPass() {
        CloseCountingSource<Integer> shared = new CloseCountingSource<>(List.of(10, 20, 30));

        List<Integer> read = LazyEnumerable.from(List.of(1, 2))
                .flatMap(i -> LazyEnumerable.from(shared)).take(4).toList();

        assertEquals(List.of(10, 20, 30, 10), read);
        assertEquals(2, shared.closeCount());
    }

    @Test
    void streamAloneAsksTheSourceForNoIterator() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        try (Stream<Integer> stream = view.stream()) {
            assertFalse(stream == null);
            assertEquals(0, source.iteratorCalls());
        }

        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void streamClosedByTryWithResourcesClosesTheSourceOnceAfterTheBlock() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3, 4, 5));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);
        List<Integer> read;

        try (Stream<Integer> stream = view.stream()) {
            read = stream.limit(2).toList();
        }

        assertEquals(List.of(1, 2), read);
        assertEquals(1, source.iteratorCalls());
        assertEquals(1, source.closeCount());
    }

    @Test
    void streamLimitCountedAndClosedClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3, 4, 5));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);
        long counted;

        try (Stream<Integer> stream = view.stream()) {
            counted = stream.limit(2).count();
        }

        assertEquals(2L, counted);
        assertEquals(1, source.closeCount());
    }

    @Test
    void streamFindFirstWithoutCloseLeavesTheSourceOpen() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));

        Optional<Integer> first = LazyEnumerable.from(source).stream().findFirst();

        assertEquals(Optional.of(1), first);
        assertEquals(1, source.iteratorCalls());
        assertEquals(0, source.closeCount());
    }

    @Test
    void streamMapFailureClosesTheSourceOnceWhenTheStreamIsClosed() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(IllegalStateException.class, () -> {
            try (Stream<Integer> stream = view.stream()) {
                stream.map(x -> {
                    throw new IllegalStateException("stream map failed");
                }).forEach(x -> { });
            }
        });

        assertEquals(1, source.closeCount());
    }

    @Test
    void streamMapFailureLeavesTheSourceOpenWhenTheStreamIsNotClosed() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(List.of(1, 2, 3));
        Stream<Integer> stream = LazyEnumerable.from(source).stream();

        assertThrows(IllegalStateException.class, () -> stream.map(x -> {
            throw new IllegalStateException("stream map failed");
        }).forEach(x -> { }));

        assertEquals(0, source.closeCount());
    }

    @Test
    void tenThousandChainedConcatCallsReadInOrderWithoutStackOverflow() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(List.of(0));
        List<Integer> expected = new ArrayList<>();
        expected.add(0);
        for (int i = 1; i <= DEEP_CONCAT_COUNT; i++) {
            view = view.concat(List.of(i));
            expected.add(i);
        }
        LazyEnumerable<Integer> chain = view;

        assertEquals(DEEP_CONCAT_COUNT + 1, expected.size());
        List<Integer> read = assertDoesNotThrow(() -> chain.toList());

        assertEquals(expected, read);
    }
}
