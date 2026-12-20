// --- about start ---
// desc: Tests that implode and join on a lazy view give the eager text, read the source once
//       without a size, write null as text, fail on null arguments before any read, and close
//       the source once per pass.
// outline: implodeText, implodeMapped, joinFinalGlue, nullAndFalsyItems, noSizeSources,
//          doubleText, onePass, throwingText, nullArguments, secondCall
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableTextTest {

    private static final String COMMA = ", ";
    private static final String AND = " and ";

    private static <T> Iterable<T> sizeless(List<T> items) {
        List<T> copy = new ArrayList<>(items);
        return () -> copy.iterator();
    }

    private static <T> void assertImplode(String expected, List<T> items, CharSequence glue) {
        assertEquals(expected, LazyEnumerable.from(items).implode(glue));
        assertEquals(expected, EnumerableList.of(items).implode(glue));
    }

    private static <T> void assertJoin(String expected, List<T> items) {
        assertEquals(expected, LazyEnumerable.from(items).join(COMMA, AND));
        assertEquals(expected, EnumerableList.of(items).join(COMMA, AND));
    }

    @Test
    void implodeGivesEmptyTextForNoItems() {
        assertImplode("", Collections.<Integer>emptyList(), COMMA);
    }

    @Test
    void implodeGivesTheTextOfOneItemWithoutGlue() {
        assertImplode("7", Arrays.asList(7), COMMA);
    }

    @Test
    void implodePutsGlueBetweenNeighboursOnly() {
        assertImplode("1, 2, 3", Arrays.asList(1, 2, 3), COMMA);
        assertImplode("1-2", Arrays.asList(1, 2), "-");
    }

    @Test
    void implodeWritesNullItemsAsTheTextNull() {
        List<Object> items = Arrays.asList(1, null, "x");

        assertImplode("1, null, x", items, COMMA);
    }

    @Test
    void implodeKeepsFalsyItemsAsText() {
        List<Object> items = Arrays.asList(0, "", false);

        assertImplode("0, , false", items, COMMA);
    }

    @Test
    void implodeWithTextFunctionMapsEachItemOnceInOrder() {
        List<String> seen = new ArrayList<>();

        String result = LazyEnumerable.from(Arrays.asList("a", "b")).implode(s -> {
            seen.add(s);
            return s + "!";
        }, "-");

        assertEquals("a!-b!", result);
        assertEquals(Arrays.asList("a", "b"), seen);
        assertEquals("a!-b!",
                EnumerableList.of(Arrays.asList("a", "b")).implode(s -> s + "!", "-"));
    }

    @Test
    void implodeWithTextFunctionWritesANullResultAsTheTextNull() {
        assertEquals("null-null",
                LazyEnumerable.from(Arrays.asList("a", "b")).implode(s -> null, "-"));
        assertEquals("null-null",
                EnumerableList.of(Arrays.asList("a", "b")).implode(s -> null, "-"));
    }

    @Test
    void implodeWithTextFunctionGivesEmptyTextForNoItems() {
        assertEquals("", LazyEnumerable.<String>empty().implode(s -> s + "!", "-"));
    }

    @Test
    void joinPutsFinalGlueBeforeTheLastItem() {
        assertJoin("1, 2 and 3", Arrays.asList(1, 2, 3));
        assertJoin("1, 2, 3 and 4", Arrays.asList(1, 2, 3, 4));
    }

    @Test
    void joinWithTwoItemsUsesFinalGlueOnly() {
        assertJoin("1 and 2", Arrays.asList(1, 2));
    }

    @Test
    void joinWithOneItemHasNoGlue() {
        assertJoin("1", Arrays.asList(1));
    }

    @Test
    void joinGivesEmptyTextForNoItems() {
        assertJoin("", Collections.<Integer>emptyList());
    }

    @Test
    void joinWritesNullItemsAsTheTextNull() {
        assertJoin("1, null and x", Arrays.<Object>asList(1, null, "x"));
    }

    @Test
    void textOverASourceWithoutSizeMatchesTheEagerText() {
        assertEquals("1, 2, 3", LazyEnumerable.from(sizeless(Arrays.asList(1, 2, 3)))
                .implode(COMMA));
        assertEquals("1, 2 and 3", LazyEnumerable.from(sizeless(Arrays.asList(1, 2, 3)))
                .join(COMMA, AND));
        assertEquals("1 and 2", LazyEnumerable.from(sizeless(Arrays.asList(1, 2)))
                .join(COMMA, AND));
        assertEquals("1", LazyEnumerable.from(sizeless(Arrays.asList(1))).join(COMMA, AND));
        assertEquals("1, null and x",
                LazyEnumerable.from(sizeless(Arrays.<Object>asList(1, null, "x")))
                        .join(COMMA, AND));
    }

    @Test
    void textOverATimesViewMatchesTheEagerText() {
        assertEquals("1, 2, 3", LazyEnumerable.times(3, i -> i).implode(COMMA));
        assertEquals("1, 2 and 3", LazyEnumerable.times(3, i -> i).join(COMMA, AND));
    }

    @Test
    void textOverAnEndlessSourceCappedWithTakeMatchesTheEagerText() {
        Iterable<Integer> endless = () -> Stream.iterate(1, i -> i + 1).iterator();

        assertEquals("1, 2, 3", LazyEnumerable.from(endless).take(3).implode(COMMA));
        assertEquals("1, 2 and 3", LazyEnumerable.from(endless).take(3).join(COMMA, AND));
    }

    @Test
    void doubleItemsAreWrittenWithDoubleToString() {
        double sum = 0.1 + 0.2;
        List<Double> items = Arrays.asList(1.5, 2.25, sum);
        String expected = "1.5, 2.25, " + Double.toString(sum);

        assertEquals(expected, LazyEnumerable.from(items).implode(COMMA));
        assertEquals(expected, EnumerableList.of(items).implode(COMMA));
        assertEquals("1.5, 2.25 and " + Double.toString(sum),
                LazyEnumerable.from(items).join(COMMA, AND));
        assertEquals("1.5|2.25|" + Double.toString(sum),
                LazyEnumerable.from(items).implode(d -> Double.toString(d), "|"));
    }

    @Test
    void implodeReadsEachItemOnceAndCallsIteratorOnce() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(
                Arrays.asList(1, 2, 3, 4, 5));

        String result = LazyEnumerable.from(source).implode(COMMA);

        assertEquals("1, 2, 3, 4, 5", result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
    }

    @Test
    void implodeWithTextFunctionReadsEachItemOnceAndCallsIteratorOnce() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(
                Arrays.asList(1, 2, 3, 4, 5));

        String result = LazyEnumerable.from(source).implode(i -> "<" + i + ">", "");

        assertEquals("<1><2><3><4><5>", result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
    }

    @Test
    void joinReadsEachItemOnceAndCallsIteratorOnce() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(
                Arrays.asList(1, 2, 3, 4, 5));

        String result = LazyEnumerable.from(source).join(COMMA, AND);

        assertEquals("1, 2, 3, 4 and 5", result);
        assertEquals(1, source.iteratorCalls());
        assertEquals(5, source.nextCalls());
    }

    @Test
    void throwingTextFunctionPassesTheSameFailureAndClosesOnce() {
        IllegalStateException failure = new IllegalStateException("text failed");
        CloseCountingSource<Integer> source = new CloseCountingSource<>(
                Arrays.asList(1, 2, 3));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(source).implode(i -> {
                    throw failure;
                }, COMMA));

        assertSame(failure, thrown);
        assertEquals(1, source.closeCount());
    }

    @Test
    void nullGlueFailsBeforeTheSourceIsRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(Arrays.asList(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.implode((CharSequence) null));
        assertThrows(NullPointerException.class, () -> view.implode(i -> "x", null));
        assertThrows(NullPointerException.class, () -> view.join(null, AND));
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void nullTextFunctionFailsBeforeTheSourceIsRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(Arrays.asList(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.implode(
                (java.util.function.Function<Integer, CharSequence>) null, COMMA));
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void nullFinalGlueFailsBeforeTheSourceIsRead() {
        PullCountingIterable<Integer> source = new PullCountingIterable<>(Arrays.asList(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(NullPointerException.class, () -> view.join(COMMA, null));
        assertEquals(0, source.iteratorCalls());
    }

    @Test
    void secondCallOverAOneShotSourceThrowsTheSourceFailure() {
        OneShotSource<Integer> source = new OneShotSource<>(Arrays.asList(1, 2, 3));
        LazyEnumerable<Integer> implodeView = LazyEnumerable.from(source);

        assertEquals("1, 2, 3", implodeView.implode(COMMA));
        assertThrows(IllegalStateException.class, () -> implodeView.implode(COMMA));
    }

    @Test
    void secondImplodeWithTextFunctionOverAOneShotSourceThrowsTheSourceFailure() {
        OneShotSource<Integer> source = new OneShotSource<>(Arrays.asList(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertEquals("1-2-3", view.implode(String::valueOf, "-"));
        assertThrows(IllegalStateException.class, () -> view.implode(String::valueOf, "-"));
    }

    @Test
    void secondJoinOverAOneShotSourceThrowsTheSourceFailure() {
        OneShotSource<Integer> source = new OneShotSource<>(Arrays.asList(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertEquals("1, 2 and 3", view.join(COMMA, AND));
        assertThrows(IllegalStateException.class, () -> view.join(COMMA, AND));
    }

    @Test
    void twoCallsOverAReiterableCloseableSourceCloseTwiceInTotal() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(
                Arrays.asList(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        String first = view.implode(COMMA);
        String second = view.join(COMMA, AND);

        assertEquals("1, 2, 3", first);
        assertEquals("1, 2 and 3", second);
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
    }

    @Test
    void textFunctionCallsCloseOncePerPassOverAReiterableSource() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(
                Arrays.asList(1, 2));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertEquals("1+2", view.implode(String::valueOf, "+"));
        assertEquals("1+2", view.implode(String::valueOf, "+"));
        assertEquals(2, source.closeCount());
    }

    @Test
    void iteratorOfTheSizelessSourceIsTakenOncePerCall() {
        int[] calls = {0};
        List<Integer> items = Arrays.asList(1, 2, 3);
        Iterable<Integer> source = () -> {
            calls[0]++;
            Iterator<Integer> it = items.iterator();
            return it;
        };

        assertEquals("1, 2 and 3", LazyEnumerable.from(source).join(COMMA, AND));
        assertEquals(1, calls[0]);
    }
}
