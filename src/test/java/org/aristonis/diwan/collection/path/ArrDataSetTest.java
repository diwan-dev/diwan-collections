// --- about start ---
// desc: Tests Arr.dataSet: path and segment forms, the wildcard, conflicts when a scalar or null
//   is in the way, root rules (null starts a map, scalar throws, map and list keep their type),
//   sharing of untouched branches and a read-only result, plus pins of today's behaviour for a
//   map with Integer keys, an empty list under a star and the type of a created parent.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.frozen;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrDataSetTest {

    private static final String EMPTY_PATH_MESSAGE =
            "diwan.collections.EMPTY_PATH: dataSet segments must not be empty";

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object node) {
        return (Map<String, Object>) node;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }

    private static void assertConflict(DiwanCollectionsException error, int position) {
        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertEquals("dataSet", error.context().get("member"));
        assertEquals(position, error.context().get("position"));
    }

    // write and build (path form)

    @Test
    void addsNewKeyAtTopLevel() {
        Object result = Arr.dataSet(map("foo", "bar"), "baz", "boom");

        assertEquals(map("foo", "bar", "baz", "boom"), result);
    }

    @Test
    void replacesExistingValue() {
        Object result = Arr.dataSet(map("foo", "bar", "baz", "boom"), "baz", "kaboom");

        assertEquals(map("foo", "bar", "baz", "kaboom"), result);
    }

    @Test
    void dataSetAtTheLastSegmentReplacesANodeWithChildren() {
        assertEquals(map("a", 5), Arr.dataSet(map("a", map("b", 1)), "a", 5));
        assertEquals(map("a", 5), Arr.dataSet(map("a", list(1, 2)), "a", 5));
    }

    @Test
    void starOverScalarThrowsAndLeavesTheInputUnchanged() {
        Object input = map("foo", "bar", "baz", "kaboom");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "foo.*", "noop"));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void scalarOnThePathThrowsAtTheSegmentThatCannotBeWritten() {
        Object input = map("foo", "bar", "baz", "kaboom");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "foo.bar", "boom"));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void scalarDeeperOnThePathReportsItsOwnPosition() {
        Object input = map("foo", map("bar", "boom"), "baz", "kaboom");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "baz.bar.x", "boom"));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void storedNullOnThePathThrows() {
        Object input = map("a", null);
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(input, "a.b", 1));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void buildsTheWholeTreeForAMissingDeepPath() {
        Object result = Arr.dataSet(map("foo", map("bar", "boom")), "baz.bar.boom.kaboom", "boom");

        assertEquals(
                map(
                        "foo", map("bar", "boom"),
                        "baz", map("bar", map("boom", map("kaboom", "boom")))),
                result);
    }

    @Test
    void emptySegmentInAStringPathThrowsMalformed() {
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(map(), "a..b", 1));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals("dataSet", error.context().get("member"));
    }

    @Test
    void emptySegmentInTheSegmentListIsTakenAsGiven() {
        Object result = Arr.dataSet(map(), Arrays.asList("a", "", "b"), 1);

        assertEquals(map("a", map("", map("b", 1))), result);
    }

    // star

    @Test
    void starInTheMiddleOverScalarThrows() {
        Object input = map("foo", "bar");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "foo.*.bar", "noop"));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void starOverAScalarThrowsAtTheStarPosition() {
        Object input = map("a", 5);
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "a.*.b", 1));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void starOverNullThrows() {
        Object input = map("a", null);
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(input, "a.*", 1));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    @Test
    void starOverANullElementThrowsAConflict() {
        Object input = map("a", list(map(), null));
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "a.*.b", 1));

        assertConflict(error, 2);
        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals("null", error.context().get("actual"));
        assertEquals(before, input);
    }

    @Test
    void scalarElementAmongContainersFailsTheWholeCall() {
        Object input = map("a", map("x", map(), "y", 5));
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "a.*.b", 1));

        assertConflict(error, 2);
        assertEquals(before, input);
    }

    @Test
    void lastStarReplacesEveryElementEvenWhenTheyAreScalars() {
        Object result = Arr.dataSet(map("a", map("x", 1, "y", 2)), "a.*", 0);

        assertEquals(map("a", map("x", 0, "y", 0)), result);
    }

    @Test
    void starInTheMiddleOverAListOfMapsWritesEach() {
        Object result = Arr.dataSet(map("a", list(map(), map())), "a.*.b", 1);

        assertEquals(map("a", list(map("b", 1), map("b", 1))), result);
    }

    @Test
    void starInTheMiddleWritesTheRestIntoEveryElement() {
        Object input = map("foo", map(), "bar", list(map("baz", "original"), map()));

        Object result = Arr.dataSet(input, "bar.*.baz", "boom");

        assertEquals(
                map("foo", map(), "bar", list(map("baz", "boom"), map("baz", "boom"))), result);
    }

    @Test
    void lastStarReplacesEveryElementAndKeepsAnEnumerableList() {
        Object input = map("foo", map(), "bar", list(map("baz", "original"), map()));

        Object result = Arr.dataSet(input, "bar.*", "overwritten");

        Object bar = asMap(result).get("bar");
        assertInstanceOf(EnumerableList.class, bar);
        assertEquals(list("overwritten", "overwritten"), bar);
    }

    @Test
    void lastStarOverMapKeepsTheKeys() {
        Object input = map("a", map("x", 1, "y", 2));

        Object result = Arr.dataSet(input, "a.*", "v");

        assertEquals(map("a", map("x", "v", "y", "v")), result);
    }

    @Test
    void starInTheMiddleOverMapKeepsTheKeys() {
        Object input = map("a", map("x", map("n", 1), "y", map()));

        Object result = Arr.dataSet(input, "a.*.k", "v");

        assertEquals(map("a", map("x", map("n", 1, "k", "v"), "y", map("k", "v"))), result);
    }

    @Test
    void starOverListKeepsThePositions() {
        Object input = map("a", list(1, 2, 3));

        Object result = Arr.dataSet(input, "a.*", "v");

        assertEquals(map("a", list("v", "v", "v")), result);
    }

    @Test
    void doubleStarFillsEveryComment() {
        Object input =
                map(
                        "posts",
                        list(
                                map("comments", list(map("name", "First"), map())),
                                map("comments", list(map(), map("name", "Second")))));

        Object result = Arr.dataSet(input, "posts.*.comments.*.name", "Filled");

        assertEquals(
                map(
                        "posts",
                        list(
                                map(
                                        "comments",
                                        list(map("name", "Filled"), map("name", "Filled"))),
                                map(
                                        "comments",
                                        list(map("name", "Filled"), map("name", "Filled"))))),
                result);
    }

    @Test
    void doubleStarLeavesTheInputUnchanged() {
        Object input =
                map(
                        "posts",
                        list(
                                map("comments", list(map("name", "First"), map())),
                                map("comments", list(map(), map("name", "Second")))));
        Object before = deepCopyOf(input);

        Arr.dataSet(input, "posts.*.comments.*.name", "Filled");

        assertEquals(before, input);
    }

    @Test
    void doubleStarWorksOnAReadOnlyInput() {
        Object input =
                frozen(
                        map(
                                "posts",
                                list(
                                        map("comments", list(map("name", "First"), map())),
                                        map("comments", list(map())))));

        Object result = Arr.dataSet(input, "posts.*.comments.*.name", "Filled");

        assertEquals(
                map(
                        "posts",
                        list(
                                map(
                                        "comments",
                                        list(map("name", "Filled"), map("name", "Filled"))),
                                map("comments", list(map("name", "Filled"))))),
                result);
    }

    @Test
    void starOverMissingKeyBuildsAnEmptyMap() {
        Object result = Arr.dataSet(map(), "a.*.b", "v");

        assertEquals(map("a", map()), result);
    }

    // star over a node that holds nothing to write to

    @Test
    void lastStarOverEmptyListKeepsAnEmptyList() {
        Object result = Arr.dataSet(map("a", list()), "a.*", "v");

        Object a = asMap(result).get("a");
        assertInstanceOf(EnumerableList.class, a);
        assertEquals(map("a", list()), result);
    }

    @Test
    void lastStarOverEmptyMapKeepsAnEmptyMap() {
        Object result = Arr.dataSet(map("a", map()), "a.*", "v");

        Object a = asMap(result).get("a");
        assertFalse(a instanceof List);
        assertEquals(map("a", map()), result);
    }

    @Test
    void lastStarOverScalarThrows() {
        Object input = map("a", 5);
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "a.*", "v"));

        assertConflict(error, 1);
        assertEquals(before, input);
    }

    // segment form

    @Test
    void segmentWithADotIsOneKey() {
        Object result = Arr.dataSet(map(), Collections.singletonList("first.name"), "Ada");

        Map<String, Object> root = asMap(result);
        assertEquals(1, root.size());
        assertEquals(map("first.name", "Ada"), root);
    }

    @Test
    void pathFormSplitsTheSameTextIntoNestedKeys() {
        Object result = Arr.dataSet(map(), "first.name", "Ada");

        assertEquals(map("first", map("name", "Ada")), result);
    }

    @Test
    void starSegmentIsTheWildcard() {
        Object input = map("a", list(map(), map()));

        Object result = Arr.dataSet(input, Arrays.asList("a", "*", "k"), "v");

        assertEquals(map("a", list(map("k", "v"), map("k", "v"))), result);
    }

    @Test
    void segmentFormBuildsADeepTree() {
        Object result = Arr.dataSet(map(), Arrays.asList("a", "b", "c"), 1);

        assertEquals(map("a", map("b", map("c", 1))), result);
    }

    @Test
    void listRootAppendsAtTheNextIndexAndStaysAList() {
        Object result = Arr.dataSet(list("x"), Collections.singletonList("1"), "y");

        assertInstanceOf(EnumerableList.class, result);
        assertEquals(list("x", "y"), result);
    }

    @Test
    void listRootWithAGapThrows() {
        Object input = list("x");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, Collections.singletonList("5"), "y"));

        assertConflict(error, 0);
        assertEquals(before, input);
    }

    @Test
    void listRootStaysAListWhenAnExistingIndexIsWritten() {
        Object result = Arr.dataSet(list("x", "y"), "1", "z");

        assertInstanceOf(EnumerableList.class, result);
        assertEquals(list("x", "z"), result);
    }

    @Test
    void listRootAppendsWithAStringPath() {
        Object result = Arr.dataSet(list("x", "y"), "2", "z");

        assertInstanceOf(EnumerableList.class, result);
        assertEquals(list("x", "y", "z"), result);
    }

    @Test
    void listRootReplacesAnExistingIndex() {
        Object result = Arr.dataSet(list("x", "z"), Collections.singletonList("0"), "y");

        assertEquals(list("y", "z"), result);
    }

    @Test
    void nonCanonicalIndexOnAListRootThrows() {
        Object input = list("x");
        Object before = deepCopyOf(input);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, Collections.singletonList("01"), "y"));

        assertConflict(error, 0);
        assertEquals(before, input);
    }

    @Test
    void emptySegmentListThrowsEmptyPathWithMemberContext() {
        DiwanCollectionsException thrown =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(map(), Collections.<String>emptyList(), "v"));

        assertEquals(DiwanCollectionsErrorCode.EMPTY_PATH, thrown.errorCode());
        assertEquals(Collections.singletonMap("member", "dataSet"), thrown.context());
        assertEquals(EMPTY_PATH_MESSAGE, thrown.getMessage());
    }

    @Test
    void nullSegmentListThrowsNullPointerNamedSegments() {
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataSet(map(), (List<String>) null, "v"));

        assertEquals("segments", thrown.getMessage());
    }

    @Test
    void nullSegmentThrowsNullPointerNamedSegments() {
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataSet(map(), Arrays.asList("a", null), "v"));

        assertEquals("segments", thrown.getMessage());
    }

    // roots and values

    @Test
    void nullRootBecomesAnEmptyMapBeforeTheWrite() {
        Object result = Arr.dataSet(null, "a.b", 1);

        assertInstanceOf(EnumerableMap.class, result);
        assertEquals(map("a", map("b", 1)), result);
    }

    @Test
    void scalarRootThrowsAtPositionZero() {
        for (Object root : new Object[] {5, "text"}) {
            DiwanCollectionsException error =
                    assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(root, "a", 1));

            assertConflict(error, 0);
        }
    }

    @Test
    void starOverScalarRootThrows() {
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(5, "*", "v"));

        assertConflict(error, 0);
    }

    @Test
    void nullValueIsStored() {
        Object result = Arr.dataSet(map(), "a.b", null);

        Map<String, Object> a = asMap(asMap(result).get("a"));
        assertTrue(a.containsKey("b"));
        assertEquals(map("a", map("b", null)), result);
    }

    @Test
    void mapRootGivesAnEnumerableMap() {
        Object result = Arr.dataSet(map("a", 1), "b", 2);

        assertInstanceOf(EnumerableMap.class, result);
    }

    // input unchanged, sharing, read-only

    @Test
    void inputIsUnchangedAfterAWrite() {
        Object input = map("a", map("b", 1), "c", list(1, 2));
        Object before = deepCopyOf(input);

        Arr.dataSet(input, "a.d", 2);
        Arr.dataSet(input, "c.*", 0);

        assertEquals(before, input);
    }

    @Test
    void writeWorksOnAReadOnlyInput() {
        Object input = frozen(map("a", map("b", 1)));

        Object result = Arr.dataSet(input, "a.c", 2);

        assertEquals(map("a", map("b", 1, "c", 2)), result);
    }

    @Test
    void untouchedBranchesAreSharedAndPathNodesAreCopied() {
        Map<String, Object> keep = map("x", 1);
        Map<String, Object> onPath = map("b", 1);
        Map<String, Object> input = map("keep", keep, "a", onPath);

        Map<String, Object> result = asMap(Arr.dataSet(input, "a.c", 2));

        assertSame(keep, result.get("keep"));
        assertNotSame(onPath, result.get("a"));
    }

    @Test
    void starWriteSharesBranchesOutsideThePath() {
        Map<String, Object> keep = map("x", 1);
        Map<String, Object> input = map("keep", keep, "a", list(map(), map()));

        Map<String, Object> result = asMap(Arr.dataSet(input, "a.*.k", "v"));

        assertSame(keep, result.get("keep"));
    }

    @Test
    void valueIsStoredAsGivenWithoutCopy() {
        Map<String, Object> value = map("x", 1);

        Map<String, Object> result = asMap(Arr.dataSet(map(), "a", value));

        assertSame(value, result.get("a"));
    }

    @Test
    void mapResultAndItsNestedNodesAreReadOnly() {
        Map<String, Object> result = asMap(Arr.dataSet(map("a", map("b", 1)), "a.c", 2));

        PathFixtures.assertReadOnly(result);
        PathFixtures.assertReadOnly(result.get("a"));
    }

    @Test
    void listResultAndItsNodesAreReadOnly() {
        Object result = Arr.dataSet(list(map("a", 1)), Arrays.asList("0", "b"), 2);

        PathFixtures.assertReadOnly(result);
        PathFixtures.assertReadOnly(asList(result).get(0));
    }

    @Test
    void starResultListIsReadOnly() {
        Map<String, Object> result = asMap(Arr.dataSet(map("a", list(1, 2)), "a.*", "v"));

        PathFixtures.assertReadOnly(result.get("a"));
    }

    @Test
    void mapRootStaysAMapEvenWithIndexLikeKeys() {
        Object overwritten = Arr.dataSet(map("0", "a", "1", "b"), "0", "z");
        Object appended = Arr.dataSet(map("0", "a"), "1", "b");
        Object fromNull = Arr.dataSet(null, "0", "z");

        assertInstanceOf(EnumerableMap.class, overwritten);
        assertEquals(map("0", "z", "1", "b"), overwritten);
        assertInstanceOf(EnumerableMap.class, appended);
        assertEquals(map("0", "a", "1", "b"), appended);
        assertInstanceOf(EnumerableMap.class, fromNull);
        assertEquals(map("0", "z"), fromNull);
    }

    @Test
    void nullRootStartsAMap() {
        assertEquals(map("a", 1), Arr.dataSet(null, "a", 1));
    }

    // pins of today's behaviour that later work must keep

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> asObjectMap(Object node) {
        return (Map<Object, Object>) node;
    }

    @Test
    void integerKeyStaysAndAStringKeyIsAddedBesideIt() {
        Map<Integer, String> inner = new HashMap<>();
        inner.put(10, "x");
        Map<String, Object> input = map("m", inner);

        Map<String, Object> result = asMap(Arr.dataSet(input, "m.10", "d"));

        Map<Object, Object> written = asObjectMap(result.get("m"));
        assertEquals(Arrays.<Object>asList(10, "10"), new ArrayList<>(written.keySet()));
        assertEquals("x", written.get(10));
        assertEquals("d", written.get("10"));
        assertEquals(1, inner.size());
        assertEquals("x", inner.get(10));
        assertSame(inner, input.get("m"));
    }

    @Test
    void starOverAnIntegerKeyedScalarThrowsLikeAnyScalar() {
        Map<Integer, String> inner = new HashMap<>();
        inner.put(10, "x");
        Map<String, Object> input = map("m", inner);
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataSet(input, "m.*.k", "v"));

        assertConflict(error, 2);
        assertEquals(1, inner.size());
        assertEquals("x", inner.get(10));
    }

    @Test
    void starVisitsTheValueOfAnIntegerKeyAndKeepsTheKey() {
        Map<Integer, Object> inner = new HashMap<>();
        Map<String, Object> entry = map("a", 1);
        inner.put(10, entry);
        Map<String, Object> input = map("m", inner);

        Map<String, Object> result = asMap(Arr.dataSet(input, "m.*.k", "v"));

        Map<Object, Object> written = asObjectMap(result.get("m"));
        assertEquals(Collections.<Object>singletonList(10), new ArrayList<>(written.keySet()));
        assertEquals(map("a", 1, "k", "v"), written.get(10));
        assertEquals(map("a", 1), entry);
        assertSame(entry, inner.get(10));
    }

    @Test
    void starOverAnEmptyCallerListReturnsANewEmptyReadOnlyList() {
        List<Object> rows = new ArrayList<>();
        Map<String, Object> input = map("rows", rows);

        Map<String, Object> result = asMap(Arr.dataSet(input, "rows.*.k", "v"));

        Object written = result.get("rows");
        assertInstanceOf(EnumerableList.class, written);
        assertNotSame(rows, written);
        assertTrue(asList(written).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> asList(written).add("v"));
        assertTrue(rows.isEmpty());
        assertSame(rows, input.get("rows"));
    }

    @Test
    void createdParentIsAListOnlyWhenItsKeysAreZeroUpwardInOrder() {
        Object fromZero = asMap(Arr.dataSet(map(), "a.0", "v")).get("a");
        Object fromOne = asMap(Arr.dataSet(map(), "a.1", "v")).get("a");
        Object fromName = asMap(Arr.dataSet(map(), "a.x", "v")).get("a");

        assertInstanceOf(EnumerableList.class, fromZero);
        assertEquals(list("v"), fromZero);
        assertInstanceOf(EnumerableMap.class, fromOne);
        assertEquals(map("1", "v"), fromOne);
        assertInstanceOf(EnumerableMap.class, fromName);
        assertEquals(map("x", "v"), fromName);
    }
}
