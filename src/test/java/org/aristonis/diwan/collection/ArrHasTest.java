// --- about start ---
// desc: Tests Arr.has for one path and for many paths: presence, stored nulls, the empty
//   key, the literal dotted key, and the list index rule.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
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
    void hasReturnsTrueForEmptyKeyWhenRootHoldsEmptyKey() {
        Map<String, Object> root = PathFixtures.map("", "some");

        boolean found = Arr.has(root, "");

        assertTrue(found);
    }

    @Test
    void hasReturnsTrueForEmptyKeyWhenEmptyKeyHoldsList() {
        Map<String, Object> root = PathFixtures.map("", PathFixtures.list(""));

        boolean found = Arr.has(root, "");

        assertTrue(found);
    }

    @Test
    void hasReturnsFalseForEmptyKeyWhenRootIsEmpty() {
        Map<String, Object> root = PathFixtures.map();

        boolean found = Arr.has(root, "");

        assertFalse(found);
    }

    @Test
    void hasReturnsTrueForLiteralDottedKey() {
        Map<String, Object> root = PathFixtures.map("a.b", 1);

        boolean found = Arr.has(root, "a.b");

        assertTrue(found);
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
