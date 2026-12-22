// --- about start ---
// desc: Tests that map and list members reject a null argument with a named NullPointerException.
// outline: fullMap; emptyMap; fullList; emptyList; assertNamedNullPointer; one test per member
//   (of, adopt, sortKeys by direction or comparator, mergeWith, union, only, except, filter,
//   mapWithKeys, keyBy, groupBy, countBy)
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableMapNullArgumentTest {

    private static EnumerableMap<String, String> fullMap() {
        return EnumerableMap.of(MapFixtures.<String, String>mapOf("b", "2", "a", "1", "c", "3"));
    }

    private static EnumerableMap<String, String> emptyMap() {
        return EnumerableMap.empty();
    }

    private static EnumerableList<String> fullList() {
        return EnumerableList.of(asList("b", "a", "b"));
    }

    private static EnumerableList<String> emptyList() {
        return EnumerableList.of(Collections.<String>emptyList());
    }

    private static void assertNamedNullPointer(String parameter, Executable call) {
        NullPointerException thrown = assertThrows(NullPointerException.class, call);

        assertEquals(NullPointerException.class, thrown.getClass());
        assertEquals(parameter, thrown.getMessage());
    }

    @Test
    void ofRejectsNullEntriesWithNamedNullPointerException() {
        assertNamedNullPointer("entries",
                () -> EnumerableMap.of((Map<String, String>) null));
    }

    @Test
    void adoptRejectsNullEntriesWithNamedNullPointerException() {
        assertNamedNullPointer("entries",
                () -> EnumerableMap.adopt((Map<String, String>) null));
    }

    @Test
    void sortKeysRejectsNullDirectionOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("direction", () -> full.sortKeys((SortDirection) null));
        assertNamedNullPointer("direction", () -> empty.sortKeys((SortDirection) null));
    }

    @Test
    void sortKeysRejectsNullComparatorOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("order", () -> full.sortKeys((Comparator<String>) null));
        assertNamedNullPointer("order", () -> empty.sortKeys((Comparator<String>) null));
    }

    @Test
    void mergeWithRejectsNullOtherOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("other", () -> full.mergeWith(null));
        assertNamedNullPointer("other", () -> empty.mergeWith(null));
    }

    @Test
    void unionRejectsNullOtherOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("other", () -> full.union(null));
        assertNamedNullPointer("other", () -> empty.union(null));
    }

    @Test
    void onlyRejectsNullKeysOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("keys", () -> full.only(null));
        assertNamedNullPointer("keys", () -> empty.only(null));
    }

    @Test
    void exceptRejectsNullKeysOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("keys", () -> full.except(null));
        assertNamedNullPointer("keys", () -> empty.except(null));
    }

    @Test
    void filterRejectsNullTestOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();

        assertNamedNullPointer("test", () -> full.filter(null));
        assertNamedNullPointer("test", () -> empty.filter(null));
    }

    @Test
    void mapWithKeysRejectsNullMapperOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();
        BiFunction<String, String, Map<String, String>> nullMapper = null;

        assertNamedNullPointer("mapper", () -> full.mapWithKeys(nullMapper));
        assertNamedNullPointer("mapper", () -> empty.mapWithKeys(nullMapper));
    }

    @Test
    void keyByRejectsNullKeyOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();
        BiFunction<String, String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.keyBy(nullKey));
        assertNamedNullPointer("key", () -> empty.keyBy(nullKey));
    }

    @Test
    void groupByRejectsNullKeyOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();
        BiFunction<String, String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.groupBy(nullKey));
        assertNamedNullPointer("key", () -> empty.groupBy(nullKey));
    }

    @Test
    void countByRejectsNullKeyOnNonEmptyAndEmptyMaps() {
        EnumerableMap<String, String> full = fullMap();
        EnumerableMap<String, String> empty = emptyMap();
        BiFunction<String, String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.countBy(nullKey));
        assertNamedNullPointer("key", () -> empty.countBy(nullKey));
    }

    @Test
    void listMapWithKeysRejectsNullMapperOnNonEmptyAndEmptyLists() {
        EnumerableList<String> full = fullList();
        EnumerableList<String> empty = emptyList();
        Function<String, Map<String, String>> nullMapper = null;

        assertNamedNullPointer("mapper", () -> full.mapWithKeys(nullMapper));
        assertNamedNullPointer("mapper", () -> empty.mapWithKeys(nullMapper));
    }

    @Test
    void listKeyByRejectsNullKeyOnNonEmptyAndEmptyLists() {
        EnumerableList<String> full = fullList();
        EnumerableList<String> empty = emptyList();
        Function<String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.keyBy(nullKey));
        assertNamedNullPointer("key", () -> empty.keyBy(nullKey));
    }

    @Test
    void listGroupByRejectsNullKeyOnNonEmptyAndEmptyLists() {
        EnumerableList<String> full = fullList();
        EnumerableList<String> empty = emptyList();
        Function<String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.groupBy(nullKey));
        assertNamedNullPointer("key", () -> empty.groupBy(nullKey));
    }

    @Test
    void listCountByRejectsNullKeyOnNonEmptyAndEmptyLists() {
        EnumerableList<String> full = fullList();
        EnumerableList<String> empty = emptyList();
        Function<String, String> nullKey = null;

        assertNamedNullPointer("key", () -> full.countBy(nullKey));
        assertNamedNullPointer("key", () -> empty.countBy(nullKey));
    }
}
