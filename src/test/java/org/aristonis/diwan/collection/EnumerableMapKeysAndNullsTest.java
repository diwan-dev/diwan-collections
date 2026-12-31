// --- about start ---
// desc: Tests that EnumerableMap keeps null keys and null values and never coerces keys.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EnumerableMapKeysAndNullsTest {

    @Test
    void ofContainsNullKey() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertTrue(result.containsKey(null));
    }

    @Test
    void ofReturnsValueOfNullKey() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(Integer.valueOf(1), result.get(null));
    }

    @Test
    void ofContainsNonNullKeyWithNullValue() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertTrue(result.containsKey("a"));
    }

    @Test
    void ofReturnsNullForKeyWithNullValue() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertNull(result.get("a"));
    }

    @Test
    void ofCountsNullKeyAndNullValueEntries() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(2, result.size());
    }

    @Test
    void ofKeepsEveryNullKeyAndNullValueEntry() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);
        LinkedHashMap<String, Integer> expected = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertEquals(expected, result);
    }

    @Test
    void adoptContainsNullKey() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertTrue(result.containsKey(null));
    }

    @Test
    void adoptReturnsValueOfNullKey() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(Integer.valueOf(1), result.get(null));
    }

    @Test
    void adoptContainsNonNullKeyWithNullValue() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertTrue(result.containsKey("a"));
    }

    @Test
    void adoptReturnsNullForKeyWithNullValue() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertNull(result.get("a"));
    }

    @Test
    void adoptCountsNullKeyAndNullValueEntries() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf(null, 1, "a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.adopt(source);

        assertEquals(2, result.size());
    }

    @Test
    void ofKeepsIntegerKeyDistinctFromLongKeyWithSameValue() {
        Map<Object, String> source = MapFixtures.<Object, String>mapOf(1, "int", 1L, "long", "1", "string");

        EnumerableMap<Object, String> result = EnumerableMap.of(source);

        assertEquals(3, result.size());
    }

    @Test
    void ofDoesNotFindIntegerKeyByLongWithSameValue() {
        Map<Object, String> source = MapFixtures.<Object, String>mapOf(1, "int");

        EnumerableMap<Object, String> result = EnumerableMap.of(source);

        assertFalse(result.containsKey(1L));
    }

    @Test
    void ofDoesNotFindIntegerKeyByStringWithSameDigits() {
        Map<Object, String> source = MapFixtures.<Object, String>mapOf(1, "int");

        EnumerableMap<Object, String> result = EnumerableMap.of(source);

        assertFalse(result.containsKey("1"));
    }

    @Test
    void ofDoesNotFindIntegerKeyByDoubleWithSameValue() {
        Map<Object, String> source = MapFixtures.<Object, String>mapOf(1.0, "double");

        EnumerableMap<Object, String> result = EnumerableMap.of(source);

        assertFalse(result.containsKey(1));
    }

    @Test
    void getOrDefaultKeepsNullValueInsteadOfDefault() {
        LinkedHashMap<String, Integer> source = MapFixtures.<String, Integer>mapOf("a", null);

        EnumerableMap<String, Integer> result = EnumerableMap.of(source);

        assertNull(result.getOrDefault("a", 99));
    }
}
