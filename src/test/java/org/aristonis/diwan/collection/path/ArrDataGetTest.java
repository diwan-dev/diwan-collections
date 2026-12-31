// --- about start ---
// desc: Tests Arr.dataGet: path and segment forms, list roots, the star wildcard over lists
//   and maps, the collapse of a second star, malformed paths, and values that are not nodes.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrDataGetTest {

    private static final String FALLBACK = "Not found";

    private static List<Object> posts() {
        return list(
                map("comments", list(map("author", "taylor"), map("author", "abigail"))),
                map("comments", list(map("author", "abigail"), map("author", "dayle"))),
                map("comments", list(map("author", "dayle"), map("author", "taylor"))));
    }

    // path and segment forms

    @Test
    void segmentWithADotIsOneKey() {
        Map<String, Object> root = map("users", map("first.name", "Taylor", "middle.name", null));

        assertEquals("Taylor", Arr.dataGet(root, Arrays.asList("users", "first.name"), FALLBACK));
    }

    @Test
    void storedNullInSegmentsIsReturnedAsNull() {
        Map<String, Object> root = map("users", map("first.name", "Taylor", "middle.name", null));

        assertNull(Arr.dataGet(root, Arrays.asList("users", "middle.name"), FALLBACK));
    }

    @Test
    void missingSegmentGivesTheFallback() {
        Map<String, Object> root = map("users", map("first.name", "Taylor", "middle.name", null));

        assertEquals(FALLBACK, Arr.dataGet(root, Arrays.asList("users", "last.name"), FALLBACK));
    }

    @Test
    void storedNullInPathIsReturnedAsNullNotTheFallback() {
        Map<String, Object> root = map("a", map("b", null));

        assertNull(Arr.dataGet(root, "a.b", FALLBACK));
    }

    @Test
    void pathReadsNestedKeys() {
        Map<String, Object> root = map("a", map("b", map("c", 7)));

        assertEquals(7, Arr.dataGet(root, "a.b.c", FALLBACK));
    }

    @Test
    void dotPathHasNoLiteralKeyShortcut() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(2, Arr.dataGet(root, "a.b", FALLBACK));
    }

    @Test
    void singleSegmentWithADotReadsTheLiteralKey() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(1, Arr.dataGet(root, Arrays.asList("a.b"), FALLBACK));
    }

    @Test
    void starInsideSegmentsIsTheWildcard() {
        List<Object> root = list(map("name", "taylor"), map("name", "abigail"));

        assertEquals(
                list("taylor", "abigail"), Arr.dataGet(root, Arrays.asList("*", "name"), null));
    }

    // list roots

    @Test
    void listRootReadsByIndexThenKeys() {
        List<Object> root = list(map("users", list(map("name", "Taylor"))));

        assertEquals("Taylor", Arr.dataGet(root, "0.users.0.name", FALLBACK));
    }

    @Test
    void missingListIndexGivesTheFallback() {
        List<Object> root = list(map("users", list(map("name", "Taylor"))));

        assertEquals(FALLBACK, Arr.dataGet(root, "0.users.3", FALLBACK));
    }

    @Test
    void missingListIndexWithNullFallbackGivesNull() {
        List<Object> root = list(map("users", list(map("name", "Taylor"))));

        assertNull(Arr.dataGet(root, "0.users.3", null));
    }

    // star over lists and maps

    @Test
    void starReadsTheKeyOfEveryListElement() {
        List<Object> root = list(
                map("name", "taylor", "email", "t"), map("name", "abigail"), map("name", "dayle"));

        assertEquals(list("taylor", "abigail", "dayle"), Arr.dataGet(root, "*.name", null));
    }

    @Test
    void starGivesNullForAnElementWithoutTheKey() {
        List<Object> root = list(
                map("name", "taylor", "email", "t"), map("name", "abigail"), map("name", "dayle"));

        assertEquals(list("t", null, null), Arr.dataGet(root, "*.email", null));
    }

    @Test
    void starOverNullValueGivesTheFallback() {
        Map<String, Object> root = map("users", list(map("name", "taylor")), "posts", null);

        assertEquals("not found", Arr.dataGet(root, "posts.*.date", "not found"));
    }

    @Test
    void starOverNullValueWithNullFallbackGivesNull() {
        Map<String, Object> root = map("users", list(map("name", "taylor")), "posts", null);

        assertNull(Arr.dataGet(root, "posts.*.date", null));
    }

    @Test
    void starOverMapReadsItsValues() {
        Map<String, Object> root = map("foo", "bar");

        assertEquals(list("bar"), Arr.dataGet(root, "*", null));
    }

    @Test
    void starAsLastSegmentReturnsTheValues() {
        Map<String, Object> root = map("a", map("x", 1, "y", 2));

        assertEquals(list(1, 2), Arr.dataGet(root, "a.*", null));
    }

    @Test
    void starAsLastSegmentKeepsNullValues() {
        Map<String, Object> root = map("a", map("x", null, "y", 2));

        assertEquals(list(null, 2), Arr.dataGet(root, "a.*", null));
    }

    @Test
    void starIsAlwaysTheWildcardEvenWhenAStarKeyIsStored() {
        Map<String, Object> root = map("*", "x", "a", "b");

        assertEquals(list("x", "b"), Arr.dataGet(root, "*", null));
    }

    // double star collapses

    @Test
    void secondStarConcatenatesTheListsInOrder() {
        Map<String, Object> root = map("posts", posts());

        assertEquals(
                list("taylor", "abigail", "abigail", "dayle", "dayle", "taylor"),
                Arr.dataGet(root, "posts.*.comments.*.author", null));
    }

    @Test
    void singleStarKeepsNullLeavesForMissingLikes() {
        List<Object> root = list(
                map("likes", 4), map("likes", 3), map("likes", 2), map(), map(), map("likes", 1));

        assertEquals(list(4, 3, 2, null, null, 1), Arr.dataGet(root, "*.likes", null));
    }

    @Test
    void secondStarOverMissingBranchGivesAnEmptyList() {
        Map<String, Object> root = map("posts", posts());

        assertEquals(list(), Arr.dataGet(root, "posts.*.users.*.name", null));
    }

    @Test
    void secondStarDropsResultsThatAreNotLists() {
        List<Object> root = list(
                map("a", list(1, 2)), map("a", map("x", 9)), map("a", "s"), 5);

        assertEquals(list(1, 2, 9), Arr.dataGet(root, "*.a.*", null));
    }

    // empty segment list, null root, null arguments

    @Test
    void emptySegmentListThrowsEmptyPath() {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.dataGet(map("a", 1), Collections.<String>emptyList(), FALLBACK));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, error.errorCode());
        assertEquals("diwan.collections.EMPTY_PATH: dataGet segments must not be empty",
                error.getMessage());
        assertEquals(Map.of("member", "dataGet"), error.context());
    }

    @Test
    void nullRootWithAPathGivesTheFallback() {
        assertEquals("f", Arr.dataGet(null, "a", "f"));
    }

    @Test
    void nullRootWithSegmentsGivesTheFallback() {
        assertEquals("f", Arr.dataGet(null, Arrays.asList("a"), "f"));
    }

    @Test
    void nullRootWithStarGivesTheFallback() {
        assertEquals("f", Arr.dataGet(null, "*", "f"));
    }

    @Test
    void nullSegmentInsideTheListThrowsNullPointer() {
        NullPointerException error = assertThrows(NullPointerException.class,
                () -> Arr.dataGet(map("a", 1), Arrays.asList("a", null), FALLBACK));

        assertEquals("segments", error.getMessage());
    }

    @Test
    void nullSegmentListThrowsNullPointer() {
        NullPointerException error = assertThrows(NullPointerException.class,
                () -> Arr.dataGet(map("a", 1), (List<String>) null, FALLBACK));

        assertEquals("segments", error.getMessage());
    }

    // order, result shape

    @Test
    void linkedHashMapSourceGivesTheEntryOrder() {
        LinkedHashMap<String, Object> root = map("z", 1, "a", 2, "m", 3);

        assertEquals(list(1, 2, 3), Arr.dataGet(root, "*", null));
    }

    @Test
    void starResultIsAReadOnlyEnumerableList() {
        Object result = Arr.dataGet(list(map("n", 1), map("n", 2)), "*.n", null);

        assertTrue(result instanceof EnumerableList);
        PathFixtures.assertReadOnly(result);
    }

    @Test
    void starResultIsANewListOnEveryCall() {
        List<Object> root = list(map("n", 1), map("n", 2));

        Object first = Arr.dataGet(root, "*.n", null);
        Object second = Arr.dataGet(root, "*.n", null);

        assertNotSame(first, second);
        assertEquals(first, second);
    }

    // empty segments

    @Test
    void stringPathRejectsEmptyPathAndEmptySegmentsAtTheFirstEmptyPosition() {
        Map<String, Object> root = map("a", map("", 5));
        String[] paths = {"", ".", "a.", ".a", "a..b"};
        int[] positions = {0, 0, 1, 0, 1};

        for (int i = 0; i < paths.length; i++) {
            String path = paths[i];
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.dataGet(root, path, FALLBACK));

            assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
            assertEquals(ErrorKind.USAGE, error.errorCode().kind());
            assertEquals("dataGet", error.context().get("member"));
            assertEquals(positions[i], error.context().get("position"));
            assertEquals(2, error.context().size());
        }
    }

    @Test
    void malformedStringPathErrorHoldsNoPathText() {
        Map<String, Object> root = map("secret", map("x", 1));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.dataGet(root, "secret..x", FALLBACK));

        assertFalse(error.getMessage().contains("secret"));
        assertFalse(error.context().toString().contains("secret"));
    }

    @Test
    void segmentListEmptySegmentReadsTheEmptyKey() {
        Map<String, Object> root = map("a", map("", 1));

        assertEquals(1, Arr.dataGet(root, Arrays.asList("a", ""), null));
    }

    // values that are not nodes

    @Test
    void starOverASetGivesTheFallback() {
        Set<Object> set = new HashSet<>(list("x"));
        Map<String, Object> root = map("s", set);

        assertEquals(FALLBACK, Arr.dataGet(root, "s.*", FALLBACK));
    }

    @Test
    void starOverAPlainObjectGivesTheFallback() {
        Map<String, Object> root = map("p", new PathFixtures.Plain("x"));

        assertEquals(FALLBACK, Arr.dataGet(root, "p.*", FALLBACK));
    }

    @Test
    void keyStepOverAPlainObjectGivesTheFallback() {
        Map<String, Object> root = map("p", new PathFixtures.Plain("x"));

        assertEquals(FALLBACK, Arr.dataGet(root, "p.name", FALLBACK));
    }

    @Test
    void nonNodeElementInsideAStarGivesNull() {
        List<Object> root = list(new HashSet<>(list("x")), map("a", 1));

        assertEquals(list(null, 1), Arr.dataGet(root, "*.a", FALLBACK));
    }

    @Test
    void nonNodeElementInsideTwoStarsIsDropped() {
        List<Object> root = list(new HashSet<>(list("x")), map("a", list(1)));

        assertEquals(list(1), Arr.dataGet(root, "*.a.*", FALLBACK));
    }

    @Test
    void nonNodeRootGivesTheFallbackForEveryNonEmptyPath() {
        assertEquals(FALLBACK, Arr.dataGet("text", "a", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(5, "a", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(5, Arrays.asList("a", "b"), FALLBACK));
    }

    @Test
    void nonNodeRootGivesTheFallbackForStar() {
        assertEquals(FALLBACK, Arr.dataGet("text", "*", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(5, "*", FALLBACK));
    }
}
