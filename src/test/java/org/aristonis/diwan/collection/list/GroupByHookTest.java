// --- about start ---
// desc: Tests that groupBy builds each group through newList and never uses sameness.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.Enumerable;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.MapFixtures;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.aristonis.diwan.collection.internal.CopiedEnumerableMap;
import org.aristonis.diwan.collection.list.HookedListFixtures.Counting;
import org.aristonis.diwan.collection.list.HookedListFixtures.HandWritten;
import org.aristonis.diwan.collection.list.HookedListFixtures.NullNewList;
import org.junit.jupiter.api.Test;

class GroupByHookTest {

    private static final class Logging<T> extends Counting<T> {
        private final List<String> log;

        Logging(List<T> elements, List<String> log) {
            super(elements);
            this.log = log;
        }

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            log.add("newList");
            return super.newList(elements);
        }
    }

    private static final class Throwing<T> extends AbstractEnumerableList<T> {
        private final List<T> items;

        Throwing(List<T> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public T get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<T> newList(List<T> elements) {
            throw new IllegalStateException("newList failed");
        }
    }

    @Test
    void callsNewListOncePerGroupInKeyOrder() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3, 4, 5);

        list.groupBy(v -> v % 2);

        assertEquals(2, list.newListCalls());
        assertEquals(asList(asList(1, 3, 5), asList(2, 4)), list.received());
    }

    @Test
    void everyGroupIsWhatNewListReturned() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3, 4, 5);

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 2);

        assertEquals(2, result.size());
        for (EnumerableList<Integer> group : result.values()) {
            assertTrue(group instanceof Counting);
        }
        assertEquals(asList(1, 3, 5), new ArrayList<>(result.get(1)));
        assertEquals(asList(2, 4), new ArrayList<>(result.get(0)));
    }

    @Test
    void eachGroupIsADifferentFreshList() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3, 4, 5, 6);

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 3);

        Set<EnumerableList<Integer>> identities =
                java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        identities.addAll(result.values());
        assertEquals(3, identities.size());
        assertNotSame(list, result.get(1));
    }

    @Test
    void keyFunctionRunsForEveryElementBeforeTheFirstNewListCall() {
        List<String> log = new ArrayList<>();
        Logging<Integer> list = new Logging<>(asList(1, 2, 3, 4), log);

        list.groupBy(v -> {
            log.add("key");
            return v % 2;
        });

        assertEquals(asList("key", "key", "key", "key", "newList", "newList"), log);
    }

    @Test
    void neverUsesTheSamenessHook() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3, 1, 2, 3);

        list.groupBy(v -> v % 2);

        assertEquals(0, list.samenessCalls());
    }

    @Test
    void theOuterMapIsAPlainEnumerableMap() {
        Counting<Integer> list = HookedListFixtures.counting(1, 2, 3);

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 2);

        assertSame(CopiedEnumerableMap.class, result.getClass());
    }

    @Test
    void aNullFromNewListThrowsNullCallbackResult() {
        NullNewList<Integer> list = new NullNewList<>(asList(1, 2, 3));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.groupBy(v -> v % 2));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "groupBy", "argument", "newList"), error.context());
    }

    @Test
    void anEmptyHookedListCallsNewListZeroTimes() {
        Counting<Integer> list = HookedListFixtures.counting();

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 2);

        assertEquals(0, list.newListCalls());
        assertTrue(result.isEmpty());
    }

    @Test
    void aPlainListGivesPlainLibraryGroups() {
        EnumerableList<Integer> list = HookedListFixtures.ints(1, 2, 3, 4);

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 2);

        for (EnumerableList<Integer> group : result.values()) {
            assertSame(group, EnumerableList.of(group));
        }
        assertEquals(asList(1, 3), new ArrayList<>(result.get(1)));
        assertEquals(asList(2, 4), new ArrayList<>(result.get(0)));
    }

    @Test
    void aKeyedGroupByNeverCallsAnyHook() {
        Counting<Integer> hooked = HookedListFixtures.counting(1, 2, 3);
        Map<String, Integer> source = new LinkedHashMap<>();
        source.put("a", 1);
        source.put("b", 2);
        source.put("c", 3);
        EnumerableMap<String, Integer> map = EnumerableMap.of(source);
        Counter counter = new Counter();

        EnumerableMap<Integer, EnumerableList<Integer>> result =
                map.groupBy(MapFixtures.counted(counter, (v, k) -> v % 2));

        assertEquals(3, counter.count);
        assertEquals(0, hooked.newListCalls());
        assertEquals(0, hooked.samenessCalls());
        assertEquals(asList(1, 3), new ArrayList<>(result.get(1)));
    }

    @Test
    void aHandWrittenListGivesPlainGroups() {
        HandWritten<Integer> list = new HandWritten<>(asList(1, 2, 3, 4));

        EnumerableMap<Integer, EnumerableList<Integer>> result = list.groupBy(v -> v % 2);

        assertEquals(asList(1, 3), new ArrayList<>(result.get(1)));
        assertEquals(asList(2, 4), new ArrayList<>(result.get(0)));
    }

    @Test
    void aCustomEnumerableGetsPlainGroupsFromTheInheritedMethod() {
        List<Integer> source = asList(1, 2, 3, 4, 5);
        Enumerable<Integer> custom = source::iterator;

        EnumerableMap<Integer, EnumerableList<Integer>> result = custom.groupBy(v -> v % 2);

        assertEquals(asList(1, 3, 5), new ArrayList<>(result.get(1)));
        assertEquals(asList(2, 4), new ArrayList<>(result.get(0)));
        assertEquals(asList(1, 0), new ArrayList<>(result.keySet()));
        for (EnumerableList<Integer> group : result.values()) {
            assertFalse(group instanceof Counting);
            assertSame(group, EnumerableList.of(group));
        }
    }

    @Test
    void aThrowingNewListPropagatesUnchanged() {
        Throwing<Integer> list = new Throwing<>(asList(1, 2, 3));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> list.groupBy(v -> v % 2));

        assertEquals("newList failed", error.getMessage());
    }
}
