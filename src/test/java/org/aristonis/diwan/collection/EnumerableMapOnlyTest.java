// --- about start ---
// desc: Tests that EnumerableMap.only keeps the entries whose key is listed, in the
//       receiver's order, ignores unknown keys, reads the key iterable once and
//       refuses a null key list.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.HashSet;
import org.junit.jupiter.api.Test;

class EnumerableMapOnlyTest {

    private static EnumerableMap<String, Integer> abc() {
        return EnumerableMap.of(MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3));
    }

    @Test
    void onlyKeepsListedEntriesInReceiverOrder() {
        EnumerableMap<String, Integer> receiver = abc();

        EnumerableMap<String, Integer> result = receiver.only(asList("c", "a"));

        assertEquals(mapOf("a", 1, "c", 3), result);
    }

    @Test
    void onlyIgnoresKeysThatAreNotInTheReceiver() {
        EnumerableMap<String, Integer> receiver = abc();

        EnumerableMap<String, Integer> result = receiver.only(asList("z", "a"));

        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void onlyReturnsEmptyMapWhenKeyListIsEmpty() {
        EnumerableMap<String, Integer> receiver = abc();

        EnumerableMap<String, Integer> result = receiver.only(Collections.<String>emptyList());

        assertEquals(mapOf(), result);
    }

    @Test
    void onlyThrowsNullPointerExceptionNamingKeysWhenKeyListIsNull() {
        EnumerableMap<String, Integer> receiver = abc();

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.only(null));

        assertEquals("keys", thrown.getMessage());
    }

    @Test
    void onlyThrowsNullPointerExceptionNamingKeysWhenReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.only(null));

        assertEquals("keys", thrown.getMessage());
    }

    @Test
    void onlyAcceptsASetOfKeys() {
        EnumerableMap<String, Integer> receiver = abc();

        EnumerableMap<String, Integer> result = receiver.only(new HashSet<>(asList("b", "c")));

        assertEquals(mapOf("b", 2, "c", 3), result);
    }

    @Test
    void onlyKeepsTheEntryWithANullKeyWhenNullIsListed() {
        EnumerableMap<String, Integer> receiver =
                EnumerableMap.of(MapFixtures.<String, Integer>mapOf(null, 1, "b", 2));

        EnumerableMap<String, Integer> result = receiver.only(asList(null, "x"));

        assertEquals(mapOf(null, 1), result);
    }

    @Test
    void onlyChangesNothingWhenKeysAreDuplicated() {
        EnumerableMap<String, Integer> receiver = abc();

        EnumerableMap<String, Integer> result = receiver.only(asList("a", "a", "c"));

        assertEquals(mapOf("a", 1, "c", 3), result);
    }

    @Test
    void onlyWorksWithValuesAsKeysWhenValueTypeEqualsKeyType() {
        EnumerableMap<String, String> receiver =
                EnumerableMap.of(MapFixtures.<String, String>mapOf("a", "b", "b", "c"));

        EnumerableMap<String, String> result = receiver.only(receiver.values());

        assertEquals(mapOf("b", "c"), result);
    }

    @Test
    void onlyReadsTheKeyIterableOnceWhenReceiverHasEntries() {
        EnumerableMap<String, Integer> receiver = abc();
        MapFixtures.CountingIterable<String> keys =
                new MapFixtures.CountingIterable<>(asList("c", "a"));

        receiver.only(keys);

        assertEquals(1, keys.iteratorCalls);
    }

    @Test
    void onlyReadsTheKeyIterableOnceWhenReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();
        MapFixtures.CountingIterable<String> keys =
                new MapFixtures.CountingIterable<>(asList("c", "a"));

        receiver.only(keys);

        assertEquals(1, keys.iteratorCalls);
    }

    @Test
    void onlyLeavesTheReceiverUnchanged() {
        EnumerableMap<String, Integer> receiver = abc();

        receiver.only(asList("a"));

        assertEquals(mapOf("a", 1, "b", 2, "c", 3), receiver);
    }

    @Test
    void onlyResultRefusesChanges() {
        EnumerableMap<String, Integer> result = abc().only(asList("a"));

        assertThrows(UnsupportedOperationException.class, () -> result.put("z", 9));
    }

    @Test
    void onlyResultIsReturnedUnchangedByOf() {
        EnumerableMap<String, Integer> result = abc().only(asList("a"));

        assertSame(result, EnumerableMap.of(result));
    }
}
