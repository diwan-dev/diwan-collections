// --- about start ---
// desc: Tests EnumerableMap.mapWithKeys, which builds a new keyed map from each key and value.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.counted;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.MapFixtures.Counter;
import org.junit.jupiter.api.Test;

class EnumerableMapMapWithKeysTest {

    @Test
    void buildsNewKeysFromKeyAndValue() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));

        EnumerableMap<String, Integer> result =
                source.mapWithKeys((k, v) -> Collections.singletonMap(k + v, v * 10));

        Map<String, Integer> expected = new LinkedHashMap<>();
        expected.put("a1", 10);
        expected.put("b2", 20);
        assertEquals(expected, result);
        assertEquals(asList("a1", "b2"), List.copyOf(result.keySet()));
    }

    @Test
    void passesTheKeyFirstAndTheValueSecond() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));
        Counter counter = new Counter();

        source.mapWithKeys(counted(counter,
                (String k, Integer v) -> Collections.singletonMap(k, v)));

        assertEquals(asList("a", 1, "b", 2), counter.arguments);
    }

    @Test
    void writesEveryPairOfAReturnedMapInItsIterationOrder() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1));

        EnumerableMap<String, Integer> result =
                source.mapWithKeys((k, v) -> mapOf("x", 1, "y", 2));

        assertEquals(asList("x", "y"), List.copyOf(result.keySet()));
        assertEquals(asList(1, 2), List.copyOf(result.values()));
    }

    @Test
    void addsNothingForAnEmptyReturnedMap() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));

        EnumerableMap<String, Integer> result = source.mapWithKeys((k, v) ->
                v == 1 ? Collections.<String, Integer>emptyMap()
                        : Collections.singletonMap(k, v));

        assertEquals(mapOf("b", 2), result);
    }

    @Test
    void aLaterEqualKeyReplacesTheValueAndKeepsTheFirstPosition() {
        EnumerableMap<String, Integer> source =
                EnumerableMap.of(mapOf("a", 1, "b", 2, "c", 3));

        EnumerableMap<String, Integer> result = source.mapWithKeys((k, v) ->
                Collections.singletonMap(v == 2 ? "h" : "g", v));

        assertEquals(mapOf("g", 3, "h", 2), result);
        assertEquals(asList("g", "h"), List.copyOf(result.keySet()));
    }

    @Test
    void anIntegerKeyFromTheMapperStaysAnInteger() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 5));

        EnumerableMap<Integer, String> result =
                source.mapWithKeys((k, v) -> Collections.singletonMap(v, k));

        assertEquals(mapOf(5, "a"), result);
        assertEquals(Integer.class, result.keySet().iterator().next().getClass());
    }

    @Test
    void keepsANullKeyAndANullValueFromAReturnedMap() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));

        EnumerableMap<String, String> result = source.mapWithKeys((k, v) ->
                v == 1 ? Collections.<String, String>singletonMap(null, "none")
                        : Collections.<String, String>singletonMap("b", null));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(null, "none");
        expected.put("b", null);
        assertEquals(expected, result);
    }

    @Test
    void runsTheMapperOncePerEntryInMapOrder() {
        EnumerableMap<String, Integer> source =
                EnumerableMap.of(mapOf("a", 1, "b", 2, "c", 3));
        Counter counter = new Counter();

        source.mapWithKeys(counted(counter,
                (String k, Integer v) -> Collections.singletonMap(k, v)));

        assertEquals(3, counter.count);
        assertEquals(asList("a", 1, "b", 2, "c", 3), counter.arguments);
    }

    @Test
    void doesNotRunTheMapperOnAnEmptyReceiver() {
        EnumerableMap<String, Integer> source = EnumerableMap.empty();
        Counter counter = new Counter();

        EnumerableMap<String, Integer> result = source.mapWithKeys(counted(counter,
                (String k, Integer v) -> Collections.singletonMap(k, v)));

        assertEquals(0, counter.count);
        assertEquals(Collections.emptyMap(), result);
    }

    @Test
    void aNullMapperThrowsNullPointerExceptionNamedMapper() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1));

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> source.mapWithKeys(null));

        assertEquals("mapper", error.getMessage());
    }

    @Test
    void aNullMapperThrowsEvenOnAnEmptyReceiver() {
        EnumerableMap<String, Integer> source = EnumerableMap.empty();

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> source.mapWithKeys(null));

        assertEquals("mapper", error.getMessage());
    }

    @Test
    void aMapperReturningNullThrowsTheNullCallbackResultError() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> source.mapWithKeys((k, v) -> null));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "mapWithKeys", "argument", "mapper"), error.context());
        assertEquals("diwan.collections.NULL_CALLBACK_RESULT: mapWithKeys mapper returned null",
                error.getMessage());
    }

    @Test
    void aNullResultStopsAfterTheEntriesBeforeItWereProcessed() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2, "c", 3));
        Counter counter = new Counter();

        assertThrows(DiwanCollectionsException.class, () -> source.mapWithKeys(counted(counter,
                (String k, Integer v) -> v == 2 ? null : Collections.singletonMap(k, v))));

        assertEquals(2, counter.count);
        assertEquals(asList("a", 1, "b", 2), counter.arguments);
    }

    @Test
    void leavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1, "b", 2));

        source.mapWithKeys((k, v) -> Collections.singletonMap(k + k, v));

        assertEquals(mapOf("a", 1, "b", 2), source);
    }

    @Test
    void theResultIsReadOnlyAndOfReturnsTheSameInstance() {
        EnumerableMap<String, Integer> source = EnumerableMap.of(mapOf("a", 1));

        EnumerableMap<String, Integer> result =
                source.mapWithKeys((k, v) -> Collections.singletonMap(k, v));

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
        assertSame(result, EnumerableMap.of(result));
    }

    @Test
    void theKeyParameterReceivesTheKeyWhenKeysAndValuesShareAType() {
        EnumerableMap<String, String> source =
                EnumerableMap.of(mapOf("key-a", "value-1", "key-b", "value-2"));

        EnumerableMap<String, String> result =
                source.mapWithKeys((key, value) -> Collections.singletonMap(value, key));

        assertEquals(mapOf("value-1", "key-a", "value-2", "key-b"), result);
    }
}
