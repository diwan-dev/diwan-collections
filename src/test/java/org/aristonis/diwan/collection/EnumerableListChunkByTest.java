// --- about start ---
// desc: Tests chunkBy(key) on a list; a list has no keys, so there is no keys-keeping form.
// outline: runs, key calls, key equality, null keys, key errors, read-only, hooks, oracle
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.junit.jupiter.api.Test;

class EnumerableListChunkByTest {

    private record Row(Object v) {}

    private static final class Calls<T, K> implements Function<T, K> {
        private final Function<T, K> body;
        private final List<T> arguments = new ArrayList<>();

        Calls(Function<T, K> body) {
            this.body = body;
        }

        @Override
        public K apply(T value) {
            arguments.add(value);
            return body.apply(value);
        }
    }

    private static <T> EnumerableList<T> of(List<T> items) {
        return EnumerableList.of(new ArrayList<>(items));
    }

    private static <T> List<List<T>> plain(EnumerableList<EnumerableList<T>> result) {
        List<List<T>> out = new ArrayList<>();
        for (EnumerableList<T> run : result) {
            out.add(new ArrayList<>(run));
        }
        return out;
    }

    private static <T> void assertReadOnly(EnumerableList<T> list, T element) {
        assertThrows(UnsupportedOperationException.class, () -> list.add(element));
        assertThrows(UnsupportedOperationException.class, () -> list.set(0, element));
        assertThrows(UnsupportedOperationException.class, () -> list.remove(0));
        assertThrows(UnsupportedOperationException.class, list::clear);
    }

    // Runs

    @Test
    void chunkByGroupsAdjacentEqualKeysIntoRuns() {
        EnumerableList<Integer> list = of(asList(1, 1, 2, 2, 3, 3, 3));

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(x -> x);

        assertEquals(asList(asList(1, 1), asList(2, 2), asList(3, 3, 3)), plain(result));
    }

    @Test
    void chunkByAFieldStartsANewRunWhenAnEqualKeyIsNotAdjacent() {
        EnumerableList<Row> list = of(asList(
                new Row("a1"), new Row("a2"), new Row("b3"), new Row("b4"), new Row("a5")));

        EnumerableList<EnumerableList<Row>> result =
                list.chunkBy(row -> ((String) row.v()).charAt(0));

        assertEquals(3, result.size());
        assertEquals(asList(new Row("a1"), new Row("a2")), result.get(0));
        assertEquals(asList(new Row("b3"), new Row("b4")), result.get(1));
        assertEquals(asList(new Row("a5")), result.get(2));
    }

    @Test
    void chunkByANestedFieldKeepsTheSameRowInstances() {
        Row r1 = new Row(asList("NY"));
        Row r2 = new Row(asList("NY"));
        Row r3 = new Row(asList("LA"));
        EnumerableList<Row> list = of(asList(r1, r2, r3));

        EnumerableList<EnumerableList<Row>> result =
                list.chunkBy(row -> ((List<?>) row.v()).get(0));

        assertEquals(2, result.size());
        assertEquals(2, result.get(0).size());
        assertSame(r1, result.get(0).get(0));
        assertSame(r2, result.get(0).get(1));
        assertEquals(1, result.get(1).size());
        assertSame(r3, result.get(1).get(0));
    }

    @Test
    void chunkByOfAnEmptyListIsAnEmptyPlainListAndNeverCallsTheKey() {
        EnumerableList<Integer> list = of(new ArrayList<>());
        Calls<Integer, Integer> key = new Calls<>(x -> x);
        Class<?> plain = EnumerableList.make("x").getClass();

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(key);

        assertEquals(0, result.size());
        assertEquals(0, key.arguments.size());
        assertEquals(plain, result.getClass());
        assertNotSame(list, result);
    }

    @Test
    void chunkByOfOneElementIsOneRunAndCallsTheKeyOnce() {
        EnumerableList<Integer> list = of(asList(7));
        Calls<Integer, Integer> key = new Calls<>(x -> x);

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(key);

        assertEquals(asList(asList(7)), plain(result));
        assertEquals(1, key.arguments.size());
    }

    // Key calls

    @Test
    void chunkByCallsTheKeyOncePerElementInSourceOrder() {
        EnumerableList<Integer> list = of(asList(1, 1, 2, 2, 3, 3, 3));
        Calls<Integer, Integer> key = new Calls<>(x -> x);

        list.chunkBy(key);

        assertEquals(asList(1, 1, 2, 2, 3, 3, 3), key.arguments);
    }

    // Key equality

    @Test
    void chunkByTreatsFalsyKeysAsKeysAndComparesThemByEquals() {
        List<Object> keys = asList(
                0, 0, "", "", false, false, new ArrayList<String>(), new ArrayList<String>(),
                null, null);
        EnumerableList<Integer> list = of(asList(0, 1, 2, 3, 4, 5, 6, 7, 8, 9));
        Function<Integer, Object> key = keys::get;

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(key);

        assertEquals(asList(asList(0, 1), asList(2, 3), asList(4, 5), asList(6, 7),
                asList(8, 9)), plain(result));
    }

    @Test
    void chunkByKeepsANullKeyApartFromTheTextNull() {
        List<Object> keys = asList(null, "null");
        EnumerableList<Integer> list = of(asList(0, 1));

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(keys::get);

        assertEquals(asList(asList(0), asList(1)), plain(result));
    }

    @Test
    void chunkByKeepsDifferentNumberTypesAndTextApart() {
        List<Object> keys = asList(1, 1L, "1", 1.0, true);
        EnumerableList<Integer> list = of(asList(0, 1, 2, 3, 4));

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(keys::get);

        assertEquals(5, result.size());
    }

    @Test
    void chunkByPutsTwoEqualIntegersInOneRun() {
        List<Object> keys = asList(1, 1);
        EnumerableList<Integer> list = of(asList(0, 1));

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(keys::get);

        assertEquals(asList(asList(0, 1)), plain(result));
    }

    @Test
    void chunkByComparesNaNAndSignedZeroAndDecimalScaleByEquals() {
        List<Object> nan = asList(Double.NaN, Double.NaN);
        List<Object> zero = asList(0.0, -0.0);
        List<Object> scale = asList(new BigDecimal("1.0"), new BigDecimal("1.00"));
        List<Object> same = asList(1.0, 1.0);
        EnumerableList<Integer> two = of(asList(0, 1));

        assertEquals(1, two.chunkBy(nan::get).size());
        assertEquals(2, two.chunkBy(zero::get).size());
        assertEquals(2, two.chunkBy(scale::get).size());
        assertEquals(1, two.chunkBy(same::get).size());
    }

    @Test
    void chunkByComparesEachKeyWithThePreviousKeyNotTheRunStart() {
        EnumerableList<Integer> list = of(asList(1, 2, 3, 4));
        Function<Integer, Object> key = x -> new Object() {
            @Override
            public boolean equals(Object other) {
                return other != null && Math.abs(hashCode() - other.hashCode()) <= 1;
            }

            @Override
            public int hashCode() {
                return x;
            }
        };

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(key);

        assertEquals(asList(asList(1, 2, 3, 4)), plain(result));
    }

    // Null elements and null keys

    @Test
    void chunkByKeepsNullElementsWithANullSafeKey() {
        EnumerableList<String> list = of(asList(null, null, "a"));

        EnumerableList<EnumerableList<String>> result = list.chunkBy(s -> s);

        assertEquals(asList(asList(null, null), asList("a")), plain(result));
    }

    @Test
    void chunkByAKeyThatIsNullForEveryElementGivesOneRun() {
        EnumerableList<String> list = of(asList("a", "b", "c"));

        EnumerableList<EnumerableList<String>> result = list.chunkBy(s -> null);

        assertEquals(asList(asList("a", "b", "c")), plain(result));
    }

    @Test
    void chunkByAKeyThatThrowsOnANullElementRethrowsTheSameInstance() {
        EnumerableList<String> list = of(asList("a", null));
        NullPointerException failure = new NullPointerException("null element");

        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> list.chunkBy(s -> {
                    if (s == null) {
                        throw failure;
                    }
                    return s;
                }));

        assertSame(failure, thrown);
    }

    // Key errors

    @Test
    void chunkByAKeyThatThrowsOnTheThirdElementRethrowsAndStopsThere() {
        EnumerableList<Integer> list = of(asList(1, 1, 2, 2));
        List<Integer> snapshot = new ArrayList<>(list);
        IllegalStateException failure = new IllegalStateException("boom");
        Calls<Integer, Integer> key = new Calls<>(x -> {
            if (x == 2) {
                throw failure;
            }
            return x;
        });

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> list.chunkBy(key));

        assertSame(failure, thrown);
        assertEquals(3, key.arguments.size());
        assertEquals(snapshot, new ArrayList<>(list));
    }

    @Test
    void chunkByAKeyThatThrowsOnTheFirstElementIsCalledOnce() {
        EnumerableList<Integer> list = of(asList(1, 2));
        Calls<Integer, Integer> key = new Calls<>(x -> {
            throw new IllegalStateException("boom");
        });

        assertThrows(IllegalStateException.class, () -> list.chunkBy(key));

        assertEquals(1, key.arguments.size());
    }

    @Test
    void chunkByWithANullKeyThrowsANamedExceptionOnFullAndEmptyLists() {
        List<EnumerableList<Integer>> receivers =
                asList(of(asList(1, 2)), of(new ArrayList<Integer>()));
        for (EnumerableList<Integer> list : receivers) {
            NullPointerException error = assertThrows(NullPointerException.class,
                    () -> list.chunkBy((Function<Integer, Object>) null));

            assertEquals("key", error.getMessage());
        }
    }

    // Receiver and result

    @Test
    void chunkByLeavesTheReceiverUnchangedAndInnerListsIndependentOfLaterChanges() {
        List<Integer> backing = new ArrayList<>(asList(1, 1, 2));
        EnumerableList<Integer> list = EnumerableList.of(backing);
        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(x -> x);

        backing.set(0, 99);

        assertEquals(asList(asList(1, 1), asList(2)), plain(result));
    }

    @Test
    void chunkByResultAndEveryInnerListAreReadOnlyAndDistinct() {
        EnumerableList<Integer> list = of(asList(1, 1, 2, 3));
        List<Integer> snapshot = new ArrayList<>(list);

        EnumerableList<EnumerableList<Integer>> result = list.chunkBy(x -> x);

        assertNotSame(list, result);
        assertEquals(snapshot, new ArrayList<>(list));
        assertReadOnly(result, of(asList(5)));
        for (int i = 0; i < result.size(); i++) {
            assertReadOnly(result.get(i), 99);
            for (int j = i + 1; j < result.size(); j++) {
                assertNotSame(result.get(i), result.get(j));
            }
        }
    }

    // Hooks

    @Test
    void chunkByOfAHookedListGivesHookedInnerListsAndAPlainOuterList() {
        Counting<Integer> receiver = new Counting<>(asList(1, 1, 2, 3, 3));

        EnumerableList<EnumerableList<Integer>> result = receiver.chunkBy(x -> x);

        assertTrue(!(result instanceof Counting));
        assertEquals(3, receiver.newListCalls());
        for (EnumerableList<Integer> run : result) {
            assertTrue(run instanceof Counting);
        }
        assertEquals(asList(asList(1, 1), asList(2), asList(3, 3)), plain(result));
    }

    @Test
    void chunkByWithANullNewListResultNamesChunkBy() {
        NullNewList<Integer> receiver = new NullNewList<>(asList(1, 1, 2));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> receiver.chunkBy(x -> x));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "chunkBy", "argument", "newList"), error.context());
    }

    // Oracle

    @Test
    void chunkByAgreesWithChunkWhileOnEqualityOfThePreviousKey() {
        List<List<Object>> fixtures = asList(
                asList(1, 1, 2, 2, 3, 3, 3),
                asList(0, "", false, null, null, "null", "null"),
                asList(1, 1L, "1", 1.0, true, 1, 1),
                asList(Double.NaN, Double.NaN, 0.0, -0.0, -0.0));

        for (List<Object> fixture : fixtures) {
            EnumerableList<Object> list = of(fixture);

            EnumerableList<EnumerableList<Object>> byKey = list.chunkBy(x -> x);
            EnumerableList<EnumerableList<Object>> byWhile = list.chunkWhile(
                    (x, run) -> Objects.equals(x, run.get(run.size() - 1)));

            assertEquals(plain(byWhile), plain(byKey));
        }
    }
}
