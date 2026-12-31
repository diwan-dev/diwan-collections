// --- about start ---
// desc: Tests that pin the Java behaviour of Arr where it differs from the PHP array helpers,
//   one test per difference.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static java.util.Arrays.asList;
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

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.exception.DiwanCollectionsPathKeyNotSegmentException;
import org.junit.jupiter.api.Test;

class ArrHazardPinTest {

    private static final int DEEP_LEVELS = 200;
    private static final String DEEP_KEY = "k";

    @Test
    void hazard1NullIsNotMissing() {
        // PHP isset() and Arr::has treat a stored null as absent; Java keeps it present.
        Map<String, Object> root = map("foo", null);
        Object sentinel = new Object();

        assertNull(Arr.get(root, "foo", "d"));
        assertTrue(Arr.has(root, "foo"));
        assertSame(sentinel, Arr.get(root, "missing", sentinel));
        assertNull(Arr.get(root, "foo", sentinel));
    }

    @Test
    void hazard2AStringPathAlwaysWalksAndAFlatDottedKeyNeedsASegmentList() {
        // PHP Arr::get tests a dotted key whole first; here a String path always walks.
        Object sentinel = new Object();
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(2, Arr.get(root, "a.b", null));
        assertSame(sentinel, Arr.get(map("a.b", 1), "a.b", sentinel));
        assertEquals(2, Arr.dataGet(root, "a.b", null));
        assertEquals(1, Arr.dataGet(root, asList("a.b"), null));
        assertEquals(map("a.b", 1, "a", map("b", 9)), Arr.set(root, "a.b", 9));
        assertEquals(map("a.b", 1, "a", map()), Arr.forget(root, "a.b"));
    }

    @Test
    void hazard3OnlyCanonicalDigitsAreListIndexes() {
        // PHP casts "01" and "+1" to an int offset; Java accepts digits only, no sign or zero.
        Object sentinel = new Object();
        Map<String, Object> root = map("l", list("p", "q"));

        assertSame(sentinel, Arr.get(root, "l.01", sentinel));
        assertSame(sentinel, Arr.get(root, "l.+1", sentinel));
        assertSame(sentinel, Arr.get(root, "l.-1", sentinel));
        assertSame(sentinel, Arr.get(root, "l.1.0", sentinel));
        assertSame(sentinel, Arr.get(root, "l.99999999999", sentinel));
        assertEquals("q", Arr.get(root, "l.1", sentinel));
        assertEquals("x", Arr.get(map("01", "x"), "01", sentinel));
    }

    @Test
    void hazard4ACallerListStaysAListAndACreatedNodeWithAGapIsAMap() {
        // PHP arrays are one type, so a gap changes nothing visible; Java never retypes a list.
        Map<String, Object> root = map("a", list("x"));

        EnumerableMap<String, Object> appended = Arr.set(root, "a.1", "y");
        assertInstanceOf(EnumerableList.class, appended.get("a"));
        assertEquals(list("x", "y"), appended.get("a"));
        DiwanCollectionsException past =
                assertThrows(DiwanCollectionsException.class, () -> Arr.set(root, "a.5", "y"));
        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, past.errorCode());
        assertEquals(map("a", list("x")), root);
        assertEquals(map("l", map("1", "p")), Arr.set(map(), "l.1", "p"));

        EnumerableMap<String, Object> inOrder = Arr.undot(map("l.0", "p", "l.1", "q"));
        assertInstanceOf(EnumerableList.class, inOrder.get("l"));
        assertEquals(map("l", list("p", "q")), inOrder);
        assertEquals(map("l", map("1", "p", "0", "q")), Arr.undot(map("l.1", "p", "l.0", "q")));
    }

    @Test
    void hazard5TheInputStaysUnchangedAndUntouchedBranchesAreShared() {
        // PHP arrays copy on write by value; Java never changes the input and shares branches.
        Map<String, Object> m = new HashMap<>();
        m.put("a", map("x", 1));
        m.put("b", map("y", 2));
        Object originalA = m.get("a");
        Object originalB = m.get("b");

        EnumerableMap<String, Object> written = Arr.set(m, "a.x", 9);
        Arr.forget(m, "b.y");

        assertEquals(1, Arr.get(m, "a.x", null));
        assertEquals(2, Arr.get(m, "b.y", null));
        assertSame(originalB, written.get("b"));
        assertNotSame(originalA, written.get("a"));
    }

    @Test
    void hazard6ADottedKeyCannotCollideBecauseDotRejectsIt() {
        // PHP array_merge in Arr::dot lets a later entry win a collision; Java throws instead.
        Map<String, Object> inner = map("b.c", 1);
        Map<String, Object> flat = map("c", 2);
        Map<String, Object> dottedInside = map("a", inner, "a.b", flat);
        Map<String, Object> dottedFirst = map("a.b", flat, "a", inner);

        DiwanCollectionsException inside =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(dottedInside));
        DiwanCollectionsException first =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(dottedFirst));

        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, inside.errorCode());
        assertEquals(1, inside.context().get("depth"));
        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, first.errorCode());
        assertEquals(0, first.context().get("depth"));
    }

    @Test
    void hazard7OrderAndNullLeavesUnderOneAndTwoStars() {
        // PHP also keeps key order; a single star keeps null leaves, a double star drops them.
        List<Object> rows = list(map("email", "t"), map("name", "a"), map("name", "d"));
        Map<String, Object> noUsers = map("posts", list(map("title", "x"), map("title", "y")));
        Map<String, Object> ordered = new LinkedHashMap<>();
        ordered.put("y", map("email", "2"));
        ordered.put("x", map("email", "1"));

        assertEquals(list("t", null, null), Arr.dataGet(rows, "*.email", null));
        assertEquals(list(), Arr.dataGet(noUsers, "posts.*.users.*.name", null));
        assertEquals(list("2", "1"), Arr.dataGet(ordered, "*.email", null));
    }

    @Test
    void hazard8AScalarOnThePathThrowsAConflictAndTheInputStaysUnchanged() {
        // PHP data_set overwrites a scalar silently; Java refuses and keeps the input intact.
        Map<String, Object> products = map("products", "table");
        Map<String, Object> foo = map("foo", "bar");

        DiwanCollectionsException set = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(products, "products.desk.price", 300));
        DiwanCollectionsException dataSet = assertThrows(DiwanCollectionsException.class,
                () -> Arr.dataSet(foo, "foo.*.bar", "noop"));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, set.errorCode());
        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, dataSet.errorCode());
        assertEquals(map("products", "table"), products);
        assertEquals(map("foo", "bar"), foo);
    }

    @Test
    void hazard9EmptyAndTrailingSegmentsAreMalformed() {
        // PHP explode keeps empty segments as real keys; Java rejects them as a malformed path.
        Map<String, Object> root = map("", "bar", "x", map("", "baz"));
        String[] paths = {"", "x.", "a..b", ".a"};
        int[] positions = {0, 1, 1, 0};

        for (int i = 0; i < paths.length; i++) {
            String path = paths[i];
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.get(root, path, null));

            assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
            assertEquals("get", error.context().get("member"));
            assertEquals(positions[i], error.context().get("position"));
        }
    }

    @Test
    void hazard10ASupplierIsAValueNotAComputedDefault() {
        // PHP value() calls a Closure fallback; Java returns the Supplier itself uncalled.
        AtomicInteger calls = new AtomicInteger();
        Supplier<Object> supplier = () -> {
            calls.incrementAndGet();
            return "computed";
        };

        Object result = Arr.get(map(), "missing", supplier);

        assertSame(supplier, result);
        assertEquals(0, calls.get());
        assertFalse(hasFunctionalParameter());
    }

    @Test
    void hazard11OnlyMapAndListAreNodes() {
        // PHP walks any ArrayAccess object and iterable; Java walks only Map and List.
        Object sentinel = new Object();
        Set<Object> set = new HashSet<>(asList("a"));
        Map<String, Object> root = map(
                "p", new PathFixtures.Plain("n"), "s", set, "r", new String[] {"a"});

        assertSame(sentinel, Arr.get(root, "p.x", sentinel));
        assertSame(sentinel, Arr.get(root, "s.0", sentinel));
        assertSame(sentinel, Arr.get(root, "r.0", sentinel));
        assertSame(sentinel, Arr.dataGet(root, "s.*", sentinel));
    }

    @Test
    void hazard12ADeepButAcyclicNestingWorksAndACycleThrows() {
        // PHP arrays cannot contain themselves; Java accepts deep nesting and rejects a cycle.
        String path = deepPath();
        Map<String, Object> root = deepRoot();
        Map<String, Object> cyclic = new LinkedHashMap<>();
        cyclic.put("k", cyclic);

        assertEquals("leaf", Arr.get(root, path, null));
        assertEquals("new", Arr.get(Arr.set(root, path, "new"), path, null));
        assertEquals(map(path, "leaf"), Arr.dot(root));
        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> Arr.dot(cyclic));
        assertEquals(DiwanCollectionsErrorCode.PATH_CYCLE, error.errorCode());
    }

    @Test
    void hazard13NonStringKeysNeverMatch() {
        // PHP casts the integer key 10 to match "10"; Java never matches a non-String key.
        Object sentinel = new Object();
        Map<Integer, String> inner = new HashMap<>();
        inner.put(10, "x");
        Map<String, Object> root = map("m", inner);

        assertSame(sentinel, Arr.get(root, "m.10", sentinel));
        assertFalse(Arr.has(root, "m.10"));
        DiwanCollectionsPathKeyNotSegmentException error =
                assertThrows(
                        DiwanCollectionsPathKeyNotSegmentException.class, () -> Arr.dot(root));
        assertEquals(DiwanCollectionsErrorCode.PATH_KEY_NOT_SEGMENT, error.errorCode());
        assertEquals(map("member", "dot", "depth", 1), error.context());
    }

    private static boolean hasFunctionalParameter() {
        for (Method method : Arr.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            for (Class<?> type : method.getParameterTypes()) {
                if (type.getName().startsWith("java.util.function.")
                        || type.isAnnotationPresent(FunctionalInterface.class)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void falsyValuesAreStoredAndReadBack() {
        // PHP treats 0, "", false and empty arrays as falsy; Java keeps each as a stored value.
        Object sentinel = new Object();
        List<Object> values = asList(0, "", false, map(), list());

        for (Object v : values) {
            List<Map<String, ?>> roots = asList(
                    Arr.set(map(), "a.b", v),
                    (Map<String, ?>) Arr.dataSet(map(), "a.b", v),
                    Arr.undot(map("a.b", v)));
            for (Map<String, ?> r : roots) {
                Object read = Arr.get(r, "a.b", sentinel);
                if (v instanceof Map || v instanceof List) {
                    assertSame(v, read);
                    assertSame(v, Arr.dataGet(r, "a.b", sentinel));
                } else {
                    assertEquals(v, read);
                    assertEquals(v, Arr.dataGet(r, "a.b", sentinel));
                }
                assertTrue(Arr.has(r, "a.b"));
                assertEquals(Optional.of(v), Arr.getAs(r, "a.b", (Class) v.getClass()));
                assertSame(sentinel, Arr.get(r, "a.b.c", sentinel));
            }
        }
        assertEquals(list(0, "", false), Arr.dataGet(map("a", list(0, "", false)), "a.*", null));
    }

    @Test
    void keysWithRegexCharactersAreLiteral() {
        // A port that splits with a regex or builds a pattern from a key breaks on these keys.
        List<String> keys = asList("a+b", "x(1)", "$1", "a\\b", "[x]");
        LinkedHashMap<String, Object> inner = new LinkedHashMap<>();
        for (String k : keys) {
            inner.put(k, "v:" + k);
        }
        Map<String, Object> root = map("m", inner);

        for (String k : keys) {
            String path = "m." + k;
            LinkedHashMap<String, Object> withNew = new LinkedHashMap<>(inner);
            withNew.put(k, "new");
            LinkedHashMap<String, Object> without = new LinkedHashMap<>(inner);
            without.remove(k);

            assertEquals("v:" + k, Arr.get(root, path, null));
            assertTrue(Arr.has(root, path));
            assertEquals(map("m", withNew), Arr.set(root, path, "new"));
            assertEquals(map("m", without), Arr.forget(root, path));
            assertEquals("v:" + k, Arr.dataGet(root, path, null));
        }
        List<Object> expected = new java.util.ArrayList<>();
        for (String k : keys) {
            expected.add("v:" + k);
        }
        assertEquals(expected, Arr.dataGet(root, "m.*", null));
        assertEquals(root, Arr.undot(Arr.dot(root)));
    }

    private static String deepPath() {
        StringBuilder path = new StringBuilder(DEEP_KEY);
        for (int i = 1; i < DEEP_LEVELS; i++) {
            path.append('.').append(DEEP_KEY);
        }
        return path.toString();
    }

    private static Map<String, Object> deepRoot() {
        Object node = "leaf";
        for (int i = 0; i < DEEP_LEVELS; i++) {
            LinkedHashMap<String, Object> level = map(DEEP_KEY, node);
            node = level;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> root = (Map<String, Object>) node;
        return root;
    }
}
