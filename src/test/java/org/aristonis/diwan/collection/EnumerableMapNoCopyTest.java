// --- about start ---
// desc: Tests that EnumerableMap.adopt wraps a map without touching its entries.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EnumerableMapNoCopyTest {

    private static final int LARGE_SIZE = 100000;

    private static MapFixtures.RecordingMap<Integer, String> largeMap() {
        return new MapFixtures.RecordingMap<>(LARGE_SIZE, i -> i, k -> "v" + k);
    }

    @Test
    void adoptTouchesNoViewOrLookupOfTheSource() {
        MapFixtures.RecordingMap<Integer, String> source = largeMap();

        EnumerableMap.adopt(source);

        assertEquals(0, source.entrySetCalls);
        assertEquals(0, source.keySetCalls);
        assertEquals(0, source.valuesCalls);
        assertEquals(0, source.getCalls);
        assertEquals(0, source.containsKeyCalls);
        assertEquals(0, source.forEachCalls);
        assertEquals(0, source.sizeCalls);
    }

    @Test
    void sizeOnTheResultCallsSourceSizeOnceAndNoEntrySet() {
        MapFixtures.RecordingMap<Integer, String> source = largeMap();
        EnumerableMap<Integer, String> adopted = EnumerableMap.adopt(source);

        int size = adopted.size();

        assertEquals(LARGE_SIZE, size);
        assertEquals(1, source.sizeCalls);
        assertEquals(0, source.entrySetCalls);
    }

    @Test
    void getOnTheResultCallsSourceGetOnce() {
        MapFixtures.RecordingMap<Integer, String> source = largeMap();
        EnumerableMap<Integer, String> adopted = EnumerableMap.adopt(source);

        String value = adopted.get(5);

        assertEquals("v5", value);
        assertEquals(1, source.getCalls);
        assertEquals(0, source.sizeCalls);
        assertEquals(0, source.containsKeyCalls);
    }

    @Test
    void containsKeyOnTheResultCallsSourceContainsKeyOnce() {
        MapFixtures.RecordingMap<Integer, String> source = largeMap();
        EnumerableMap<Integer, String> adopted = EnumerableMap.adopt(source);

        boolean found = adopted.containsKey(7);

        assertEquals(true, found);
        assertEquals(1, source.containsKeyCalls);
        assertEquals(0, source.sizeCalls);
        assertEquals(0, source.getCalls);
    }

    @Test
    void adoptingTheSameMapTwiceMovesNoCounter() {
        MapFixtures.RecordingMap<Integer, String> source = largeMap();

        EnumerableMap<Integer, String> first = EnumerableMap.adopt(source);
        EnumerableMap<Integer, String> second = EnumerableMap.adopt(source);

        assertEquals(false, first == second);
        assertEquals(0, source.entrySetCalls);
        assertEquals(0, source.keySetCalls);
        assertEquals(0, source.valuesCalls);
        assertEquals(0, source.getCalls);
        assertEquals(0, source.containsKeyCalls);
        assertEquals(0, source.forEachCalls);
        assertEquals(0, source.sizeCalls);
    }

    @Test
    void ofOnASmallMapCopiesThroughEntrySetOnce() {
        MapFixtures.RecordingMap<Integer, String> source =
                new MapFixtures.RecordingMap<>(3, i -> i, k -> "v" + k);

        EnumerableMap<Integer, String> copy = EnumerableMap.of(source);

        assertEquals(1, source.entrySetCalls);
        assertEquals(3, copy.size());
    }
}
