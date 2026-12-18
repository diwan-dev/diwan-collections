// --- about start ---
// desc: Tests Arr.dataFill with a string path: the leaf rule, where the value is written only
//   where the last segment is missing, a stored null and every falsy value count as present, a
//   missing parent is created, a null root starts a map, a scalar root and malformed paths
//   throw, and the input stays unchanged; the star fan-out, list indexes, conflicts, the no-op
//   rule, shared branches, read-only results, the read cost, pattern-looking keys and Integer
//   keys, which a plain segment never matches and a star visits. The segment-list member is
//   tested in ArrDataFillSegmentListTest.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.aristonis.diwan.collection.path.PathFixtures.assertFullyReadOnly;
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

class ArrDataFillTest {

    private static final String KEY = "k";
    private static final String FILLER = "d";

    /** The most {@code get} calls the read of one filled row may make. */
    private static final int MAX_GET_CALLS_PER_FILLED_ROW = 3;

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object node) {
        return (Map<String, Object>) node;
    }

    private static void assertKept(Object present) {
        Map<String, Object> root = map(KEY, present);

        Map<String, Object> result = asMap(Arr.dataFill(root, KEY, FILLER));

        assertTrue(result.containsKey(KEY));
        assertEquals(present, result.get(KEY));
    }

    // the leaf rule

    @Test
    void keepsZeroAsPresent() {
        assertKept(0);
    }

    @Test
    void keepsEmptyStringAsPresent() {
        assertKept("");
    }

    @Test
    void keepsFalseAsPresent() {
        assertKept(false);
    }

    @Test
    void keepsEmptyListAsPresent() {
        assertKept(list());
    }

    @Test
    void keepsEmptyMapAsPresent() {
        assertKept(map());
    }

    @Test
    void keepsStoredNullAndDoesNotWriteTheValue() {
        Map<String, Object> result = asMap(Arr.dataFill(map(KEY, null), KEY, FILLER));

        assertTrue(result.containsKey(KEY));
        assertNull(result.get(KEY));
    }

    @Test
    void storesNullValueAsPresentKeyWhenKeyIsMissing() {
        Map<String, Object> result = asMap(Arr.dataFill(map(), KEY, null));

        assertTrue(result.containsKey(KEY));
        assertNull(result.get(KEY));
    }

    // plain keys, the Map form of the Laravel fill test

    @Test
    void writesMissingKeyAndKeepsPresentKey() {
        Object first = Arr.dataFill(map("foo", "bar"), "baz", "boom");
        Object second = Arr.dataFill(first, "baz", "noop");
        Object third = Arr.dataFill(second, "foo", "other");

        assertEquals(map("foo", "bar", "baz", "boom"), first);
        assertEquals(map("foo", "bar", "baz", "boom"), second);
        assertEquals(map("foo", "bar", "baz", "boom"), third);
    }

    @Test
    void secondFillWithDifferentValueLeavesTheFirst() {
        Object first = Arr.dataFill(map(), KEY, "one");

        Object second = Arr.dataFill(first, KEY, "two");

        assertEquals(map(KEY, "one"), second);
    }

    @Test
    void createsMissingParentAsMap() {
        Object result = Arr.dataFill(map(), "a.b", FILLER);

        assertEquals(map("a", map("b", FILLER)), result);
    }

    @Test
    void writesBesideAFlatKeyThatHoldsADot() {
        Object result = Arr.dataFill(map("a.b", 1), "a.b", FILLER);

        assertEquals(map("a.b", 1, "a", map("b", FILLER)), result);
    }

    // roots

    @Test
    void nullRootStartsAMap() {
        Object result = Arr.dataFill(null, "a.b", FILLER);

        assertEquals(map("a", map("b", FILLER)), result);
    }

    @Test
    void scalarRootThrowsConflictAtPositionZero() {
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dataFill(5, "a", FILLER));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(ErrorKind.DATA, error.errorCode().kind());
        assertEquals("dataFill", error.context().get("member"));
        assertEquals(0, error.context().get("position"));
    }

    // malformed paths

    @Test
    void emptyPathThrowsMalformed() {
        assertMalformed(map(), "");
    }

    @Test
    void trailingSeparatorThrowsMalformed() {
        assertMalformed(map(), "a.");
    }

    @Test
    void emptyMiddleSegmentThrowsMalformed() {
        assertMalformed(map(), "a..b");
    }

    @Test
    void malformedPathLeavesTheInputUnchanged() {
        Map<String, Object> root = map("a", map("b", 1));
        Object before = deepCopyOf(root);

        assertMalformed(root, "a..b");

        assertEquals(before, root);
    }

    @Test
    void nullPathThrowsNullPointerNamedPath() {
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataFill(map(), (String) null, FILLER));

        assertEquals("path", thrown.getMessage());
    }

    @Test
    void nullPathThrowsNullPointerNamedPathAlsoWithNullRoot() {
        NullPointerException thrown =
                assertThrows(
                        NullPointerException.class,
                        () -> Arr.dataFill(null, (String) null, FILLER));

        assertEquals("path", thrown.getMessage());
    }

    // input and result

    @Test
    void inputStaysUnchangedAndResultIsANewNode() {
        Map<String, Object> root = map("a", map("x", 1));
        Object before = deepCopyOf(root);

        Object result = Arr.dataFill(root, "a.z", FILLER);

        assertEquals(before, root);
        assertEquals(map("a", map("x", 1, "z", FILLER)), result);
        assertInstanceOf(Map.class, result);
    }

    // fan-out over the star

    @Test
    void starFillsOnlyTheRowsThatLackTheLeafAndKeepsTheFirstRowInstance() {
        EnumerableMap<String, Object> first = EnumerableMap.of(map("baz", "original"));
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("bar", EnumerableList.of(list(first, EnumerableMap.empty()))));

        Map<String, Object> result = asMap(Arr.dataFill(root, "bar.*.baz", "boom"));

        List<Object> rows = asList(result.get("bar"));
        assertSame(first, rows.get(0));
        assertEquals(map("baz", "boom"), rows.get(1));
    }

    @Test
    void nestedStarsFillOnlyTheCommentsWithoutAName() {
        Object root = map("posts", list(
                map("comments", list(map("name", "First"), map())),
                map("comments", list(map(), map("name", "Second")))));

        Object result = Arr.dataFill(root, "posts.*.comments.*.name", "Filled");

        assertEquals(map("posts", list(
                map("comments", list(map("name", "First"), map("name", "Filled"))),
                map("comments", list(map("name", "Filled"), map("name", "Second"))))), result);
    }

    @Test
    void scalarRowUnderAStarThrowsAtTheSecondRowAndLeavesTheInput() {
        Object root = map("rows", list(map("a", 1), 7));

        assertConflict(root, "rows.*.b", 2, "java.lang.Integer");
    }

    @Test
    void scalarThirdRowThrowsAndNoRowHoldsTheLeaf() {
        Map<String, Object> root = map("rows", list(map("a", 1), map("b", 2), 7));

        assertConflict(root, "rows.*.k", 2, "java.lang.Integer");

        for (Object row : asList(root.get("rows")).subList(0, 2)) {
            assertFalse(asMap(row).containsKey("k"));
        }
    }

    @Test
    void nullRowUnderAStarThrowsWithActualNullButBareStarOpensNothing() {
        Map<String, Object> root = EnumerableMap.of(map("rows", list(map("a", 1), null)));

        assertConflict(root, "rows.*.b", 2, "null");
        assertSame(root, Arr.dataFill(root, "rows.*", FILLER));
    }

    @Test
    void indexUnderAStarFillsEachRowAndKeepsTheRowThatHasIt() {
        EnumerableList<Object> second = EnumerableList.of(list("b", "c"));
        Map<String, Object> root = EnumerableMap.of(
                map("x", EnumerableList.of(list(list("a"), second))));

        Map<String, Object> result = asMap(Arr.dataFill(root, "x.*.1", FILLER));

        assertEquals(map("x", list(list("a", FILLER), list("b", "c"))), result);
        assertSame(second, asList(result.get("x")).get(1));
    }

    @Test
    void nonCanonicalIndexUnderAStarThrows() {
        assertConflict(map("x", list(list("a"), list("b", "c"))), "x.*.01", 2,
                "java.util.ArrayList");
    }

    @Test
    void starOverAMissingParentCreatesTheParentAndWritesNothing() {
        assertEquals(map("foo", map()), Arr.dataFill(map(), "foo.*.bar", FILLER));
    }

    @Test
    void starOverAnEmptyListChangesNothing() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("rows", list()));

        assertSame(root, Arr.dataFill(root, "rows.*.k", FILLER));
    }

    @Test
    void oneValueInstanceIsSharedByEveryRow() {
        List<Object> shared = new ArrayList<>();
        Map<String, Object> root = map("rows", list(map(), map(), map()));

        Map<String, Object> result = asMap(Arr.dataFill(root, "rows.*.k", shared));

        for (Object row : asList(result.get("rows"))) {
            assertSame(shared, asMap(row).get(KEY));
        }
    }

    // Integer keys: a plain segment never matches one, a write adds a String key beside it

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> asObjectMap(Object node) {
        return (Map<Object, Object>) node;
    }

    @Test
    void integerKeyStaysAndAStringKeyIsAddedBesideItOnFill() {
        Map<Integer, String> inner = new HashMap<>();
        inner.put(10, "x");
        Map<String, Object> root = map("m", inner);

        Map<String, Object> result = asMap(Arr.dataFill(root, "m.10", FILLER));

        Map<Object, Object> written = asObjectMap(result.get("m"));
        assertEquals(Arrays.<Object>asList(10, "10"), new ArrayList<>(written.keySet()));
        assertEquals("x", written.get(10));
        assertEquals(FILLER, written.get("10"));
        assertEquals(1, inner.size());
        assertEquals("x", inner.get(10));
    }

    @Test
    void starFillVisitsTheValueOfAnIntegerKeyAndKeepsTheKey() {
        Map<Integer, Object> inner = new HashMap<>();
        Map<String, Object> entry = map("j", 2);
        inner.put(10, entry);
        Map<String, Object> root = map("m", inner);

        Map<String, Object> result = asMap(Arr.dataFill(root, "m.*.k", FILLER));

        Map<Object, Object> written = asObjectMap(result.get("m"));
        assertEquals(Collections.<Object>singletonList(10), new ArrayList<>(written.keySet()));
        assertEquals(map("j", 2, "k", FILLER), written.get(10));
        assertEquals(map("j", 2), entry);
        assertSame(entry, inner.get(10));
    }

    // the no-op rule

    @Test
    void bareTrailingStarOnALibraryNodeReturnsTheSameInstance() {
        EnumerableMap<String, Object> root =
                EnumerableMap.of(map("rows", EnumerableList.of(list("x", "y"))));

        assertSame(root, Arr.dataFill(root, "rows.*", FILLER));
        assertSame(root, Arr.dataFill(root, "*", FILLER));
    }

    @Test
    void bareTrailingStarOnAPlainMapReturnsAReadOnlyCopy() {
        Map<String, Object> root = new HashMap<>(map("a", 1));

        Object result = Arr.dataFill(root, "*", FILLER);

        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void bareTrailingStarOnAPlainListReturnsAReadOnlyCopy() {
        List<Object> root = list("x", "y");

        Object result = Arr.dataFill(root, "*", FILLER);

        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void bareTrailingStarOnAnAdoptViewReturnsAReadOnlyCopy() {
        Map<String, Object> plain = map("a", 1);
        EnumerableMap<String, Object> view = EnumerableMap.adopt(plain);

        Object result = Arr.dataFill(view, "*", FILLER);

        assertNotSame(view, result);
        assertEquals(plain, result);
        plain.put("late", 2);
        assertFalse(asMap(result).containsKey("late"));
    }

    @Test
    void bareStarOnANullRootGivesNull() {
        assertNull(Arr.dataFill(null, "*", FILLER));
    }

    @Test
    void bareStarOnAScalarRootThrowsAtPositionZero() {
        assertConflict(5, "*", 0, "java.lang.Integer");
    }

    @Test
    void everyLeafPresentReturnsTheSameLibraryInstance() {
        EnumerableMap<String, Object> root = EnumerableMap.of(
                map("a", EnumerableMap.of(map("b", 1)), "c", 2));

        assertSame(root, Arr.dataFill(root, "a.b", FILLER));
        assertSame(root, Arr.dataFill(root, "c", FILLER));
    }

    @Test
    void everyLeafPresentOnAPlainRootReturnsAReadOnlyCopyThatIgnoresLaterChanges() {
        Map<String, Object> root = map("a", 1);

        Object result = Arr.dataFill(root, "a", FILLER);
        root.put("late", 2);

        assertNotSame(root, result);
        assertEquals(map("a", 1), result);
        assertFullyReadOnly(result);
    }

    @Test
    void everyLeafPresentOnAPlainListReturnsAReadOnlyCopy() {
        List<Object> root = list(map("a", 1));

        Object result = Arr.dataFill(root, "*.a", FILLER);

        assertNotSame(root, result);
        assertEquals(root, result);
        assertFullyReadOnly(result);
    }

    @Test
    void presentLeafUnderAStarReturnsTheSameInstanceForALibraryNode() {
        EnumerableList<Object> root = EnumerableList.of(list(map("a", 1), map("a", 2)));

        assertSame(root, Arr.dataFill(root, "*.a", FILLER));
    }

    // shared branches, read-only results

    @Test
    void untouchedBranchIsSharedAndTheValueIsStoredAsGiven() {
        Map<String, Object> branchB = map("y", 2);
        Map<String, Object> root = map("a", map("x", 1), "b", branchB);
        Object value = new ArrayList<>();

        Map<String, Object> result = asMap(Arr.dataFill(root, "a.z", value));

        assertSame(branchB, result.get("b"));
        assertNotSame(root.get("a"), result.get("a"));
        assertSame(value, asMap(result.get("a")).get("z"));
    }

    @Test
    void filledRowOfAChangedFillIsTheSameInstance() {
        Map<String, Object> filled = map("k", 1);
        Map<String, Object> root = map("rows", list(filled, map()));

        Map<String, Object> result = asMap(Arr.dataFill(root, "rows.*.k", FILLER));

        assertSame(filled, asList(result.get("rows")).get(0));
    }

    @Test
    void nodesTheCallCopiedAreReadOnlyAndTheInputKeepsItsIntegers() {
        Map<String, Object> root = map("a", list(map("n", 1), map("n", 2, KEY, 3)));
        Object before = deepCopyOf(root);

        Object result = Arr.dataFill(root, "a.*.k", FILLER);

        assertEquals(before, root);
        assertEquals(1, asMap(asList(root.get("a")).get(0)).get("n"));
        assertFullyReadOnly(result);
        assertFullyReadOnly(asMap(result).get("a"));
        assertFullyReadOnly(asList(asMap(result).get("a")).get(0));
    }

    @Test
    void conflictLeavesTheInputEqualToItsDeepCopy() {
        Map<String, Object> root = map("a", map("n", 1), "b", 5);
        Object before = deepCopyOf(root);

        assertConflict(root, "b.c", 1, "java.lang.Integer");

        assertEquals(before, root);
    }

    @Test
    void plainInputRootChangeAfterTheCallDoesNotShowInTheResult() {
        Map<String, Object> root = map("a", map("x", 1));

        Map<String, Object> result = asMap(Arr.dataFill(root, "a.z", FILLER));
        root.put("late", 2);

        assertFalse(result.containsKey("late"));
    }

    // list indexes

    @Test
    void listIndexesInsideTheListAreKeptAndTheSizeAppends() {
        Map<String, Object> root = map(KEY, list("p", "q", "r"));

        assertEquals(map(KEY, list("p", "q", "r")), Arr.dataFill(root, "k.0", FILLER));
        assertEquals(map(KEY, list("p", "q", "r")), Arr.dataFill(root, "k.1", FILLER));
        assertEquals(map(KEY, list("p", "q", "r")), Arr.dataFill(root, "k.2", FILLER));
        assertEquals(map(KEY, list("p", "q", "r", FILLER)), Arr.dataFill(root, "k.3", FILLER));
    }

    @Test
    void indexPastTheEndAndLeadingZeroThrowOnAList() {
        Map<String, Object> root = map(KEY, list("p", "q", "r"));

        assertConflict(root, "k.10", 1, "java.util.ArrayList");
        assertConflict(root, "k.01", 1, "java.util.ArrayList");
    }

    @Test
    void indexTenIsKeptOnAListOfTwelve() {
        List<Object> twelve = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            twelve.add(i);
        }
        Map<String, Object> root = map(KEY, twelve);

        assertEquals(map(KEY, twelve), Arr.dataFill(root, "k.10", FILLER));
    }

    @Test
    void notIndexSegmentsThrowOnAListAndAreKeysOnAMap() {
        for (String segment : notIndexSegments()) {
            assertConflict(map(KEY, list("p", "q", "r")), "k." + segment, 1,
                    "java.util.ArrayList");
            assertConflict(map("x", list(list("a"), list("b"))), "x.*." + segment, 2,
                    "java.util.ArrayList");
            assertEquals(map(KEY, map(segment, FILLER)),
                    Arr.dataFill(map(KEY, map()), "k." + segment, FILLER));
        }
    }

    private static List<String> notIndexSegments() {
        return Arrays.asList("-1", "+1", "\u0663", "2147483648", "99999999999");
    }

    // conflicts

    @Test
    void scalarInTheWayThrowsForEveryPathShape() {
        Map<String, Object> root = map("foo", "bar");

        assertConflict(root, "foo.*", 1, "java.lang.String");
        assertConflict(root, "foo.bar", 1, "java.lang.String");
        assertConflict(root, "foo.*.bar", 1, "java.lang.String");
    }

    @Test
    void storedNullInTheWayThrows() {
        Map<String, Object> root = map("foo", null);

        assertConflict(root, "foo.bar", 1, "null");
        assertConflict(root, "foo.*.bar", 1, "null");
    }

    // plain-text keys

    @Test
    void regexLookingKeysAreWrittenAsPlainKeys() {
        for (String key : Arrays.asList("a(b", "a+", "$x", "a\\b", "[a-z]")) {
            assertEquals(map(key, map("n", FILLER)), Arr.dataFill(map(), key + ".n", FILLER));
        }
    }

    @Test
    void aSegmentThatStartsWithAStarIsAPlainKey() {
        assertEquals(map("a", map("*b", FILLER)), Arr.dataFill(map(), "a.*b", FILLER));
    }

    @Test
    void patternLookingLeafKeyUnderAStarKeepsThePresentRowAndFillsTheEmptyRow() {
        for (String key : Arrays.asList("a+b", "x(1)", "$1", "a\\b")) {
            Map<String, Object> root = map("rows", list(map(key, 1), map()));
            Object before = deepCopyOf(root);

            Object result = Arr.dataFill(root, "rows.*." + key, FILLER);

            assertEquals(map("rows", list(map(key, 1), map(key, FILLER))), result);
            assertEquals(before, root);
        }
    }

    // created-parent shape, as dataSet

    @Test
    void createdParentHasTheShapeDataSetGives() {
        assertEquals(map("a", list(FILLER)), Arr.dataFill(map(), "a.0", FILLER));
        assertEquals(map("a", map("1", FILLER)), Arr.dataFill(map(), "a.1", FILLER));
        assertEquals(map("a", map("x", FILLER)), Arr.dataFill(map(), "a.x", FILLER));
        for (String path : Arrays.asList("a.0", "a.1", "a.x")) {
            assertEquals(Arr.dataSet(map(), path, FILLER), Arr.dataFill(map(), path, FILLER));
        }
    }

    // cost

    @Test
    void offPathBranchIsNeverReadAndComesBackAsTheSameInstance() {
        CountingMap off = PathFixtures.counting(map("x", "off"));
        Map<String, Object> root = map("a", map("n", 1), "side", off);

        Map<String, Object> result = asMap(Arr.dataFill(root, "a.z", FILLER));

        assertSame(off, result.get("side"));
        assertEquals(0, off.getCalls());
        assertEquals(0, off.containsKeyCalls());
        assertEquals(0, off.entrySetCalls());
    }

    @Test
    void filledRowIsReadWithoutIterationAndComesBackAsTheSameInstance() {
        CountingMap filled = PathFixtures.counting(map("k", 1));
        Map<String, Object> root = map("rows", list(filled, map()));

        Map<String, Object> result = asMap(Arr.dataFill(root, "rows.*.k", FILLER));

        assertSame(filled, asList(result.get("rows")).get(0));
        assertEquals(0, filled.entrySetCalls());
        assertEquals(0, filled.containsKeyCalls());
        assertTrue(filled.getCalls() <= MAX_GET_CALLS_PER_FILLED_ROW);
    }

    @Test
    void fillThatWritesNothingMakesNoCopyOfALibraryRoot() {
        EnumerableMap<String, Object> root = EnumerableMap.of(map("a", map("b", 1)));

        assertSame(root, Arr.dataFill(root, "a.b", FILLER));
    }

    @SuppressWarnings("unchecked")
    private static List<Object> asList(Object node) {
        return (List<Object>) node;
    }

    private static void assertConflict(Object root, String path, int position, String actual) {
        Object before = deepCopyOf(root);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataFill(root, path, FILLER));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals("dataFill", error.context().get("member"));
        assertEquals(position, error.context().get("position"));
        assertEquals(actual, error.context().get("actual"));
        assertEquals(before, root);
    }

    private static void assertMalformed(Object root, String path) {
        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class,
                        () -> Arr.dataFill(root, path, FILLER));

        assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
        assertEquals("dataFill", error.context().get("member"));
    }
}
