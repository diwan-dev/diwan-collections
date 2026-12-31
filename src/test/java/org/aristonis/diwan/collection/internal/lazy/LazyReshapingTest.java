// --- about start ---
// desc: Tests filter, reject, map, flatMap, tapEach and concat at pipe level: values, pull counts,
//   null results, inner passes, raw closeables and deep concat chains.
// outline: LazyReshapingTest
// --- about end ---
package org.aristonis.diwan.collection.internal.lazy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.exception.DiwanCollectionsNullFlatMapResultException;
import org.junit.jupiter.api.Test;

/** Tests {@link LazyReshaping} through pipes built over lists. */
class LazyReshapingTest {

    private static final int DEEP_CHAIN = 10_000;

    private static <T> Pipe<T> listPipe(List<T> items, AtomicInteger pulls) {
        return guard -> {
            Iterator<T> source = items.iterator();
            return new PullIterator<T>(guard) {
                @Override
                boolean advance() {
                    if (!source.hasNext()) {
                        return false;
                    }
                    pulls.incrementAndGet();
                    setNext(source.next());
                    return true;
                }
            };
        };
    }

    private static <T> Iterable<T> ownPass(List<T> items, AtomicInteger closes) {
        return () -> {
            PassGuard guard = new PassGuard(closes::incrementAndGet);
            guard.markStarted();
            return listPipe(items, new AtomicInteger()).open(guard);
        };
    }

    private static PassGuard plainGuard() {
        return new PassGuard(null);
    }

    private static PassGuard closingGuard(AtomicInteger closes) {
        PassGuard guard = new PassGuard(closes::incrementAndGet);
        guard.markStarted();
        return guard;
    }

    private static <T> List<T> readAll(Pipe<T> pipe) {
        List<T> out = new ArrayList<>();
        Iterator<T> it = pipe.open(plainGuard());
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    private static <T> List<T> readFirst(Iterator<T> it, int count) {
        List<T> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(it.next());
        }
        return out;
    }

    private static List<Integer> range(int from, int to) {
        return IntStream.rangeClosed(from, to).boxed().collect(Collectors.toList());
    }

    @Test
    void filterKeepsAcceptedElementsInOrderIncludingFalsyAndNull() {
        List<Object> source = Arrays.asList(0, "", false, List.of(), null, 1);
        Pipe<Object> pipe = LazyReshaping.filter(
                listPipe(source, new AtomicInteger()), e -> !Integer.valueOf(1).equals(e), true);

        List<Object> result = readAll(pipe);

        assertEquals(5, result.size());
        assertIterableEquals(Arrays.asList(0, "", false, List.of(), null), result);
    }

    @Test
    void filterPassesTheNullElementToTheTest() {
        List<String> source = Arrays.asList("a", null, "b");
        List<Object> seen = new ArrayList<>();
        Pipe<String> pipe = LazyReshaping.filter(listPipe(source, new AtomicInteger()), e -> {
            seen.add(e);
            return e == null;
        }, true);

        List<String> result = readAll(pipe);

        assertEquals(3, seen.size());
        assertEquals(1, result.size());
        assertNull(result.get(0));
    }

    @Test
    void filterBuildsAndOpensWithoutPullingAndPullsEachElementOnceOnAFullRead() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.filter(listPipe(range(1, 4), pulls), e -> true, true);

        Iterator<Integer> it = pipe.open(plainGuard());

        assertEquals(0, pulls.get());
        assertEquals(4, readFirst(it, 4).size());
        assertEquals(4, pulls.get());
    }

    @Test
    void filterOverAnEmptySourceYieldsNothing() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.filter(listPipe(List.of(), pulls), e -> true, true);

        assertTrue(readAll(pipe).isEmpty());
        assertEquals(0, pulls.get());
    }

    @Test
    void rejectDropsTheElementsTheTestAccepts() {
        Pipe<Integer> pipe = LazyReshaping.filter(
                listPipe(range(1, 6), new AtomicInteger()), e -> e % 2 == 0, false);

        List<Integer> result = readAll(pipe);

        assertEquals(3, result.size());
        assertIterableEquals(List.of(1, 3, 5), result);
    }

    @Test
    void mapYieldsMapperResultsAndKeepsNull() {
        Pipe<Integer> pipe = LazyReshaping.map(
                listPipe(range(1, 3), new AtomicInteger()), e -> e == 2 ? null : e * 10);

        List<Integer> result = readAll(pipe);

        assertEquals(3, result.size());
        assertIterableEquals(Arrays.asList(10, null, 30), result);
    }

    @Test
    void mapIsLazyAndTwoPullsReadTwoSourceElements() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.map(listPipe(range(1, 5), pulls), e -> e + 1);

        Iterator<Integer> it = pipe.open(plainGuard());
        assertEquals(0, pulls.get());
        List<Integer> two = readFirst(it, 2);

        assertEquals(2, two.size());
        assertIterableEquals(List.of(2, 3), two);
        assertEquals(2, pulls.get());
    }

    @Test
    void flatMapFlattensLazilyAndPullsOnlyTheNeededSourceElements() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.flatMap(listPipe(range(1, 3), pulls), v -> range(1, v));

        Iterator<Integer> it = pipe.open(plainGuard());
        assertEquals(0, pulls.get());
        List<Integer> five = readFirst(it, 5);

        assertEquals(5, five.size());
        assertIterableEquals(List.of(1, 1, 2, 1, 2), five);
        assertEquals(3, pulls.get());
    }

    @Test
    void flatMapReadsTheNextSourceElementOnlyWhenTheInnerIsUsedUp() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.flatMap(listPipe(range(1, 3), pulls), v -> range(1, 3));

        Iterator<Integer> it = pipe.open(plainGuard());
        List<Integer> three = readFirst(it, 3);

        assertEquals(3, three.size());
        assertEquals(1, pulls.get());
    }

    @Test
    void flatMapNullResultThrowsTheCodedErrorWithTheIndexOnlyWhenReached() {
        AtomicInteger pulls = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 3), pulls), v -> v == 2 ? null : List.of(v));

        Iterator<Integer> it = pipe.open(plainGuard());
        List<Integer> first = readFirst(it, 1);

        assertEquals(1, first.size());
        assertIterableEquals(List.of(1), first);
        assertEquals(1, pulls.get());
        DiwanCollectionsNullFlatMapResultException error =
                assertThrows(DiwanCollectionsNullFlatMapResultException.class, it::next);
        assertTrue(error.getMessage().matches("(?s).*\\bindex 1(?!\\d).*"), error.getMessage());
        assertEquals(2, pulls.get());
    }

    @Test
    void flatMapEmptyResultYieldsNothingAndIsNotAnError() {
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 3), new AtomicInteger()),
                v -> v == 2 ? List.<Integer>of() : List.of(v * 100));

        List<Integer> result = readAll(pipe);

        assertEquals(2, result.size());
        assertIterableEquals(List.of(100, 300), result);
    }

    @Test
    void flatMapPassesANullSourceElementToTheMapper() {
        List<Integer> source = Arrays.asList(1, null, 3);
        Pipe<String> pipe = LazyReshaping.flatMap(
                listPipe(source, new AtomicInteger()), v -> List.of(v == null ? "null" : "v" + v));

        List<String> result = readAll(pipe);

        assertEquals(3, result.size());
        assertIterableEquals(List.of("v1", "null", "v3"), result);
    }

    @Test
    void flatMapReadsEachInnerIterableOnce() {
        AtomicInteger opens = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 3), new AtomicInteger()), v -> {
                    Iterable<Integer> oneShot = () -> {
                        opens.incrementAndGet();
                        return List.of(v, v).iterator();
                    };
                    return oneShot;
                });

        List<Integer> result = readAll(pipe);

        assertEquals(6, result.size());
        assertEquals(3, opens.get());
    }

    @Test
    void flatMapNeverClosesARawCloseableResult() {
        List<CloseCountingSource<Integer>> raws = new ArrayList<>();
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 3), new AtomicInteger()), v -> {
                    CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(v));
                    raws.add(raw);
                    return raw;
                });

        List<Integer> result = readAll(pipe);

        assertEquals(3, result.size());
        assertEquals(3, raws.size());
        for (CloseCountingSource<Integer> raw : raws) {
            assertEquals(0, raw.closeCount());
        }
    }

    @Test
    void flatMapEarlyStopEndsTheOpenInnerOwnPassOnce() {
        AtomicInteger innerCloses = new AtomicInteger();
        AtomicInteger outerCloses = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 3), new AtomicInteger()),
                v -> ownPass(range(1, 3), innerCloses));
        PullIterator<Integer> it = pipe.open(closingGuard(outerCloses));

        List<Integer> two = readFirst(it, 2);
        assertEquals(2, two.size());
        assertEquals(0, innerCloses.get());
        it.close();

        assertEquals(1, innerCloses.get());
        assertEquals(1, outerCloses.get());
    }

    @Test
    void flatMapReleasesAnInnerOwnPassThatIsUsedUp() {
        AtomicInteger innerCloses = new AtomicInteger();
        PassGuard guard = plainGuard();
        Pipe<Integer> pipe = LazyReshaping.flatMap(
                listPipe(range(1, 2), new AtomicInteger()),
                v -> ownPass(range(1, 2), innerCloses));
        PullIterator<Integer> it = pipe.open(guard);

        List<Integer> three = readFirst(it, 3);

        assertEquals(3, three.size());
        assertEquals(1, innerCloses.get());
        assertEquals(1, guard.childCount());
        List<Integer> rest = readFirst(it, 1);
        assertEquals(1, rest.size());
        assertFalse(it.hasNext());
        assertEquals(2, innerCloses.get());
        assertEquals(0, guard.childCount());
    }

    @Test
    void tapEachCallsTheActionOncePerPulledItemBeforeItMovesOn() {
        AtomicInteger pulls = new AtomicInteger();
        List<Integer> tapped = new ArrayList<>();
        Pipe<Integer> pipe = LazyReshaping.tapEach(listPipe(range(1, 6), pulls), tapped::add);

        Iterator<Integer> it = pipe.open(plainGuard());
        assertTrue(tapped.isEmpty());
        List<Integer> five = readFirst(it, 5);

        assertEquals(5, five.size());
        assertIterableEquals(List.of(1, 2, 3, 4, 5), five);
        assertEquals(5, tapped.size());
        assertIterableEquals(List.of(1, 2, 3, 4, 5), tapped);
        assertEquals(5, pulls.get());
    }

    @Test
    void tapEachActionRunsBeforeTheItemReachesTheNextStep() {
        List<String> log = new ArrayList<>();
        Pipe<Integer> tapped = LazyReshaping.tapEach(
                listPipe(range(1, 2), new AtomicInteger()), e -> log.add("tap" + e));
        Pipe<Integer> pipe = LazyReshaping.map(tapped, e -> {
            log.add("map" + e);
            return e;
        });

        readAll(pipe);

        assertEquals(4, log.size());
        assertIterableEquals(List.of("tap1", "map1", "tap2", "map2"), log);
    }

    @Test
    void tapEachActionFailureEndsThePassWithThatException() {
        AtomicInteger closes = new AtomicInteger();
        IllegalStateException boom = new IllegalStateException("boom");
        Pipe<Integer> pipe = LazyReshaping.tapEach(
                listPipe(range(1, 3), new AtomicInteger()), e -> {
                    if (e == 2) {
                        throw boom;
                    }
                });
        PullIterator<Integer> it = pipe.open(closingGuard(closes));

        List<Integer> first = readFirst(it, 1);

        assertEquals(1, first.size());
        assertSame(boom, assertThrows(IllegalStateException.class, it::next));
        assertFalse(it.hasNext());
        assertEquals(1, closes.get());
    }

    @Test
    void concatReadsTheSecondSourceOnlyAfterTheFirstIsUsedUp() {
        AtomicInteger aPulls = new AtomicInteger();
        AtomicInteger bPulls = new AtomicInteger();
        AtomicInteger bOpens = new AtomicInteger();
        Iterable<Integer> b = () -> {
            bOpens.incrementAndGet();
            return listPipe(List.of(3, 4), bPulls).open(plainGuard());
        };
        Pipe<Integer> pipe = LazyReshaping.concat(listPipe(List.of(1, 2), aPulls), b);

        Iterator<Integer> it = pipe.open(plainGuard());
        List<Integer> two = readFirst(it, 2);

        assertEquals(2, two.size());
        assertIterableEquals(List.of(1, 2), two);
        assertEquals(2, aPulls.get());
        assertEquals(0, bOpens.get());
        List<Integer> third = readFirst(it, 1);
        assertEquals(1, third.size());
        assertIterableEquals(List.of(3), third);
        assertEquals(1, bOpens.get());
        assertEquals(1, bPulls.get());
    }

    @Test
    void concatYieldsTheWholeSourceThenTheItemsInOrder() {
        Pipe<Integer> pipe = LazyReshaping.concat(
                LazyReshaping.concat(listPipe(List.of(1, 2), new AtomicInteger()), List.of(3)),
                List.of(4, 5));

        List<Integer> result = readAll(pipe);

        assertEquals(5, result.size());
        assertIterableEquals(List.of(1, 2, 3, 4, 5), result);
    }

    @Test
    void concatNeverClosesARawCloseableArgument() {
        CloseCountingSource<Integer> raw = new CloseCountingSource<>(List.of(3, 4));
        AtomicInteger closes = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.concat(
                listPipe(List.of(1, 2), new AtomicInteger()), raw);
        PullIterator<Integer> full = pipe.open(closingGuard(closes));

        List<Integer> all = readFirst(full, 4);
        assertEquals(4, all.size());
        assertFalse(full.hasNext());
        PullIterator<Integer> early = pipe.open(plainGuard());
        List<Integer> three = readFirst(early, 3);
        early.close();

        assertEquals(3, three.size());
        assertEquals(0, raw.closeCount());
        assertEquals(1, closes.get());
    }

    @Test
    void concatEarlyStopInsideAnInnerOwnPassEndsThatPassOnce() {
        AtomicInteger bCloses = new AtomicInteger();
        Pipe<Integer> pipe = LazyReshaping.concat(
                listPipe(List.of(1, 2), new AtomicInteger()), ownPass(List.of(3, 4, 5), bCloses));
        PullIterator<Integer> it = pipe.open(plainGuard());

        List<Integer> three = readFirst(it, 3);
        assertEquals(3, three.size());
        assertEquals(0, bCloses.get());
        it.close();

        assertEquals(1, bCloses.get());
    }

    @Test
    void concatReleasesAnInnerOwnPassThatIsUsedUp() {
        AtomicInteger bCloses = new AtomicInteger();
        PassGuard guard = plainGuard();
        Pipe<Integer> pipe = LazyReshaping.concat(
                listPipe(List.of(1), new AtomicInteger()), ownPass(List.of(2), bCloses));
        PullIterator<Integer> it = pipe.open(guard);

        List<Integer> two = readFirst(it, 2);
        assertEquals(2, two.size());
        assertFalse(it.hasNext());

        assertEquals(1, bCloses.get());
        assertEquals(0, guard.childCount());
    }

    @Test
    void tenThousandChainedConcatCallsReadWithoutStackOverflow() {
        Pipe<Integer> pipe = listPipe(List.of(0), new AtomicInteger());
        for (int i = 1; i <= DEEP_CHAIN; i++) {
            pipe = LazyReshaping.concat(pipe, List.of(i));
        }

        List<Integer> result = readAll(pipe);

        assertEquals(DEEP_CHAIN + 1, result.size());
        assertIterableEquals(range(0, DEEP_CHAIN), result);
    }
}
