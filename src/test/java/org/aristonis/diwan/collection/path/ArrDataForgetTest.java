// --- about start ---
// desc: Tests Arr.dataForget with a string path and a segment list: a stored null is removed,
//   a missing path is a silent no-op, the no-op result is the root for a library node and a
//   read-only copy for a plain map or list, a list removal shifts the later indexes, the star
//   fans out only when more segments follow, keys that look like patterns are plain text, and
//   the result is read-only with the input unchanged and untouched branches shared. The segment
//   list is taken as given: a dotted or empty segment is one key, a run-time star still fans
//   out, a bad list throws, and both forms agree. A map with Integer keys keeps them: a plain
//   segment never matches one, and a star visits the value and keeps the key.
// outline: string path tests, segment list tests (flat key, star, empty segment, errors,
//   form equality, no-op result, input and sharing), Integer-keyed map tests
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.assertFullyReadOnly;
import static org.aristonis.diwan.collection.path.PathFixtures.assertReadOnly;
import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import org.aristonis.diwan.collection.path.PathFixtures.CountingMap;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrDataForgetTest {

    private static final int LIST_SIZE = 12;
    private static final String[] NON_INDEX_SEGMENTS = {"-1", "+1", "٣", "2147483648"};

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object node) {
        return (Map<String, Object>) node;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }

    private static List<Object> twelve() {
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < LIST_SIZE; i++) {
            items.add("e" + i);
        }
        return items;
    }

    private static void assertListShift(int index) {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("k", twelve()));
        List<Object> expected = twelve();
        expected.remove(index);

        Object result = Arr.dataForget(root, "k." + index);

        List<Object> shifted = asList(asMap(result).get("k"));
        assertEquals(expected, shifted);
        assertEquals(LIST_SIZE - 1, shifted.size());
        assertEquals(twelve(), root.get("k"));
        assertFullyReadOnly(result);
        assertFullyReadOnly(shifted);
    }

    private static void assertErrorCode(DiwanCollectionsErrorCode code, Runnable call) {
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class, call::run);

        assertEquals(code, error.errorCode());
        assertEquals(ErrorKind.USAGE, error.errorCode().kind());
    }

    // removing a value

    @Test
    void removesAStoredNull() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", null, "b", 1));

        Object result = Arr.dataForget(root, "a");

        assertEquals(map("b", 1), result);
        assertFullyReadOnly(result);
    }

    @Test
    void removesAMapKey() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("foo", "bar", "hello", "world"));

        Object result = Arr.dataForget(root, "foo");

        assertEquals(map("hello", "world"), result);
        assertEquals(map("foo", "bar", "hello", "world"), root);
    }

    @Test
    void removesANestedKeyAndKeepsTheOtherEntries() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("one", map("two", map("three", "x", "four", list("five")))));

        Object result = Arr.dataForget(root, "one.two.three");

        assertEquals(map("one", map("two", map("four", list("five")))), result);
        assertFullyReadOnly(result);
    }

    // Integer keys: a plain segment never matches one, a star visits the value and keeps the key

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> asObjectMap(Object node) {
        return (Map<Object, Object>) node;
    }

    @Test
    void integerKeyIsNeverMatchedByAPlainSegmentSoNothingIsRemoved() {
        Map<Integer, String> inner = new HashMap<>();
        inner.put(10, "x");
        Map<String, Object> root = map("m", inner);

        Object result = Arr.dataForget(root, "m.10");

        assertNotSame(root, result);
        assertEquals(map("m", inner), result);
        assertReadOnly(result);
        assertEquals(1, inner.size());
        assertEquals("x", inner.get(10));
    }

    @Test
    void starRemovesTheFieldOfAnIntegerKeyedValueAndKeepsTheKey() {
        Map<Integer, Object> inner = new HashMap<>();
        Map<String, Object> entry = map("k", 1, "j", 2);
        inner.put(10, entry);
        Map<String, Object> root = map("m", inner);

        Map<String, Object> result = asMap(Arr.dataForget(root, "m.*.k"));

        Map<Object, Object> written = asObjectMap(result.get("m"));
        assertEquals(Collections.<Object>singletonList(10), new ArrayList<>(written.keySet()));
        assertEquals(map("j", 2), written.get(10));
        assertEquals(map("k", 1, "j", 2), entry);
        assertSame(entry, inner.get(10));
    }

    // nothing to remove

    @Test
    void missingKeyReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("foo", "bar", "hello", "w"));

        assertSame(root, Arr.dataForget(root, "c"));
        assertSame(root, Arr.dataForget(root, "foo.deeper"));
    }

    @Test
    void nullRootGivesNull() {
        assertNull(Arr.dataForget(null, "a.b"));
    }

    @Test
    void scalarRootComesBackAsItself() {
        assertEquals(5, Arr.dataForget(5, "a"));
        assertEquals("x", Arr.dataForget("x", "a.b"));
    }

    @Test
    void scalarInTheWayReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", map("b", 1)));

        assertSame(root, Arr.dataForget(root, "a.b.c"));
    }

    @Test
    void storedNullInTheWayReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", null));

        assertSame(root, Arr.dataForget(root, "a.b"));
    }

    @Test
    void indexPastTheEndOrNotCanonicalReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("k", twelve()));

        assertSame(root, Arr.dataForget(root, "k.12"));
        assertSame(root, Arr.dataForget(root, "k.01"));
        assertSame(root, Arr.dataForget(root, "k.x"));
    }

    @Test
    void plainMapWithAMissingPathGivesAReadOnlyCopy() {
        HashMap<String, Object> root = new HashMap<>();
        root.put("a", 1);

        Object result = Arr.dataForget(root, "c");

        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void plainListWithAMissingPathGivesAReadOnlyCopy() {
        ArrayList<Object> root = list("a", "b");

        Object result = Arr.dataForget(root, "5");

        assertInstanceOf(List.class, result);
        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void laterChangeOfAPlainRootDoesNotChangeTheNoOpCopy() {
        HashMap<String, Object> root = new HashMap<>();
        root.put("a", list(1));
        Object before = deepCopyOf(root);

        Object result = Arr.dataForget(root, "c");
        root.put("z", 2);

        assertEquals(before, result);
        assertFalse(asMap(result).containsKey("z"));
    }

    @Test
    void laterChangeOfAPlainRootDoesNotChangeAChangedResult() {
        HashMap<String, Object> root = new HashMap<>();
        ArrayList<Object> inner = list(1, 2);
        root.put("l", inner);

        Object result = Arr.dataForget(root, "l.0");
        root.put("z", 2);
        inner.add(9);

        assertEquals(map("l", list(2)), result);
    }

    // list removal

    @Test
    void removingIndexZeroShiftsTheLaterElementsDown() {
        assertListShift(0);
    }

    @Test
    void removingIndexOneShiftsTheLaterElementsDown() {
        assertListShift(1);
    }

    @Test
    void removingIndexTwoShiftsTheLaterElementsDown() {
        assertListShift(2);
    }

    @Test
    void removingIndexTenShiftsTheLaterElementsDown() {
        assertListShift(10);
    }

    @Test
    void removingFromAListRootGivesAListOfOneLessElement() {
        EnumerableList<Object> root = EnumerableList.of(twelve());

        Object result = Arr.dataForget(root, "0");

        List<Object> expected = twelve();
        expected.remove(0);
        assertInstanceOf(List.class, result);
        assertEquals(expected, result);
        assertEquals(twelve(), root);
    }

    // malformed paths

    @Test
    void emptyPathThrowsPathMalformed() {
        assertErrorCode(DiwanCollectionsErrorCode.PATH_MALFORMED,
                () -> Arr.dataForget(map("a", 1), ""));
    }

    @Test
    void emptyMiddleSegmentThrowsPathMalformed() {
        assertErrorCode(DiwanCollectionsErrorCode.PATH_MALFORMED,
                () -> Arr.dataForget(map("a", 1), "a..b"));
    }

    @Test
    void trailingDotThrowsPathMalformed() {
        assertErrorCode(DiwanCollectionsErrorCode.PATH_MALFORMED,
                () -> Arr.dataForget(map("a", 1), "a."));
    }

    @Test
    void malformedPathThrowsAlsoWithANullRoot() {
        assertErrorCode(DiwanCollectionsErrorCode.PATH_MALFORMED,
                () -> Arr.dataForget(null, "a..b"));
    }

    @Test
    void nullPathThrowsNullPointerNamedPath() {
        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> Arr.dataForget(map(), (String) null));

        assertEquals("path", thrown.getMessage());
    }

    @Test
    void nullPathThrowsNullPointerNamedPathAlsoWithANullRoot() {
        NullPointerException thrown = assertThrows(NullPointerException.class,
                () -> Arr.dataForget(null, (String) null));

        assertEquals("path", thrown.getMessage());
    }

    // the star

    @Test
    void bareTrailingStarReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("rows", list("x", "y")));

        assertSame(root, Arr.dataForget(root, "rows.*"));
        assertSame(root, Arr.dataForget(root, "*"));
        assertEquals(list("x", "y"), root.get("rows"));
    }

    @Test
    void bareTrailingStarOnAPlainMapGivesAReadOnlyCopy() {
        HashMap<String, Object> root = new HashMap<>();
        root.put("rows", list("x", "y"));

        Object viaPath = Arr.dataForget(root, "rows.*");
        Object viaStar = Arr.dataForget(root, "*");

        assertNotSame(root, viaPath);
        assertEquals(root, viaPath);
        assertFullyReadOnly(viaPath);
        assertNotSame(root, viaStar);
        assertEquals(root, viaStar);
        assertFullyReadOnly(viaStar);
    }

    @Test
    void bareStarOnAPlainListGivesAReadOnlyCopy() {
        ArrayList<Object> root = list("x", "y");

        Object result = Arr.dataForget(root, "*");

        assertInstanceOf(List.class, result);
        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void bareStarOnNullAndScalarRootsDoesNothing() {
        assertNull(Arr.dataForget(null, "*"));
        assertEquals(5, Arr.dataForget(5, "*"));
    }

    @Test
    void starOverAnEmptyNodeReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", list()));

        assertSame(root, Arr.dataForget(root, "a.*.k"));
    }

    @Test
    void starFansOutOverEveryRowOfAList() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("x", list(list("a", "b"), list("c", "d"))));

        Object result = Arr.dataForget(root, "x.*.0");

        assertEquals(map("x", list(list("b"), list("d"))), result);
        assertFullyReadOnly(result);
    }

    @Test
    void starThenNonCanonicalOrPastTheEndIndexReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("x", list(list("a", "b"), list("c", "d"))));

        assertSame(root, Arr.dataForget(root, "x.*.01"));
        assertSame(root, Arr.dataForget(root, "x.*.1x"));
        assertSame(root, Arr.dataForget(root, "x.*.9"));
    }

    @Test
    void starKeepsScalarNullAndKeylessRowsAsTheSameInstances() {
        Map<String, Object> first = map("n", 1, "k", 1);
        Map<String, Object> last = map("n", 2);
        EnumerableMap<String, Object> root =
                EnumerableMap.of(map("a", list(first, 7, null, last)));

        List<Object> rows = asList(asMap(Arr.dataForget(root, "a.*.k")).get("a"));

        assertEquals(map("n", 1), rows.get(0));
        assertNotSame(first, rows.get(0));
        assertEquals(7, rows.get(1));
        assertNull(rows.get(2));
        assertSame(last, rows.get(3));
        assertEquals(map("n", 1, "k", 1), first);
    }

    @Test
    void doubleStarRemovesEveryNameOfAMap() {
        Map<String, Object> input = map("posts", list(
                map("comments", list(map("name", "a", "text", "t1"), map("name", "b"))),
                map("comments", list(map("name", "c", "text", "t3")))));
        Object before = deepCopyOf(input);

        Object result = Arr.dataForget(input, "posts.*.comments.*.name");

        assertEquals(map("posts", list(
                map("comments", list(map("text", "t1"), map())),
                map("comments", list(map("text", "t3"))))), result);
        assertEquals(before, input);
    }

    @Test
    void doubleStarRemovesEveryNameOfAList() {
        List<Object> input = list(
                map("comments", list(map("name", "a", "text", "t1"))),
                map("comments", list(map("name", "c", "text", "t3"))));
        Object before = deepCopyOf(input);

        Object result = Arr.dataForget(input, "*.comments.*.name");

        assertInstanceOf(List.class, result);
        assertEquals(list(
                map("comments", list(map("text", "t1"))),
                map("comments", list(map("text", "t3")))), result);
        assertEquals(before, input);
    }

    @Test
    void nestedStarsRemoveEveryLeafAndKeepTheOthers() {
        Map<String, Object> input = map("a", list(
                map("b", list(map("c", 1, "d", 2), map("c", 3, "d", 4))),
                map("b", list(map("c", 5, "d", 6)))));

        Object result = Arr.dataForget(input, "a.*.b.*.c");

        assertEquals(map("a", list(
                map("b", list(map("d", 2), map("d", 4))),
                map("b", list(map("d", 6))))), result);
    }

    @Test
    void starVisitsTheValuesOfAMap() {
        Map<String, Object> input = map("a", map("x", map("k", 1, "m", 2), "y", map("k", 3)));

        Object result = Arr.dataForget(input, "a.*.k");

        assertEquals(map("a", map("x", map("m", 2), "y", map())), result);
    }

    @Test
    void starKeepsTheOtherEntriesOfEachComment() {
        Map<String, Object> input = map("article", map("title", "t", "comments", list(
                map("comment", "c1", "name", "n1"), map("comment", "c2", "name", "n2"))));

        Object result = Arr.dataForget(input, "article.comments.*.name");

        assertEquals(map("article", map("title", "t", "comments", list(
                map("comment", "c1"), map("comment", "c2")))), result);
    }

    @Test
    void emptiedRowStaysAnEmptyList() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("x", list(list("a"), list("b", "c"))));

        Map<String, Object> result = asMap(Arr.dataForget(root, "x.*.0"));

        List<Object> rows = asList(result.get("x"));
        assertEquals(map("x", list(list(), list("c"))), result);
        assertInstanceOf(List.class, rows.get(0));
        assertEquals(0, asList(rows.get(0)).size());
        assertFullyReadOnly(result);
        assertFullyReadOnly(rows);
        assertFullyReadOnly(rows.get(1));
    }

    @Test
    void starOverAListOfListsRemovesTheIndexFromEveryInnerListAndShiftsIt() {
        Map<String, Object> root = map("m", list(list("a", "b"), list("c", "d", "e")));
        Object before = deepCopyOf(root);

        Map<String, Object> result = asMap(Arr.dataForget(root, "m.*.0"));

        List<Object> outer = asList(result.get("m"));
        assertEquals(2, outer.size());
        assertEquals(list("b"), outer.get(0));
        assertEquals(list("d", "e"), outer.get(1));
        assertEquals(before, root);
    }

    // keys that look like patterns

    @Test
    void keysThatLookLikePatternsAreRemovedAsPlainText() {
        String[] keys = {"a(b", "a+", "$x", "a\\b", "[a-z]", "x*"};
        for (String key : keys) {
            EnumerableMap<String, Object> root = EnumerableMap.of(
                    map("a(b", 1, "a+", 2, "$x", 3, "a\\b", 4, "[a-z]", 5, "x*", 6, "keep", 7));

            Map<String, Object> result = asMap(Arr.dataForget(root, key));

            assertEquals(root.size() - 1, result.size(), key);
            assertFalse(result.containsKey(key), key);
            assertEquals(7, result.get("keep"), key);
        }
    }

    @Test
    void patternKeyUnderAStarIsRemovedFromEveryRow() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("rows", list(map("[a-z]", 1, "x", 2), map("x", 3))));

        Object result = Arr.dataForget(root, "rows.*.[a-z]");

        assertEquals(map("rows", list(map("x", 2), map("x", 3))), result);
    }

    @Test
    void nonIndexSegmentsOnAListAreSilentNoOps() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("k", list("a", "b", "c"), "x", list(list("a"), list("b"))));

        for (String segment : NON_INDEX_SEGMENTS) {
            assertSame(root, Arr.dataForget(root, "k." + segment), segment);
            assertSame(root, Arr.dataForget(root, "x.*." + segment), segment);
        }
    }

    @Test
    void nonIndexSegmentsOnAMapRemoveTheKey() {
        for (String segment : NON_INDEX_SEGMENTS) {
            EnumerableMap<String, Object> root = EnumerableMap.of(
                    map("k", map(segment, 1, "o", 2)));

            Object result = Arr.dataForget(root, "k." + segment);

            assertEquals(map("k", map("o", 2)), result, segment);
        }
    }

    // input, sharing and read-only result

    @Test
    void inputStaysEqualToItsDeepCopyAndTheResultIsReadOnly() {
        Map<String, Object> root = map("a", list(map("k", 1, "j", 2), map("k", 3)), "b", 1);
        Object before = deepCopyOf(root);

        Map<String, Object> result = asMap(Arr.dataForget(root, "a.*.k"));

        assertEquals(before, root);
        assertEquals(Integer.valueOf(1), asMap(asList(root.get("a")).get(0)).get("k"));
        assertNotSame(root, result);
        List<Object> rows = asList(result.get("a"));
        assertEquals(map("j", 2), rows.get(0));
        assertFullyReadOnly(result);
        assertFullyReadOnly(rows);
        assertFullyReadOnly(rows.get(0));
    }

    @Test
    void untouchedBranchIsTheSameInstanceAndTheChangedBranchIsANewNode() {
        Map<String, Object> a = map("k", 1);
        Map<String, Object> b = map("m", 2);
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", a, "b", b));

        Map<String, Object> result = asMap(Arr.dataForget(root, "a.k"));

        assertSame(b, result.get("b"));
        assertNotSame(a, result.get("a"));
        assertEquals(map("k", 1), a);
    }

    // cost

    @Test
    void offPathBranchIsNeverReadOrCopiedAndComesBackAsTheSameInstance() {
        CountingMap off = PathFixtures.counting(map("x", "off"));
        EnumerableMap<String, Object> root =
                EnumerableMap.of(map("a", map("k", 1, "m", 2), "side", off));

        Map<String, Object> result = asMap(Arr.dataForget(root, "a.k"));

        assertSame(off, result.get("side"));
        assertEquals(0, off.getCalls());
        assertEquals(0, off.containsKeyCalls());
        assertEquals(0, off.entrySetCalls());
    }

    @Test
    void removalThatFindsNothingReadsOnlyThePath() {
        CountingMap off = PathFixtures.counting(map("x", "off"));
        CountingMap onPath = PathFixtures.counting(map("m", 1));
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", onPath, "side", off));

        Object result = Arr.dataForget(root, "a.k");

        assertSame(root, result);
        assertTrue(onPath.getCalls() <= 1);
        assertEquals(0, onPath.entrySetCalls());
        assertEquals(0, off.getCalls());
        assertEquals(0, off.containsKeyCalls());
        assertEquals(0, off.entrySetCalls());
    }

    // segment-list form

    @Test
    void segmentListNamesTheFlatKeyBesideTheNestedOne() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a.b", 1, "a", map("b", 2)));

        Object byList = Arr.dataForget(root, Arrays.asList("a.b"));
        Object byString = Arr.dataForget(root, "a.b");

        assertEquals(map("a", map("b", 2)), byList);
        assertEquals(map("a.b", 1, "a", map()), byString);
    }

    @Test
    void runTimeBuiltStarSegmentStillFansOut() {
        Map<String, Object> input = map("a", map("x", map("k", 1, "m", 2), "y", map("k", 3)));
        String star = new String("*");

        Object result = Arr.dataForget(input, Arrays.asList("a", star, "k"));

        assertEquals(map("a", map("x", map("m", 2), "y", map())), result);
    }

    @Test
    void emptySegmentInTheSegmentListIsTakenAsGiven() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("", 1, "a", 2));

        Object result = Arr.dataForget(root, Arrays.asList(""));

        assertEquals(map("a", 2), result);
    }

    @Test
    void emptySegmentInTheMiddleOfTheSegmentListIsAKey() {
        Map<String, Object> root = map("a", map("", map("b", 1, "c", 2)));
        Object before = deepCopyOf(root);

        Object result = Arr.dataForget(root, Arrays.asList("a", "", "b"));

        assertEquals(map("a", map("", map("c", 2))), result);
        assertEquals(before, root);
    }

    @Test
    void nullSegmentListThrowsNullPointerNamedSegments() {
        NullPointerException thrown = assertThrows(
                NullPointerException.class,
                () -> Arr.dataForget(map("a", 1), (List<String>) null));

        assertEquals("segments", thrown.getMessage());
    }

    @Test
    void nullSegmentElementThrowsNullPointerNamedSegmentsAlsoWithNullRoot() {
        List<String> segments = Arrays.asList("a", null);

        NullPointerException withRoot = assertThrows(
                NullPointerException.class, () -> Arr.dataForget(map("a", 1), segments));
        NullPointerException withoutRoot = assertThrows(
                NullPointerException.class, () -> Arr.dataForget(null, segments));

        assertEquals("segments", withRoot.getMessage());
        assertEquals("segments", withoutRoot.getMessage());
    }

    @Test
    void nullSegmentListThrowsNullPointerAlsoWithNullRoot() {
        NullPointerException thrown = assertThrows(
                NullPointerException.class, () -> Arr.dataForget(null, (List<String>) null));

        assertEquals("segments", thrown.getMessage());
    }

    @Test
    void emptySegmentListThrowsEmptyPath() {
        Map<String, Object> input = map("a", 1);

        assertErrorCode(DiwanCollectionsErrorCode.EMPTY_PATH,
                () -> Arr.dataForget(input, Collections.<String>emptyList()));
        assertErrorCode(DiwanCollectionsErrorCode.EMPTY_PATH,
                () -> Arr.dataForget(null, Collections.<String>emptyList()));
        assertEquals(map("a", 1), input);
    }

    @Test
    void stringPathAndSegmentListGiveEqualResultsForAPlainPath() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("a", map("b", map("c", 1, "d", 2))));

        Object byString = Arr.dataForget(root, "a.b.c");
        Object byList = Arr.dataForget(root, Arrays.asList("a", "b", "c"));

        assertEquals(byString, byList);
        assertEquals(map("a", map("b", map("d", 2))), byList);
    }

    @Test
    void stringPathAndSegmentListGiveEqualResultsForAWildcardPath() {
        Map<String, Object> input = map("a", list(map("k", 1, "j", 2), map("k", 3)));

        Object byString = Arr.dataForget(input, "a.*.k");
        Object byList = Arr.dataForget(input, Arrays.asList("a", "*", "k"));

        assertEquals(byString, byList);
        assertEquals(map("a", list(map("j", 2), map())), byList);
    }

    @Test
    void stringPathAndSegmentListGiveEqualResultsForANoOp() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", map("b", 1)));

        Object byString = Arr.dataForget(root, "a.x.y");
        Object byList = Arr.dataForget(root, Arrays.asList("a", "x", "y"));

        assertEquals(byString, byList);
        assertSame(root, byList);
    }

    @Test
    void segmentListNoOpReturnsTheSameInstanceForALibraryRoot() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", 1));

        Object result = Arr.dataForget(root, Arrays.asList("missing"));

        assertSame(root, result);
    }

    @Test
    void segmentListNoOpReturnsAReadOnlyCopyForAPlainRoot() {
        Map<String, Object> root = new HashMap<>(map("a", 1));

        Object result = Arr.dataForget(root, Arrays.asList("missing"));

        assertNotSame(root, result);
        assertEquals(map("a", 1), result);
        assertFullyReadOnly(result);
    }

    @Test
    void segmentListLeavesTheInputEqualToItsDeepCopyAndSharesUntouchedBranches() {
        Map<String, Object> keep = map("m", 2);
        Map<String, Object> root = map("a", list(map("k", 1, "j", 2), map("k", 3)), "b", keep);
        Object before = deepCopyOf(root);

        Map<String, Object> result = asMap(Arr.dataForget(root, Arrays.asList("a", "*", "k")));

        assertEquals(before, root);
        assertNotSame(root, result);
        assertSame(keep, result.get("b"));
        assertEquals(map("j", 2), asList(result.get("a")).get(0));
        assertFullyReadOnly(result);
    }
}
