// --- about start ---
// desc: Tests that EnumerableMap.union lets this map win on a shared key, keeps its stored null
//   and falsy values, appends new keys in the other map's order, keeps keys apart by equals,
//   leaves both maps unchanged, reads the argument once, gives a copy when either side is empty,
//   accepts a narrower argument type and refuses a null argument.
// outline: precedence and order; equals keys; unchanged inputs; single read of argument and
//   receiver; failure isolation; empty sides; narrower argument types; null argument.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.aristonis.diwan.collection.MapFixtures.mapOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.MapFixtures.EntrySetCountingMap;
import org.aristonis.diwan.collection.MapFixtures.FailingArgumentMap;
import org.junit.jupiter.api.Test;

class EnumerableMapUnionTest {

    private static <K, V> EnumerableMap<K, V> receiverOf(Object... keysAndValues) {
        return EnumerableMap.of(MapFixtures.<K, V>mapOf(keysAndValues));
    }

    private static <K> List<K> keysOf(Map<K, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    @Test
    void unionAppendsTheKeysOnlyTheOtherMapHas() {
        EnumerableMap<String, Object> receiver = receiverOf("name", "Hello");

        EnumerableMap<String, Object> result = receiver.union(mapOf("id", 1));

        assertEquals(mapOf("name", "Hello", "id", 1), result);
        assertEquals(List.of("name", "id"), keysOf(result));
    }

    @Test
    void unionLetsThisMapWinAndKeepsItsOrder() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2, "c", 3);

        EnumerableMap<String, Integer> result = receiver.union(mapOf("c", 30, "b", 20, "d", 4));

        assertEquals(mapOf("a", 1, "b", 2, "c", 3, "d", 4), result);
        assertEquals(List.of("a", "b", "c", "d"), keysOf(result));
    }

    @Test
    void unionAppendsNewKeysInTheOtherMapsOrder() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        EnumerableMap<String, Integer> result = receiver.union(mapOf("z", 1, "m", 2, "b", 3));

        assertEquals(List.of("a", "z", "m", "b"), keysOf(result));
    }

    @Test
    void unionKeepsAStoredNullValueOverTheOtherMapsValue() {
        EnumerableMap<String, Object> receiver = receiverOf("a", null);

        EnumerableMap<String, Object> result = receiver.union(mapOf("a", 1));

        assertEquals(mapOf("a", null), result);
    }

    @Test
    void unionKeepsAStoredZeroValue() {
        EnumerableMap<String, Object> receiver = receiverOf("a", 0);

        assertEquals(mapOf("a", 0), receiver.union(mapOf("a", 1)));
    }

    @Test
    void unionKeepsAStoredEmptyStringValue() {
        EnumerableMap<String, Object> receiver = receiverOf("a", "");

        assertEquals(mapOf("a", ""), receiver.union(mapOf("a", "x")));
    }

    @Test
    void unionKeepsAStoredFalseValue() {
        EnumerableMap<String, Object> receiver = receiverOf("a", false);

        assertEquals(mapOf("a", false), receiver.union(mapOf("a", true)));
    }

    @Test
    void unionIgnoresANullValueInTheOtherMapUnderASharedKey() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        EnumerableMap<String, Integer> result = receiver.union(mapOf("a", null));

        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void unionAppendsANullValueUnderANewKey() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        EnumerableMap<String, Integer> result = receiver.union(mapOf("n", null));

        assertEquals(mapOf("a", 1, "n", null), result);
        assertEquals(List.of("a", "n"), keysOf(result));
    }

    @Test
    void unionKeepsIntegerKeysWithoutRenumbering() {
        EnumerableMap<Integer, String> receiver = receiverOf(1, "a", 2, "b");

        EnumerableMap<Integer, String> result = receiver.union(mapOf(1, "c", 3, "d"));

        assertEquals(mapOf(1, "a", 2, "b", 3, "d"), result);
        assertEquals(List.of(1, 2, 3), keysOf(result));
    }

    @Test
    void unionKeepsAnIntegerKeyAndAStringKeyApart() {
        EnumerableMap<Object, String> receiver = receiverOf(1, "a");

        EnumerableMap<Object, String> result = receiver.union(mapOf("1", "b"));

        assertEquals(mapOf(1, "a", "1", "b"), result);
        assertEquals(2, result.size());
    }

    @Test
    void unionJoinsANullKeyInBothMapsIntoOneAndThisMapWins() {
        EnumerableMap<String, Integer> receiver = receiverOf(null, 1, "b", 2);

        EnumerableMap<String, Integer> result = receiver.union(mapOf(null, 10));

        assertEquals(mapOf(null, 1, "b", 2), result);
        assertEquals(2, result.size());
    }

    @Test
    void unionWithAnEmptyArgumentGivesACopyOfTheReceiver() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);

        EnumerableMap<String, Integer> result = receiver.union(mapOf());

        assertEquals(mapOf("a", 1, "b", 2), result);
        assertEquals(List.of("a", "b"), keysOf(result));
    }

    @Test
    void unionOnAnEmptyReceiverGivesACopyOfTheArgument() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = receiver.union(mapOf("x", 1, "y", 2));

        assertEquals(mapOf("x", 1, "y", 2), result);
        assertEquals(List.of("x", "y"), keysOf(result));
    }

    @Test
    void unionChangesNeitherTheReceiverNorTheArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        LinkedHashMap<String, Integer> argument = mapOf("b", 20, "c", 3);
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>(argument);

        receiver.union(argument);

        assertEquals(receiverBefore, receiver);
        assertEquals(argumentBefore, argument);
    }

    @Test
    void unionChangesNeitherMapWhenTheReceiverIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1, "b", 2);
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(handedOver);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(mapOf("b", 20, "c", 3));
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>(argument);

        EnumerableMap<String, Integer> result = receiver.union(argument);

        assertEquals(mapOf("a", 1, "b", 2, "c", 3), result);
        assertEquals(receiverBefore, receiver);
        assertEquals(argumentBefore, argument);
    }

    @Test
    void unionIgnoresLaterChangesToALinkedHashMapArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        LinkedHashMap<String, Integer> argument = mapOf("b", 2);

        EnumerableMap<String, Integer> result = receiver.union(argument);
        argument.put("b", 99);
        argument.put("c", 3);

        assertEquals(mapOf("a", 1, "b", 2), result);
    }

    @Test
    void unionIgnoresLaterChangesBehindAnAdoptedArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        LinkedHashMap<String, Integer> handedOver = mapOf("b", 2);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(handedOver);

        EnumerableMap<String, Integer> result = receiver.union(argument);
        handedOver.put("b", 99);
        handedOver.put("c", 3);

        assertEquals(mapOf("a", 1, "b", 2), result);
    }

    @Test
    void unionJoinsEqualKeysThatAreTwoStringObjects() {
        String first = new String("key");
        String second = new String("key");
        EnumerableMap<String, Integer> receiver = receiverOf(first, 1);

        EnumerableMap<String, Integer> result = receiver.union(mapOf(second, 2));

        assertEquals(1, result.size());
        assertEquals(1, result.get("key"));
        assertEquals(List.of("key"), keysOf(result));
    }

    @Test
    void unionThrowsNullPointerExceptionNamingOtherWhenTheArgumentIsNull() {
        // Laravel's testUnionNull (SupportCollectionTest.php:1589) treats a null argument as
        // "no change"; here a null argument throws on purpose.
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.union(null));

        assertEquals("other", thrown.getMessage());
    }

    @Test
    void unionThrowsNullPointerExceptionNamingOtherWhenTheReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.union(null));

        assertEquals("other", thrown.getMessage());
    }

    @Test
    void unionReadsTheArgumentOnce() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        MapFixtures.EntrySetCountingMap<String, Integer> argument =
                new MapFixtures.EntrySetCountingMap<>(mapOf("a", 2, "b", 3));

        receiver.union(argument);

        assertEquals(1, argument.entrySetCalls);
        assertEquals(0, argument.otherReads);
    }

    @Test
    void unionReadsTheArgumentOnceWhenTheReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();
        MapFixtures.EntrySetCountingMap<String, Integer> argument =
                new MapFixtures.EntrySetCountingMap<>(mapOf("a", 2, "b", 3));

        receiver.union(argument);

        assertEquals(1, argument.entrySetCalls);
        assertEquals(0, argument.otherReads);
    }

    @Test
    void unionWithItselfGivesAnEqualCopy() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        Map<String, Integer> before = new LinkedHashMap<>(receiver);

        EnumerableMap<String, Integer> result = receiver.union(receiver);

        assertEquals(before, result);
        assertEquals(before, receiver);
        assertEquals(List.of("a", "b"), keysOf(result));
    }

    @Test
    void unionGivesACopyWhenTheArgumentIsEmptyAndTheReceiverIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1);
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(handedOver);

        EnumerableMap<String, Integer> result = receiver.union(EnumerableMap.empty());
        handedOver.put("z", 9);

        assertNotSame(receiver, result);
        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void unionGivesACopyWhenTheReceiverIsEmptyAndTheArgumentIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(handedOver);
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = receiver.union(argument);
        handedOver.put("z", 9);

        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void unionAcceptsAnArgumentWithNarrowerKeyAndValueTypes() {
        EnumerableMap<Object, Number> receiver = receiverOf("a", 1.5);
        Map<String, Integer> argument = mapOf("b", 2);

        EnumerableMap<Object, Number> result = receiver.union(argument);

        assertEquals(mapOf("a", 1.5, "b", 2), result);
    }

    @Test
    void unionReadsTheReceiverOnce() {
        EntrySetCountingMap<String, Integer> source =
                new EntrySetCountingMap<>(mapOf("a", 1, "b", 2));
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(source);
        source.entrySetCalls = 0;
        source.otherReads = 0;

        receiver.union(mapOf("b", 20, "c", 3));

        assertEquals(1, source.entrySetCalls);
        assertEquals(0, source.otherReads);
    }

    @Test
    void unionKeepsBothMapsUnchangedWhenTheArgumentFailsWhileRead() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        IllegalStateException failure = new IllegalStateException("broken");
        FailingArgumentMap argument = new FailingArgumentMap(failure);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>();
        argumentBefore.put("x", 1);
        argumentBefore.put("y", 2);

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> receiver.union(argument));

        assertSame(failure, thrown);
        assertEquals(receiverBefore, receiver);
        assertEquals(keysOf(receiverBefore), keysOf(receiver));
        // Read the argument through keySet and get: its entry iterator is the part that fails.
        assertEquals(keysOf(argumentBefore), new ArrayList<>(argument.keySet()));
        assertEquals(argumentBefore.get("x"), argument.get("x"));
        assertEquals(argumentBefore.get("y"), argument.get("y"));
    }
}
