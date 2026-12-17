// --- about start ---
// desc: Tests Arr.has for one path and for many paths: presence, stored nulls, a path that
//   is never tried as one key, malformed paths, and the list index rule.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrHasTest {

    private static final String PRESENT_PATH = "user.name";
    private static final String ABSENT_PATH = "user.email";

    @Test
    void hasReturnsTrueWhenSinglePathExists() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("name", "Ada"));

        boolean found = Arr.has(root, PRESENT_PATH);

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseWhenSinglePathIsAbsent() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("name", "Ada"));

        boolean found = Arr.has(root, ABSENT_PATH);

        assertFalse(found);
    }

    @Test
    void hasReturnsTrueWhenPathHoldsStoredNull() {
        Map<String, Object> root = PathFixtures.map("foo", null);

        boolean found = Arr.has(root, "foo");

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseWhenRootIsEmpty() {
        Map<String, Object> root = PathFixtures.map();

        boolean found = Arr.has(root, "foo");

        assertFalse(found);
    }

    @Test
    void hasIterableReturnsTrueWhenEveryPathExists() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("name", "Ada", "role", "admin"));

        boolean found = Arr.has(root, Arrays.asList("user.name", "user.role"));

        assertTrue(found);
    }

    @Test
    void hasIterableReturnsTrueWhenSamePathIsRepeated() {
        Map<String, Object> root = PathFixtures.map("foo", "bar");

        boolean found = Arr.has(root, Arrays.asList("foo", "foo"));

        assertTrue(found);
    }

    @Test
    void hasIterableReturnsFalseWhenOnePathIsMissing() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("name", "Ada"));

        boolean found = Arr.has(root, Arrays.asList("user.name", ABSENT_PATH));

        assertFalse(found);
    }

    @Test
    void hasIterableReturnsFalseWhenIterableIsEmpty() {
        Map<String, Object> root = PathFixtures.map("foo", "bar");

        boolean found = Arr.has(root, new ArrayList<String>());

        assertFalse(found);
    }

    @Test
    void hasIterableAcceptsLinkedHashSetOfPaths() {
        Map<String, Object> root = PathFixtures.map("foo", "bar", "baz", "qux");
        LinkedHashSet<String> paths = new LinkedHashSet<>(Arrays.asList("foo", "baz"));

        boolean found = Arr.has(root, paths);

        assertTrue(found);
    }

    @Test
    void hasIterableAcceptsArrayListOfPaths() {
        Map<String, Object> root = PathFixtures.map("foo", "bar", "baz", "qux");
        ArrayList<String> paths = new ArrayList<>(Arrays.asList("foo", "baz"));

        boolean found = Arr.has(root, paths);

        assertTrue(found);
    }

    @Test
    void hasIterableReadsTheIterableExactlyOnce() {
        Map<String, Object> root = PathFixtures.map("foo", "bar", "baz", "qux");
        AtomicInteger iteratorCalls = new AtomicInteger();
        Iterable<String> paths = () -> {
            iteratorCalls.incrementAndGet();
            return Arrays.asList("foo", "baz").iterator();
        };

        Arr.has(root, paths);

        assertEquals(1, iteratorCalls.get());
    }

    @Test
    void hasThrowsPathMalformedForEmptyPathEvenWhenEmptyKeyIsStored() {
        Map<String, Object> root = PathFixtures.map("", "some");

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.has(root, ""));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals("has", error.context().get("member"));
        assertEquals(0, error.context().get("position"));
    }

    @Test
    void hasThrowsPathMalformedForEmptyPathOnAnEmptyRoot() {
        Map<String, Object> root = PathFixtures.map();

        assertThrows(DiwanCollectionsException.class, () -> Arr.has(root, ""));
    }

    @Test
    void hasThrowsPathMalformedAtTheFirstEmptySegmentOfEachMalformedPath() {
        Map<String, Object> root = PathFixtures.map("a", PathFixtures.map("", 5));
        String[] paths = {"", ".", "a.", ".a", "a..b"};
        int[] positions = {0, 0, 1, 0, 1};

        for (int i = 0; i < paths.length; i++) {
            String path = paths[i];
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.has(root, path));

            assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
            assertEquals(ErrorKind.USAGE, error.errorCode().kind());
            assertEquals("has", error.context().get("member"));
            assertEquals(positions[i], error.context().get("position"));
            assertEquals(2, error.context().size());
        }
    }

    @Test
    void hasIterableThrowsPathMalformedWhenOnePathIsMalformed() {
        Map<String, Object> root = PathFixtures.map(
                "user", PathFixtures.map("name", "Ada"));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.has(root, Arrays.asList("user.name", "user.")));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals("has", error.context().get("member"));
        assertEquals(1, error.context().get("position"));
    }

    @Test
    void hasDoesNotTryTheWholePathAsOneKey() {
        Map<String, Object> root = PathFixtures.map("a.b", 1);

        boolean found = Arr.has(root, "a.b");

        assertFalse(found);
    }

    @Test
    void hasWalksTheNestedFormEvenWhenALiteralDottedKeyIsAlsoStored() {
        Map<String, Object> root = PathFixtures.map(
                "a.b", 1, "a", PathFixtures.map("b", 2));

        boolean found = Arr.has(root, "a.b");

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseWhenAScalarSitsOnThePath() {
        Map<String, Object> root = PathFixtures.map("a", 5);

        boolean found = Arr.has(root, "a.b");

        assertFalse(found);
    }

    @Test
    void hasReturnsTrueForNestedFormWhenOnlyNestedFormIsStored() {
        Map<String, Object> root = PathFixtures.map(
                "a", PathFixtures.map("b", 1));

        boolean found = Arr.has(root, "a.b");

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseForSetUnderPathBecauseSetIsLeaf() {
        LinkedHashSet<String> members = new LinkedHashSet<>(Arrays.asList("x"));
        Map<String, Object> root = PathFixtures.map("s", members);

        boolean found = Arr.has(root, "s.0");

        assertFalse(found);
    }

    @Test
    void hasReturnsTrueForCanonicalListIndexInRange() {
        Map<String, Object> root = PathFixtures.map("l", PathFixtures.list("a", "b"));

        boolean found = Arr.has(root, "l.1");

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseForNonCanonicalListIndexWithLeadingZero() {
        Map<String, Object> root = PathFixtures.map("l", PathFixtures.list("a", "b"));

        boolean found = Arr.has(root, "l.01");

        assertFalse(found);
    }

    @Test
    void hasReturnsFalseForListIndexOutsideRange() {
        Map<String, Object> root = PathFixtures.map("l", PathFixtures.list("a", "b"));

        boolean found = Arr.has(root, "l.5");

        assertFalse(found);
    }
}
