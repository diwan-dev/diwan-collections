// --- about start ---
// desc: Tests the lazy early-stop finders findFirst(test), firstOrFail() and firstOrFail(test), sole() and sole(test): found values, stored nulls, falsy values, exact pull counts, coded errors, endless sources, closing and agreement with the eager calls.
// outline: findFirst, firstOrFail, firstOrFailTest, sole, soleTest, falsyValues, closing, eagerAgreement
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.junit.jupiter.api.Test;

class LazyEnumerableFindTest {

    private static final int ENDLESS = Integer.MAX_VALUE;

    private static List<Integer> upTo(int last) {
        return IntStream.rangeClosed(1, last).boxed().collect(Collectors.toList());
    }

    private static <T> PullCountingIterable<T> counting(List<T> items) {
        return new PullCountingIterable<>(items);
    }

    private static boolean isEven(Integer x) {
        return x % 2 == 0;
    }

    private static void assertNotFound(DiwanCollectionsException error) {
        assertEquals(DiwanCollectionsErrorCode.ITEM_NOT_FOUND, error.errorCode());
        assertTrue(error.context().isEmpty());
    }

    private static void assertMultiple(DiwanCollectionsException error, int count) {
        assertEquals(DiwanCollectionsErrorCode.MULTIPLE_ITEMS_FOUND, error.errorCode());
        assertEquals(count, ((DiwanCollectionsMultipleItemsFoundException) error).getCount());
    }

    // findFirst(test)

    @Test
    void findFirstReturnsTheFirstMatchAfterTwoPulls() {
        PullCountingIterable<Integer> source = counting(asList(1, 2, 3, 4));

        Optional<Integer> found = LazyEnumerable.from(source).findFirst(x -> x > 1);

        assertEquals(Optional.of(2), found);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void findFirstWithNoMatchIsEmptyAfterAFullRead() {
        PullCountingIterable<Integer> source = counting(asList(1, 2, 3, 4));

        Optional<Integer> found = LazyEnumerable.from(source).findFirst(x -> x > 10);

        assertEquals(Optional.empty(), found);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void findFirstOverALeadingNullMatchIsEmptyAfterOnePull() {
        PullCountingIterable<Integer> source = counting(asList(null, 1));

        Optional<Integer> found = LazyEnumerable.from(source).findFirst(x -> x == null);

        assertEquals(Optional.empty(), found);
        assertEquals(1, source.nextCalls());
    }

    @Test
    void findFirstOverAnEndlessSourceStopsAtTheMatch() {
        List<Integer> made = new ArrayList<>();

        Optional<Integer> found = LazyEnumerable.<Integer>times(ENDLESS, i -> {
            made.add(i);
            return i;
        }).findFirst(x -> x == 5);

        assertEquals(Optional.of(5), found);
        assertEquals(asList(1, 2, 3, 4, 5), made);
    }

    @Test
    void findFirstMakesNoCallOnTheSourceAfterTheMatch() {
        PullCountingIterable<Integer> source = counting(upTo(10));

        LazyEnumerable.from(source).findFirst(x -> x == 3);

        assertEquals(asList("hasNext:true", "next", "hasNext:true", "next", "hasNext:true",
                "next"), source.callLog());
    }

    @Test
    void findFirstRejectsANullTestBeforeAnyRead() {
        PullCountingIterable<Integer> source = counting(asList(1, 2));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).findFirst(null));

        assertEquals("test", error.getMessage());
        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    // firstOrFail()

    @Test
    void firstOrFailGivesTheFirstItemAfterOnePull() {
        PullCountingIterable<Integer> source = counting(asList(5, 6));

        Integer first = LazyEnumerable.from(source).firstOrFail();

        assertEquals(5, first);
        assertEquals(1, source.nextCalls());
    }

    @Test
    void firstOrFailFindsAStoredNull() {
        assertNull(LazyEnumerable.from(asList((Integer) null)).firstOrFail());
    }

    @Test
    void firstOrFailOverAnEmptySourceThrowsItemNotFound() {
        LazyEnumerable<Integer> empty = LazyEnumerable.from(new ArrayList<Integer>());

        assertNotFound(assertThrows(DiwanCollectionsException.class, empty::firstOrFail));
    }

    // firstOrFail(test)

    @Test
    void firstOrFailTestGivesTheFirstMatchAfterTwoPulls() {
        PullCountingIterable<Integer> source = counting(upTo(100));

        Integer found = LazyEnumerable.from(source).firstOrFail(x -> x == 2);

        assertEquals(2, found);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void firstOrFailTestWithEvenGivesTwoAfterTwoPulls() {
        PullCountingIterable<Integer> source = counting(upTo(100));

        Integer found = LazyEnumerable.from(source).firstOrFail(LazyEnumerableFindTest::isEven);

        assertEquals(2, found);
        assertEquals(2, source.nextCalls());
    }

    @Test
    void firstOrFailTestWithNoMatchThrowsItemNotFoundAfterAFullRead() {
        PullCountingIterable<Integer> source = counting(upTo(100));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertNotFound(assertThrows(DiwanCollectionsException.class,
                () -> view.firstOrFail(x -> x > 100)));
        assertEquals(100, source.nextCalls());
    }

    @Test
    void firstOrFailTestFindsANullMatch() {
        PullCountingIterable<Integer> source = counting(asList(null, 1));

        assertNull(LazyEnumerable.from(source).firstOrFail(x -> x == null));
        assertEquals(1, source.nextCalls());
    }

    @Test
    void firstOrFailTestOverAnEndlessSourceStopsAtTheMatch() {
        List<Integer> made = new ArrayList<>();

        Integer found = LazyEnumerable.<Integer>times(ENDLESS, i -> {
            made.add(i);
            return i;
        }).firstOrFail(x -> x == 3);

        assertEquals(3, found);
        assertEquals(asList(1, 2, 3), made);
    }

    @Test
    void firstOrFailTestRejectsANullTestBeforeAnyRead() {
        PullCountingIterable<Integer> source = counting(asList(1, 2));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).firstOrFail(null));

        assertEquals("test", error.getMessage());
        assertEquals(0, source.nextCalls());
    }

    // sole()

    @Test
    void soleGivesTheOnlyItem() {
        assertEquals(7, LazyEnumerable.from(asList(7)).sole());
    }

    @Test
    void soleGivesAStoredNull() {
        assertNull(LazyEnumerable.from(asList((Integer) null)).sole());
    }

    @Test
    void soleOverAnEmptySourceThrowsItemNotFound() {
        LazyEnumerable<Integer> empty = LazyEnumerable.from(new ArrayList<Integer>());

        assertNotFound(assertThrows(DiwanCollectionsException.class, empty::sole));
    }

    @Test
    void soleOverThreeItemsStopsAtTheSecondWithCountTwo() {
        PullCountingIterable<Integer> source = counting(asList(1, 2, 3));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertMultiple(assertThrows(DiwanCollectionsException.class, view::sole), 2);
        assertEquals(2, source.nextCalls());
        assertEquals(asList("hasNext:true", "next", "hasNext:true", "next"), source.callLog());
    }

    @Test
    void soleOverAnEndlessSourceThrowsWithCountTwoAndReturns() {
        List<Integer> made = new ArrayList<>();
        LazyEnumerable<Integer> view = LazyEnumerable.<Integer>times(ENDLESS, i -> {
            made.add(i);
            return i;
        });

        assertMultiple(assertThrows(DiwanCollectionsException.class, view::sole), 2);
        assertEquals(asList(1, 2), made);
    }

    // sole(test)

    @Test
    void soleTestGivesTheUniqueMatchAfterReadingEverything() {
        PullCountingIterable<Integer> source = counting(upTo(100));

        Integer found = LazyEnumerable.from(source).sole(x -> x == 1);

        assertEquals(1, found);
        assertEquals(100, source.nextCalls());
    }

    @Test
    void soleTestWithEvenStopsAtTheSecondMatchAfterFourPulls() {
        PullCountingIterable<Integer> source = counting(upTo(100));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertMultiple(assertThrows(DiwanCollectionsException.class,
                () -> view.sole(LazyEnumerableFindTest::isEven)), 2);
        assertEquals(4, source.nextCalls());
    }

    @Test
    void soleTestWithNoMatchThrowsItemNotFoundAfterAFullRead() {
        PullCountingIterable<Integer> source = counting(upTo(100));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertNotFound(assertThrows(DiwanCollectionsException.class,
                () -> view.sole(x -> x > 100)));
        assertEquals(100, source.nextCalls());
    }

    @Test
    void soleTestGivesAUniqueNullMatch() {
        assertNull(LazyEnumerable.from(asList(null, 1)).sole(x -> x == null));
    }

    @Test
    void soleTestWithTwoNullMatchesThrowsWithCountTwo() {
        LazyEnumerable<Integer> view = LazyEnumerable.from(asList((Integer) null, null));

        assertMultiple(assertThrows(DiwanCollectionsException.class,
                () -> view.sole(x -> x == null)), 2);
    }

    @Test
    void soleTestOverAnEndlessSourceThrowsWithCountTwoAndReturns() {
        List<Integer> made = new ArrayList<>();
        LazyEnumerable<Integer> view = LazyEnumerable.<Integer>times(ENDLESS, i -> {
            made.add(i);
            return i;
        });

        assertMultiple(assertThrows(DiwanCollectionsException.class,
                () -> view.sole(LazyEnumerableFindTest::isEven)), 2);
        assertEquals(asList(1, 2, 3, 4), made);
    }

    @Test
    void soleTestRejectsANullTestBeforeAnyRead() {
        PullCountingIterable<Integer> source = counting(asList(1, 2));

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> LazyEnumerable.from(source).sole(null));

        assertEquals("test", error.getMessage());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void eagerSoleTestStillReportsTheFullCount() {
        EnumerableList<Integer> eager = EnumerableList.of(upTo(100));

        assertMultiple(assertThrows(DiwanCollectionsException.class,
                () -> eager.sole(LazyEnumerableFindTest::isEven)), 50);
    }

    // falsy values

    @Test
    void findFirstKeepsAZeroAnEmptyStringAndFalse() {
        assertEquals(Optional.of(0), LazyEnumerable.from(asList(0, 1)).findFirst(x -> x == 0));
        assertEquals(Optional.of(""),
                LazyEnumerable.from(asList("", "a")).findFirst(String::isEmpty));
        assertEquals(Optional.of(false),
                LazyEnumerable.from(asList(false, true)).findFirst(x -> !x));
    }

    @Test
    void soleGivesAZeroAnEmptyStringAndFalse() {
        assertEquals(0, LazyEnumerable.from(asList(0)).sole());
        assertEquals("", LazyEnumerable.from(asList("")).sole());
        assertEquals(false, LazyEnumerable.from(asList(false)).sole());
    }

    @Test
    void firstOrFailTestAppliesTheTestToAZero() {
        assertEquals(0, LazyEnumerable.from(asList(0, 1)).firstOrFail(x -> x == 0));
    }

    // closing

    @Test
    void findFirstClosesTheSourceOnceAtTheMatch() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        LazyEnumerable.from(source).findFirst(x -> x == 3);

        assertEquals(1, source.closeCount());
    }

    @Test
    void findFirstWithNoMatchClosesTheSourceOnce() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        LazyEnumerable.from(source).findFirst(x -> x > 20);

        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailTestClosesTheSourceOnceAtTheMatch() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        LazyEnumerable.from(source).firstOrFail(x -> x == 3);

        assertEquals(1, source.closeCount());
    }

    @Test
    void firstOrFailClosesTheSourceOnceOnAnEmptyViewFailure() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(new ArrayList<>());
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(DiwanCollectionsException.class, view::firstOrFail);
        assertEquals(1, source.closeCount());
    }

    @Test
    void soleClosesTheSourceOnceBeforeItThrows() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(DiwanCollectionsException.class, view::sole);
        assertEquals(1, source.closeCount());
    }

    @Test
    void soleTestClosesTheSourceOnceAtTheSecondMatch() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));
        LazyEnumerable<Integer> view = LazyEnumerable.from(source);

        assertThrows(DiwanCollectionsException.class, () -> view.sole(x -> x > 0));
        assertEquals(1, source.closeCount());
    }

    @Test
    void soleTestClosesTheSourceOnceWhenItReadsToTheEnd() {
        CloseCountingSource<Integer> source = new CloseCountingSource<>(upTo(20));

        LazyEnumerable.from(source).sole(x -> x == 7);

        assertEquals(1, source.closeCount());
    }

    // agreement with the eager calls

    @Test
    void lazyFindersGiveTheSameAnswersAsTheEagerCalls() {
        List<Integer> items = asList(1, 2, 3, 4);
        EnumerableList<Integer> eager = EnumerableList.of(items);
        LazyEnumerable<Integer> lazy = LazyEnumerable.from(items);

        assertEquals(Optional.of(2), lazy.findFirst(x -> x > 1));
        assertEquals(eager.findFirst(x -> x > 1), lazy.findFirst(x -> x > 1));
        assertEquals(1, lazy.firstOrFail());
        assertEquals(eager.firstOrFail(), lazy.firstOrFail());
        assertEquals(3, lazy.firstOrFail(x -> x == 3));
        assertEquals(eager.firstOrFail(x -> x == 3), lazy.firstOrFail(x -> x == 3));
        assertEquals(4, lazy.sole(x -> x == 4));
        assertEquals(eager.sole(x -> x == 4), lazy.sole(x -> x == 4));
        assertEquals(9, LazyEnumerable.from(asList(9)).sole());
        assertEquals(EnumerableList.of(asList(9)).sole(), LazyEnumerable.from(asList(9)).sole());
    }
}
