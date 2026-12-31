// --- about start ---
// desc: Tests that EnumerableMap.filter keeps the entries its test accepts, key first, in the
//       receiver's order, without copying values or changing the receiver.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EnumerableMapFilterTest {

    private static EnumerableMap<String, Integer> cab() {
        return EnumerableMap.of(MapFixtures.<String, Integer>mapOf("c", 3, "a", 1, "b", 2));
    }

    private static <K> List<K> keysOf(Map<K, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    @Test
    void filterGivesTheKeyFirstAndTheValueSecond() {
        EnumerableMap<String, String> map = EnumerableMap.of(
                MapFixtures.<String, String>mapOf("key-a", "value-1", "key-b", "value-2"));

        EnumerableMap<String, String> result = map.filter(
                (key, value) -> key.startsWith("key-") && value.startsWith("value-"));

        assertEquals(asList("key-a", "key-b"), keysOf(result));
    }

    @Test
    void filterKeepsKeysThatDifferOnlyByALeadingZeroApart() {
        EnumerableMap<String, String> map = EnumerableMap.of(
                MapFixtures.<String, String>mapOf("1", "first", "01", "second"));

        EnumerableMap<String, String> result = map.filter((key, value) -> key.equals("01"));

        assertEquals(mapOf("01", "second"), result);
    }

    @Test
    void filterPassesANullKeyAndANullValueToTheTest() {
        EnumerableMap<String, String> map = EnumerableMap.of(
                MapFixtures.<String, String>mapOf(null, "none", "b", null, "c", "three"));

        EnumerableMap<String, String> result =
                map.filter((key, value) -> key == null || value == null);

        assertEquals(mapOf(null, "none", "b", null), result);
        assertEquals(asList(null, "b"), keysOf(result));
    }

    @Test
    void filterKeepsFalsyAndEmptyValuesWhenTheTestSaysTrue() {
        EnumerableMap<String, Object> map = EnumerableMap.of(MapFixtures.<String, Object>mapOf(
                "text", "", "zero", 0, "flag", false,
                "list", Collections.emptyList(), "map", Collections.emptyMap()));

        EnumerableMap<String, Object> result = map.filter((key, value) -> true);

        assertEquals(asList("text", "zero", "flag", "list", "map"), keysOf(result));
        assertEquals(map, result);
    }

    @Test
    void filterReturnsANewMapWhenEveryEntryIsKept() {
        EnumerableMap<String, Integer> map = cab();

        EnumerableMap<String, Integer> result = map.filter((key, value) -> true);

        assertEquals(map, result);
        assertNotSame(map, result);
    }

    @Test
    void filterReturnsAnEmptyMapWhenNoEntryIsKept() {
        EnumerableMap<String, Integer> map = cab();

        EnumerableMap<String, Integer> result = map.filter((key, value) -> false);

        assertEquals(mapOf(), result);
    }

    @Test
    void filterOnAnEmptyMapReturnsAnEmptyMap() {
        EnumerableMap<String, Integer> empty = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = empty.filter((key, value) -> true);

        assertEquals(mapOf(), result);
    }

    @Test
    void filterKeepsTheReceiverOrder() {
        EnumerableMap<String, Integer> map = cab();

        EnumerableMap<String, Integer> result = map.filter((key, value) -> value != 1);

        assertEquals(asList("c", "b"), keysOf(result));
    }

    @Test
    void filterKeepsTheSameValueObjects() {
        List<String> value = new ArrayList<>(asList("x"));
        EnumerableMap<String, List<String>> map =
                EnumerableMap.of(Collections.singletonMap("a", value));

        EnumerableMap<String, List<String>> result = map.filter((key, kept) -> true);

        assertSame(value, result.get("a"));
    }

    @Test
    void filterLeavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> map = cab();

        map.filter((key, value) -> value == 1);

        assertEquals(mapOf("c", 3, "a", 1, "b", 2), map);
        assertEquals(asList("c", "a", "b"), keysOf(map));
    }

    @Test
    void filterResultDoesNotFollowALaterChangeToAnAdoptedSource() {
        Map<String, Integer> source = mapOf("a", 1, "b", 2);
        EnumerableMap<String, Integer> result =
                EnumerableMap.adopt(source).filter((key, value) -> true);

        source.put("c", 3);
        source.remove("a");

        assertEquals(mapOf("a", 1, "b", 2), result);
    }

    @Test
    void filterReturnsAReadOnlyMap() {
        EnumerableMap<String, Integer> result = cab().filter((key, value) -> true);

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void filterRunsTheTestOncePerEntryInOrder() {
        List<Object> calls = new ArrayList<>();

        cab().filter((key, value) -> {
            calls.add(key);
            calls.add(value);
            return value == 1;
        });

        assertEquals(asList("c", 3, "a", 1, "b", 2), calls);
    }

    @Test
    void filterWithANullTestThrowsNullPointerExceptionNamingTest() {
        EnumerableMap<String, Integer> map = cab();

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> map.filter(null));

        assertEquals("test", thrown.getMessage());
    }

    @Test
    void filterLetsAnExceptionFromTheTestPassThrough() {
        EnumerableMap<String, Integer> map = cab();
        IllegalStateException failure = new IllegalStateException("stop");

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> map.filter((key, value) -> {
                    throw failure;
                }));

        assertSame(failure, thrown);
    }
}
