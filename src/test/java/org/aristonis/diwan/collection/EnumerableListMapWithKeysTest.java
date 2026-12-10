// --- about start ---
// desc: Tests the list mapWithKeys member that builds a map from an element function.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.Counter;
import static org.aristonis.diwan.collection.MapFixtures.counted;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EnumerableListMapWithKeysTest {

    @Test
    void mapWithKeysBuildsAMapTypedByTheReturnedMaps() {
        EnumerableList<String> list = EnumerableList.make("a", "bb");

        EnumerableMap<Integer, String> result =
                list.mapWithKeys(n -> Collections.singletonMap(n.length(), n));

        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(1, "a");
        expected.put(2, "bb");
        assertEquals(expected, result);
    }

    @Test
    void mapWithKeysPassesOnlyTheElementAndRunsOncePerElementInOrder() {
        EnumerableList<String> list = EnumerableList.make("a", "bb", "ccc");
        Counter counter = new Counter();
        Function<String, Map<Integer, String>> mapper =
                counted(counter, n -> Collections.singletonMap(n.length(), n));

        list.mapWithKeys(mapper);

        assertEquals(3, counter.count);
        assertEquals(asList("a", "bb", "ccc"), counter.arguments);
    }

    @Test
    void mapWithKeysDoesNotCallTheFunctionOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.make();
        Counter counter = new Counter();
        Function<String, Map<Integer, String>> mapper =
                counted(counter, n -> Collections.singletonMap(n.length(), n));

        EnumerableMap<Integer, String> result = list.mapWithKeys(mapper);

        assertEquals(0, counter.count);
        assertEquals(new LinkedHashMap<Integer, String>(), result);
    }

    @Test
    void mapWithKeysWritesSeveralPairsInTheOrderTheReturnedMapIterates() {
        EnumerableList<String> list = EnumerableList.make("x", "y");
        Function<String, Map<String, Integer>> mapper = s -> {
            Map<String, Integer> pairs = new LinkedHashMap<>();
            pairs.put(s + "2", 2);
            pairs.put(s + "1", 1);
            return pairs;
        };

        EnumerableMap<String, Integer> result = list.mapWithKeys(mapper);

        assertEquals(asList("x2", "x1", "y2", "y1"), asList(result.keySet().toArray()));
        assertEquals(asList(2, 1, 2, 1), asList(result.values().toArray()));
    }

    @Test
    void mapWithKeysReplacesTheValueOfALaterEqualKeyAndKeepsTheFirstPosition() {
        EnumerableList<String> list = EnumerableList.make("a", "b", "c");
        Function<String, Map<Integer, String>> mapper = s -> Collections.singletonMap(
                s.equals("c") ? 1 : s.charAt(0) - 'a', s);

        EnumerableMap<Integer, String> result = list.mapWithKeys(mapper);

        assertEquals(asList(0, 1), asList(result.keySet().toArray()));
        Map<Integer, String> expected = new LinkedHashMap<>();
        expected.put(0, "a");
        expected.put(1, "c");
        assertEquals(expected, result);
    }

    @Test
    void mapWithKeysKeepsANullKeyAndANullValue() {
        EnumerableList<String> list = EnumerableList.make("a", "b");
        Function<String, Map<String, String>> mapper = s -> s.equals("a")
                ? Collections.singletonMap(null, "v")
                : Collections.singletonMap("k", null);

        EnumerableMap<String, String> result = list.mapWithKeys(mapper);

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(null, "v");
        expected.put("k", null);
        assertEquals(expected, result);
    }

    @Test
    void mapWithKeysRejectsANullMapperWithTheParameterName() {
        EnumerableList<String> list = EnumerableList.make("a");

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> list.mapWithKeys(null));

        assertEquals("mapper", error.getMessage());
    }

    @Test
    void mapWithKeysRejectsANullMapperOnAnEmptyList() {
        EnumerableList<String> list = EnumerableList.make();

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> list.mapWithKeys(null));

        assertEquals("mapper", error.getMessage());
    }

    @Test
    void mapWithKeysRejectsAMapperThatReturnsNullWithTheCallbackCode() {
        EnumerableList<String> list = EnumerableList.make("a");

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> list.<Integer, String>mapWithKeys(n -> null));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "mapWithKeys", "argument", "mapper"), error.context());
    }

    @Test
    void mapWithKeysLeavesTheListUnchanged() {
        EnumerableList<String> list = EnumerableList.make("a", "bb");

        list.mapWithKeys(n -> Collections.singletonMap(n.length(), n));

        assertEquals(asList("a", "bb"), list);
    }

    @Test
    void mapWithKeysGivesAReadOnlyMapThatOfReturnsAsTheSameInstance() {
        EnumerableList<String> list = EnumerableList.make("a", "bb");

        EnumerableMap<Integer, String> result =
                list.mapWithKeys(n -> Collections.singletonMap(n.length(), n));

        assertThrows(UnsupportedOperationException.class, () -> result.put(9, "z"));
        assertSame(result, EnumerableMap.of(result));
    }
}
