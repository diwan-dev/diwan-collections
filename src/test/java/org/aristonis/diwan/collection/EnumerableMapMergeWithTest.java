// --- about start ---
// desc: Tests that EnumerableMap.mergeWith lets the other map win on a shared key, keeps this
//   map's order, appends new keys, keeps keys apart by equals, leaves both maps unchanged, reads
//   the argument once, gives a copy when either side is empty, accepts a narrower argument type
//   and refuses a null argument.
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

class EnumerableMapMergeWithTest {

    private static <K, V> EnumerableMap<K, V> receiverOf(Object... keysAndValues) {
        return EnumerableMap.of(MapFixtures.<K, V>mapOf(keysAndValues));
    }

    private static <K> List<K> keysOf(Map<K, ?> map) {
        return new ArrayList<>(map.keySet());
    }

    @Test
    void mergeWithAppendsTheKeysOnlyTheOtherMapHas() {
        EnumerableMap<String, Object> receiver = receiverOf("name", "Hello");

        EnumerableMap<String, Object> result = receiver.mergeWith(mapOf("id", 1));

        assertEquals(mapOf("name", "Hello", "id", 1), result);
        assertEquals(List.of("name", "id"), keysOf(result));
    }

    @Test
    void mergeWithLetsTheOtherMapWinAndKeepsReceiverOrder() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2, "c", 3);

        EnumerableMap<String, Integer> result =
                receiver.mergeWith(mapOf("c", 30, "b", 20, "d", 4));

        assertEquals(mapOf("a", 1, "b", 20, "c", 30, "d", 4), result);
        assertEquals(List.of("a", "b", "c", "d"), keysOf(result));
    }

    @Test
    void mergeWithAppendsNewKeysInTheOtherMapsOrder() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf("z", 1, "m", 2, "b", 3));

        assertEquals(List.of("a", "z", "m", "b"), keysOf(result));
    }

    @Test
    void mergeWithLetsANullValueInTheOtherMapWin() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf("a", null, "n", null));

        assertEquals(mapOf("a", null, "n", null), result);
        assertEquals(List.of("a", "n"), keysOf(result));
    }

    @Test
    void mergeWithReplacesStoredFalsyValues() {
        EnumerableMap<String, Object> receiver =
                receiverOf("n", null, "z", 0, "s", "", "f", false);

        EnumerableMap<String, Object> result =
                receiver.mergeWith(mapOf("n", 1, "z", 2, "s", "x", "f", true));

        assertEquals(mapOf("n", 1, "z", 2, "s", "x", "f", true), result);
    }

    @Test
    void mergeWithKeepsFalsyValuesTheOtherMapLacks() {
        EnumerableMap<String, Object> receiver =
                receiverOf("n", null, "z", 0, "s", "", "f", false);

        EnumerableMap<String, Object> result = receiver.mergeWith(mapOf("other", 1));

        assertEquals(mapOf("n", null, "z", 0, "s", "", "f", false, "other", 1), result);
    }

    @Test
    void mergeWithKeepsIntegerKeysWithoutRenumbering() {
        EnumerableMap<Integer, String> receiver = receiverOf(1, "a", 2, "b");

        EnumerableMap<Integer, String> result = receiver.mergeWith(mapOf(1, "c"));

        assertEquals(mapOf(1, "c", 2, "b"), result);
        assertEquals(List.of(1, 2), keysOf(result));
    }

    @Test
    void mergeWithKeepsAnIntegerKeyAndAStringKeyApart() {
        EnumerableMap<Object, String> receiver = receiverOf(1, "a");

        EnumerableMap<Object, String> result = receiver.mergeWith(mapOf("1", "b"));

        assertEquals(mapOf(1, "a", "1", "b"), result);
        assertEquals(2, result.size());
    }

    @Test
    void mergeWithJoinsANullKeyInBothMapsIntoOneAndTheOtherMapWins() {
        EnumerableMap<String, Integer> receiver = receiverOf(null, 1, "b", 2);

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf(null, 10));

        assertEquals(mapOf(null, 10, "b", 2), result);
        assertEquals(2, result.size());
    }

    @Test
    void mergeWithAnEmptyArgumentGivesACopyOfTheReceiver() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf());

        assertEquals(mapOf("a", 1, "b", 2), result);
        assertEquals(List.of("a", "b"), keysOf(result));
    }

    @Test
    void mergeWithAnEmptyReceiverGivesACopyOfTheArgument() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf("x", 1, "y", 2));

        assertEquals(mapOf("x", 1, "y", 2), result);
        assertEquals(List.of("x", "y"), keysOf(result));
    }

    @Test
    void mergeWithChangesNeitherTheReceiverNorTheArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        LinkedHashMap<String, Integer> argument = mapOf("b", 20, "c", 3);
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>(argument);

        receiver.mergeWith(argument);

        assertEquals(receiverBefore, receiver);
        assertEquals(argumentBefore, argument);
    }

    @Test
    void mergeWithChangesNeitherMapWhenTheReceiverIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1, "b", 2);
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(handedOver);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(mapOf("b", 20, "c", 3));
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>(argument);

        EnumerableMap<String, Integer> result = receiver.mergeWith(argument);

        assertEquals(mapOf("a", 1, "b", 20, "c", 3), result);
        assertEquals(receiverBefore, receiver);
        assertEquals(argumentBefore, argument);
    }

    @Test
    void mergeWithIgnoresLaterChangesToALinkedHashMapArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        LinkedHashMap<String, Integer> argument = mapOf("b", 2);

        EnumerableMap<String, Integer> result = receiver.mergeWith(argument);
        argument.put("b", 99);
        argument.put("c", 3);

        assertEquals(mapOf("a", 1, "b", 2), result);
    }

    @Test
    void mergeWithIgnoresLaterChangesBehindAnAdoptedArgument() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        LinkedHashMap<String, Integer> handedOver = mapOf("b", 2);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(handedOver);

        EnumerableMap<String, Integer> result = receiver.mergeWith(argument);
        handedOver.put("b", 99);
        handedOver.put("c", 3);

        assertEquals(mapOf("a", 1, "b", 2), result);
    }

    @Test
    void mergeWithJoinsEqualKeysThatAreTwoStringObjects() {
        String first = new String("key");
        String second = new String("key");
        EnumerableMap<String, Integer> receiver = receiverOf(first, 1);

        EnumerableMap<String, Integer> result = receiver.mergeWith(mapOf(second, 2));

        assertEquals(1, result.size());
        assertEquals(2, result.get("key"));
        assertEquals(List.of("key"), keysOf(result));
    }

    @Test
    void mergeWithThrowsNullPointerExceptionNamingOtherWhenTheArgumentIsNull() {
        // Laravel's testMergeNull (SupportCollectionTest.php:1456) treats a null argument as
        // "no change"; here a null argument throws on purpose.
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.mergeWith(null));

        assertEquals("other", thrown.getMessage());
    }

    @Test
    void mergeWithThrowsNullPointerExceptionNamingOtherWhenTheReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        NullPointerException thrown =
                assertThrows(NullPointerException.class, () -> receiver.mergeWith(null));

        assertEquals("other", thrown.getMessage());
    }

    @Test
    void mergeWithReadsTheArgumentOnce() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1);
        MapFixtures.EntrySetCountingMap<String, Integer> argument =
                new MapFixtures.EntrySetCountingMap<>(mapOf("a", 2, "b", 3));

        receiver.mergeWith(argument);

        assertEquals(1, argument.entrySetCalls);
        assertEquals(0, argument.otherReads);
    }

    @Test
    void mergeWithReadsTheArgumentOnceWhenTheReceiverIsEmpty() {
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();
        MapFixtures.EntrySetCountingMap<String, Integer> argument =
                new MapFixtures.EntrySetCountingMap<>(mapOf("a", 2, "b", 3));

        receiver.mergeWith(argument);

        assertEquals(1, argument.entrySetCalls);
        assertEquals(0, argument.otherReads);
    }

    @Test
    void mergeWithItselfGivesAnEqualCopy() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        Map<String, Integer> before = new LinkedHashMap<>(receiver);

        EnumerableMap<String, Integer> result = receiver.mergeWith(receiver);

        assertEquals(before, result);
        assertEquals(before, receiver);
        assertEquals(List.of("a", "b"), keysOf(result));
    }

    @Test
    void mergeWithGivesACopyWhenTheArgumentIsEmptyAndTheReceiverIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1);
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(handedOver);

        EnumerableMap<String, Integer> result = receiver.mergeWith(EnumerableMap.empty());
        handedOver.put("z", 9);

        assertNotSame(receiver, result);
        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void mergeWithGivesACopyWhenTheReceiverIsEmptyAndTheArgumentIsAdopted() {
        LinkedHashMap<String, Integer> handedOver = mapOf("a", 1);
        EnumerableMap<String, Integer> argument = EnumerableMap.adopt(handedOver);
        EnumerableMap<String, Integer> receiver = EnumerableMap.empty();

        EnumerableMap<String, Integer> result = receiver.mergeWith(argument);
        handedOver.put("z", 9);

        assertEquals(mapOf("a", 1), result);
    }

    @Test
    void mergeWithAcceptsAnArgumentWithNarrowerKeyAndValueTypes() {
        EnumerableMap<Object, Number> receiver = receiverOf("a", 1.5);
        Map<String, Integer> argument = mapOf("b", 2);

        EnumerableMap<Object, Number> result = receiver.mergeWith(argument);

        assertEquals(mapOf("a", 1.5, "b", 2), result);
    }

    @Test
    void mergeWithReadsTheReceiverOnce() {
        EntrySetCountingMap<String, Integer> source =
                new EntrySetCountingMap<>(mapOf("a", 1, "b", 2));
        EnumerableMap<String, Integer> receiver = EnumerableMap.adopt(source);
        source.entrySetCalls = 0;
        source.otherReads = 0;

        receiver.mergeWith(mapOf("b", 20, "c", 3));

        assertEquals(1, source.entrySetCalls);
        assertEquals(0, source.otherReads);
    }

    @Test
    void mergeWithKeepsBothMapsUnchangedWhenTheArgumentFailsWhileRead() {
        EnumerableMap<String, Integer> receiver = receiverOf("a", 1, "b", 2);
        Map<String, Integer> receiverBefore = new LinkedHashMap<>(receiver);
        IllegalStateException failure = new IllegalStateException("broken");
        FailingArgumentMap argument = new FailingArgumentMap(failure);
        Map<String, Integer> argumentBefore = new LinkedHashMap<>();
        argumentBefore.put("x", 1);
        argumentBefore.put("y", 2);

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> receiver.mergeWith(argument));

        assertSame(failure, thrown);
        assertEquals(receiverBefore, receiver);
        assertEquals(keysOf(receiverBefore), keysOf(receiver));
        // Read the argument through keySet and get: its entry iterator is the part that fails.
        assertEquals(keysOf(argumentBefore), new ArrayList<>(argument.keySet()));
        assertEquals(argumentBefore.get("x"), argument.get("x"));
        assertEquals(argumentBefore.get("y"), argument.get("y"));
    }
}
