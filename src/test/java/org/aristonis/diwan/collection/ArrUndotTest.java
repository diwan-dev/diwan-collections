// --- about start ---
// desc: Tests Arr.undot: expanding dot keys into nested maps and lists, conflict order,
//   the list rule, the root kind, null keys, empty segments and the round trip with dot.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ArrUndotTest {

    @Test
    void undotExpandsDotKeysIntoNestedMapsWithAList() {
        Map<String, Object> flat = PathFixtures.map(
                "user.name", "Taylor",
                "user.age", 30,
                "user.languages.0", "PHP",
                "user.languages.1", "Ruby");

        Map<String, Object> result = Arr.undot(flat);

        Object expected = PathFixtures.map("user", PathFixtures.map(
                "name", "Taylor",
                "age", 30,
                "languages", PathFixtures.list("PHP", "Ruby")));
        assertEquals(expected, result);
        Map<?, ?> user = (Map<?, ?>) result.get("user");
        assertInstanceOf(EnumerableList.class, user.get("languages"));
    }

    @Test
    void undotKeepsPlainKeysAndGroupsSiblingsUnderOneParent() {
        Map<String, Object> flat = PathFixtures.map(
                "pagination.previous", "page=1",
                "pagination.next", "page=3",
                "total", 9);

        Map<String, Object> result = Arr.undot(flat);

        Object expected = PathFixtures.map(
                "pagination", PathFixtures.map("previous", "page=1", "next", "page=3"),
                "total", 9);
        assertEquals(expected, result);
    }

    @Test
    void undotPutsAMapValueAtItsKeyAsTheGivenObject() {
        Map<String, Object> given = PathFixtures.map("a", "b");
        Map<String, Object> flat = PathFixtures.map("foo.bar", "baz", "foo.baz", given);

        Map<String, Object> result = Arr.undot(flat);

        Map<?, ?> foo = (Map<?, ?>) result.get("foo");
        assertEquals("baz", foo.get("bar"));
        assertSame(given, foo.get("baz"));
    }

    @Test
    void undotLetsALaterNestedKeyReplaceAnEarlierScalar() {
        Map<String, Object> flat = PathFixtures.map("a", 1, "a.b", 2);

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("a", PathFixtures.map("b", 2)), result);
    }

    @Test
    void undotLetsALaterScalarReplaceAnEarlierNestedKey() {
        Map<String, Object> flat = PathFixtures.map("a.b", 2, "a", 1);

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("a", 1), result);
    }

    @Test
    void undotMergesIntoAnEarlierMapValueWithoutChangingIt() {
        Map<String, Object> inner = PathFixtures.map("x", 1);
        Map<String, Object> flat = PathFixtures.map("a", inner, "a.y", 2);

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("a", PathFixtures.map("x", 1, "y", 2)), result);
        assertEquals(PathFixtures.map("x", 1), inner);
    }

    @Test
    void undotBuildsAListWhenIndexesRunFromZeroInOrder() {
        Map<String, Object> flat = PathFixtures.map("l.0", "a", "l.1", "b");

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("l", PathFixtures.list("a", "b")), result);
        assertInstanceOf(EnumerableList.class, result.get("l"));
    }

    @Test
    void undotBuildsAMapWhenIndexesAreOutOfOrder() {
        Map<String, Object> flat = PathFixtures.map("l.1", "b", "l.0", "a");

        Map<String, Object> result = Arr.undot(flat);

        Object node = result.get("l");
        assertInstanceOf(EnumerableMap.class, node);
        assertEquals(PathFixtures.map("1", "b", "0", "a"), node);
    }

    @Test
    void undotKeepsTheRootAMapWhenItsKeysAreZeroAndOne() {
        Map<String, Object> flat = PathFixtures.map("0", "a", "1", "b");

        Map<String, Object> result = Arr.undot(flat);

        assertInstanceOf(EnumerableMap.class, result);
        assertEquals(PathFixtures.map("0", "a", "1", "b"), result);
    }

    @Test
    void undotMakesANestedNodeWithZeroAndOneAList() {
        Map<String, Object> flat = PathFixtures.map("n.0", "a", "n.1", "b");

        Map<String, Object> result = Arr.undot(flat);

        assertInstanceOf(EnumerableMap.class, result);
        assertInstanceOf(EnumerableList.class, result.get("n"));
    }

    @Test
    void undotThrowsNamedNullPointerForANullKey() {
        Map<String, Object> flat = new LinkedHashMap<>();
        flat.put(null, "v");

        NullPointerException error =
                assertThrows(NullPointerException.class, () -> Arr.undot(flat));

        assertEquals("key", error.getMessage());
    }

    @Test
    void undotKeepsAnEmptySegmentAsAnEmptyKey() {
        Map<String, Object> flat = PathFixtures.map("a..b", 1);

        Map<String, Object> result = Arr.undot(flat);

        Object expected = PathFixtures.map("a", PathFixtures.map("", PathFixtures.map("b", 1)));
        assertEquals(expected, result);
    }

    @Test
    void undotBuildsAnEmptyKeyForATrailingDot() {
        Map<String, Object> flat = PathFixtures.map("a.", 1);

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("a", PathFixtures.map("", 1)), result);
    }

    @Test
    void undotOfAnEmptyRootIsEmpty() {
        Map<String, Object> result = Arr.undot(PathFixtures.map());

        assertInstanceOf(EnumerableMap.class, result);
        assertTrue(result.isEmpty());
    }

    @Test
    void undotReturnsAReadOnlyResult() {
        Map<String, Object> flat = PathFixtures.map("a.b", 1, "l.0", "x");

        Map<String, Object> result = Arr.undot(flat);

        PathFixtures.assertReadOnly(result);
        PathFixtures.assertReadOnly(result.get("a"));
        PathFixtures.assertReadOnly(result.get("l"));
    }

    @Test
    void undotOfDotReturnsTheOriginalFlatMapForPlainNestedInput() {
        Map<String, Object> flat = PathFixtures.map("a.b", 1, "a.c", 2, "d", 3);

        Map<String, Object> result = Arr.dot(Arr.undot(flat));

        assertEquals(flat, result);
    }

    @Test
    void dotThenUndotReturnsAnEqualNestedStructureForListsAndMaps() {
        Map<String, Object> nested = PathFixtures.map(
                "list", PathFixtures.list("a", "b"),
                "map", PathFixtures.map("k", PathFixtures.list(1, 2)),
                "late", PathFixtures.map("1", "x", "2", "y"));

        Map<String, Object> result = Arr.undot(Arr.dot(nested));

        assertEquals(nested, result);
    }

    @Test
    void undotTreatsAStarAsAPlainKey() {
        Map<String, Object> result = Arr.undot(PathFixtures.map("a.*.b", 1));

        assertEquals(
                PathFixtures.map("a", PathFixtures.map("*", PathFixtures.map("b", 1))),
                result);
    }
}
