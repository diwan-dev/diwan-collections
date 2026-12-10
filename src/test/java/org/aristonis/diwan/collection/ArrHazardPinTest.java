// --- about start ---
// desc: Tests that pin the Java behaviour of Arr where it differs from the PHP array helpers,
//   one test per difference.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.PathFixtures.list;
import static org.aristonis.diwan.collection.PathFixtures.map;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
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
    void hazard2LiteralKeyFirstOnlyWhereLaravelDoesIt() {
        // PHP data_get and data_set never test a dotted key whole; here only get and forget do.
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(1, Arr.get(root, "a.b", null));
        assertEquals(2, Arr.dataGet(root, "a.b", null));
        assertEquals(1, Arr.dataGet(root, asList("a.b"), null));
        assertEquals(map("a.b", 1, "a", map("b", 9)), Arr.set(root, "a.b", 9));
        EnumerableMap<String, Object> forgotten = Arr.forget(root, "a.b");
        assertEquals(map("a", map("b", 2)), forgotten);
        assertEquals(2, Arr.get(forgotten, "a.b", null));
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
    void hazard4AListStaysAListAndAGapMakesAMap() {
        // PHP arrays are one type, so a gap changes nothing visible; Java switches to a map.
        Map<String, Object> root = map("a", list("x"));

        EnumerableMap<String, Object> appended = Arr.set(root, "a.1", "y");
        assertInstanceOf(EnumerableList.class, appended.get("a"));
        assertEquals(list("x", "y"), appended.get("a"));
        assertEquals(map("a", map("0", "x", "5", "y")), Arr.set(root, "a.5", "y"));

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
    void hazard6DotCollisionsTheLaterEntryWinsAtTheFirstPosition() {
        // PHP array_merge in Arr::dot has the same later-wins rule, pinned here for Java order.
        Map<String, Object> inner = map("b.c", 1);
        Map<String, Object> flat = map("c", 2);
        Map<String, Object> laterWins = map("a", inner, "a.b", flat);
        Map<String, Object> otherOrder = map("a.b", flat, "a", inner);

        assertEquals(map("a.b.c", 2), Arr.dot(laterWins));
        assertEquals(map("a.b.c", 1), Arr.dot(otherOrder));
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
    void hazard8AScalarOnThePathIsReplacedWithoutAnError() {
        // PHP data_set also overwrites a scalar silently; Java documents it and pins it.
        EnumerableMap<String, Object> written =
                Arr.set(map("products", "table"), "products.desk.price", 300);

        assertEquals(map("products", map("desk", map("price", 300))), written);
        assertEquals(map("foo", map()), Arr.dataSet(map("foo", "bar"), "foo.*.bar", "noop"));
    }

    @Test
    void hazard9EmptyAndTrailingSegments() {
        // PHP explode keeps empty segments the same way; Java also reads them as real keys.
        Object sentinel = new Object();
        Map<String, Object> root = map("", "bar", "x", map("", "baz"));
        Map<String, Object> nested = map("a", map("", map("b", "deep")));
        Map<String, Object> trailing = map("a", map("", "empty"));

        assertEquals("bar", Arr.get(root, "", sentinel));
        assertEquals("baz", Arr.get(root, "x.", sentinel));
        assertEquals("deep", Arr.get(nested, "a..b", sentinel));
        assertEquals("empty", Arr.get(trailing, "a.", sentinel));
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
    void hazard12ADeepButAcyclicNestingWorks() {
        // PHP arrays cannot contain themselves; Java documents cycles and pins only deep nesting.
        String path = deepPath();
        Map<String, Object> root = deepRoot();

        assertEquals("leaf", Arr.get(root, path, null));
        assertEquals("new", Arr.get(Arr.set(root, path, "new"), path, null));
        assertEquals(map(path, "leaf"), Arr.dot(root));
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
        assertThrows(ClassCastException.class, () -> Arr.dot(root));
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
