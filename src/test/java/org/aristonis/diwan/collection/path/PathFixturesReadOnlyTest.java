// --- about start ---
// desc: Proves that the assertFullyReadOnly probe fails on a writable map or list and passes on
//   the library's own read-only map and list, and fails on an empty node.
// outline: PathFixturesReadOnlyTest, failsOnFixedSizeList, failsOnWritableMap,
//   passesOnLibraryMap, passesOnLibraryList, failsOnEmptyLibraryMap
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

final class PathFixturesReadOnlyTest {

    @Test
    void failsOnFixedSizeList() {
        Object writable = Arrays.asList("a", "b");

        assertThrows(AssertionError.class, () -> PathFixtures.assertFullyReadOnly(writable));
    }

    @Test
    void failsOnWritableMap() {
        Object writable = PathFixtures.map("a", 1, "b", 2);

        assertThrows(AssertionError.class, () -> PathFixtures.assertFullyReadOnly(writable));
    }

    @Test
    void passesOnLibraryMap() {
        Object readOnly = EnumerableMap.of(PathFixtures.map("a", 1, "b", 2));

        assertDoesNotThrow(() -> PathFixtures.assertFullyReadOnly(readOnly));
    }

    @Test
    void passesOnLibraryList() {
        Object readOnly = EnumerableList.of(PathFixtures.list("a", "b"));

        assertDoesNotThrow(() -> PathFixtures.assertFullyReadOnly(readOnly));
    }

    @Test
    void failsOnEmptyLibraryMap() {
        Object empty = EnumerableMap.of(PathFixtures.map());

        assertThrows(AssertionError.class, () -> PathFixtures.assertFullyReadOnly(empty));
    }
}
