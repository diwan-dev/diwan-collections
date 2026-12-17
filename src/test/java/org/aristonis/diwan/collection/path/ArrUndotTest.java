// --- about start ---
// desc: Tests Arr.undot: expanding dot keys into nested maps and lists, conflict order,
//   the list rule, the root kind, null keys, empty segments and the round trip with dot.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathKeyNotSegmentException;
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
    void undotRejectsALaterNestedKeyThroughAnEarlierScalar() {
        Map<String, Object> flat = PathFixtures.map("a", 1, "a.b", 2);

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.undot(flat));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals("undot", error.context().get("member"));
        assertEquals(1, error.context().get("position"));
    }

    @Test
    void undotAppendsToAnEarlierListWithoutChangingTheCallersList() {
        List<Object> given = PathFixtures.list("x");
        Map<String, Object> flat = PathFixtures.map("a", given, "a.1", "y");

        Map<String, Object> result = Arr.undot(flat);

        assertEquals(PathFixtures.map("a", PathFixtures.list("x", "y")), result);
        assertEquals(PathFixtures.list("x"), given);
    }

    @Test
    void undotBuildsAMapForAGapInTheIndexesWithoutError() {
        Map<String, Object> flat = PathFixtures.map("a.0", "x", "a.2", "y");

        Map<String, Object> result = Arr.undot(flat);

        Object node = result.get("a");
        assertInstanceOf(EnumerableMap.class, node);
        assertEquals(PathFixtures.map("0", "x", "2", "y"), node);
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
    void undotOrdersIndexesNumericallyNotAsText() {
        Map<String, Object> ordered = new LinkedHashMap<>();
        Object[] expectedItems = new Object[11];
        for (int i = 0; i <= 10; i++) {
            ordered.put("l." + i, "e" + i);
            expectedItems[i] = "e" + i;
        }

        Map<String, Object> result = Arr.undot(ordered);

        assertInstanceOf(EnumerableList.class, result.get("l"));
        assertEquals(PathFixtures.map("l", PathFixtures.list(expectedItems)), result);

        Map<String, Object> outOfOrder = PathFixtures.map(
                "l.0", "a", "l.1", "b", "l.10", "c", "l.2", "d");

        Map<String, Object> mixed = Arr.undot(outOfOrder);

        Object node = mixed.get("l");
        assertInstanceOf(EnumerableMap.class, node);
        assertEquals(List.of("0", "1", "10", "2"), List.copyOf(((Map<?, ?>) node).keySet()));
    }

    @Test
    void undotMakesANestedNodeWithZeroAndOneAList() {
        Map<String, Object> flat = PathFixtures.map("n.0", "a", "n.1", "b");

        Map<String, Object> result = Arr.undot(flat);

        assertInstanceOf(EnumerableMap.class, result);
        assertInstanceOf(EnumerableList.class, result.get("n"));
    }

    @Test
    void undotThrowsPathKeyNotSegmentForANullKey() {
        Map<String, Object> flat = new LinkedHashMap<>();
        flat.put(null, "v");

        DiwanCollectionsPathKeyNotSegmentException error =
                assertThrows(
                        DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.undot(flat));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(PathFixtures.map("member", "undot", "depth", 0), error.context());
    }

    @Test
    void undotRejectsAKeyWithAnEmptySegmentOrAnEmptyKey() {
        for (String key : new String[] {"a..b", "a.", ""}) {
            Map<String, Object> flat = PathFixtures.map(key, 1);

            DiwanCollectionsException error =
                    assertThrows(DiwanCollectionsException.class, () -> Arr.undot(flat));

            assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
            assertEquals("undot", error.context().get("member"));
        }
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
