// --- about start ---
// desc: Tests the segment-list member Arr.dataFill(Object, List, Object): each segment is taken
//   as given, so a flat key may hold a dot and an empty segment is a key; a run-time star still
//   fans out; the list form and the string form agree for plain, star and no-op paths; a library
//   root is returned as the same instance on a no-op and a plain root as a read-only copy; an
//   empty list or a null list or segment throws; and the input stays equal to its deep copy.
// outline: flat dot key tests, string against list equality, star, empty segment, errors, input
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.assertFullyReadOnly;
import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrDataFillSegmentListTest {

    private static final String FILLER = "d";

    @Test
    void segmentListWithADotKeyWritesAFlatKeyBesideTheNestedNode() {
        Object result = Arr.dataFill(map("a", map("b", 1)), Arrays.asList("a.b"), FILLER);

        assertEquals(map("a", map("b", 1), "a.b", FILLER), result);
    }

    @Test
    void segmentListWithAnExistingDotKeyReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a.b", 1));

        assertSame(root, Arr.dataFill(root, Arrays.asList("a.b"), FILLER));
    }

    @Test
    void segmentListWithAnExistingDotKeyOnAPlainMapReturnsAReadOnlyCopy() {
        Map<String, Object> root = new HashMap<>(map("a.b", 1));

        Object result = Arr.dataFill(root, Arrays.asList("a.b"), FILLER);

        assertNotSame(root, result);
        assertEquals(map("a.b", 1), result);
        assertFullyReadOnly(result);
    }

    @Test
    void stringPathSplitsWhereTheSegmentListDoesNot() {
        Object root = map("a.b", 1);

        assertEquals(map("a.b", 1, "a", map("b", FILLER)), Arr.dataFill(root, "a.b", FILLER));
        assertEquals(map("a.b", 1), Arr.dataFill(root, Arrays.asList("a.b"), FILLER));
    }

    @Test
    void segmentListAndStringPathGiveEqualResultsForAPlainPath() {
        Object root = map("a", map("x", 1));

        assertEquals(
                Arr.dataFill(root, "a.b.c", FILLER),
                Arr.dataFill(root, Arrays.asList("a", "b", "c"), FILLER));
    }

    @Test
    void segmentListAndStringPathGiveEqualResultsForAWildcardPath() {
        Object root = map("rows", list(map("k", 1), map()));

        assertEquals(
                Arr.dataFill(root, "rows.*.k", FILLER),
                Arr.dataFill(root, Arrays.asList("rows", "*", "k"), FILLER));
    }

    @Test
    void segmentListAndStringPathGiveEqualResultsForANoOp() {
        Object root = map("a", map("b", 1));

        assertEquals(
                Arr.dataFill(root, "a.b", FILLER),
                Arr.dataFill(root, Arrays.asList("a", "b"), FILLER));
    }

    @Test
    void runTimeBuiltStarSegmentStillFansOut() {
        String star = new String("*");
        Object root = map("rows", list(map("k", 1), map()));

        Object result = Arr.dataFill(root, Arrays.asList("rows", star, "k"), FILLER);

        assertEquals(map("rows", list(map("k", 1), map("k", FILLER))), result);
    }

    @Test
    void emptySegmentInTheSegmentListIsTakenAsGiven() {
        Object result = Arr.dataFill(map("a", 1), Arrays.asList(""), FILLER);

        assertEquals(map("a", 1, "", FILLER), result);
    }

    @Test
    void emptySegmentInsideTheSegmentListIsAKey() {
        Object result = Arr.dataFill(map(), Arrays.asList("a", "", "b"), FILLER);

        assertEquals(map("a", map("", map("b", FILLER))), result);
    }

    @Test
    void emptySegmentListThrowsEmptyPathAndLeavesTheInput() {
        Map<String, Object> root = map("a", 1);
        Object before = deepCopyOf(root);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataFill(root, Collections.<String>emptyList(), FILLER));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
        assertEquals("dataFill", error.context().get("member"));
        assertEquals(before, root);
    }

    @Test
    void nullSegmentListThrowsNullPointerNamedSegmentsAlsoWithNullRoot() {
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataFill(null, (List<String>) null, FILLER));

        assertEquals("segments", thrown.getMessage());
    }

    @Test
    void nullSegmentThrowsNullPointerNamedSegmentsAndLeavesTheInput() {
        Map<String, Object> root = map("a", 1);
        Object before = deepCopyOf(root);

        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataFill(root, Arrays.asList("a", null), FILLER));

        assertEquals("segments", thrown.getMessage());
        assertEquals(before, root);
    }

    @Test
    void segmentListFillLeavesTheInputEqualToItsDeepCopy() {
        Map<String, Object> root = map("rows", list(map("k", 1), map()), "a", map("b", 1));
        Object before = deepCopyOf(root);

        Arr.dataFill(root, Arrays.asList("rows", "*", "k"), FILLER);
        Arr.dataFill(root, Arrays.asList("a.b"), FILLER);

        assertEquals(before, root);
    }
}
