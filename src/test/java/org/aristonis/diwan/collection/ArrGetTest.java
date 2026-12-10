// --- about start ---
// desc: Tests Arr.get: dot path reads, the literal root key, canonical list indexes,
//   empty segments, a stored null against a missing path, and values that are not nodes.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.aristonis.diwan.collection.PathFixtures.list;
import static org.aristonis.diwan.collection.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class ArrGetTest {

    private static final String FALLBACK = "d";

    @Test
    void readsNestedKeyAndFindsLiteralKeyForm() {
        Map<String, Object> nested = map("products", map("desk", map("price", 100)));
        Map<String, Object> literal = map("products.desk", map("price", 100));

        assertEquals(map("price", 100), Arr.get(nested, "products.desk", FALLBACK));
        assertEquals(map("price", 100), Arr.get(literal, "products.desk", FALLBACK));
    }

    @Test
    void readsListElementsByIndexInsideAPath() {
        Map<String, Object> root =
                map("products", list(map("name", "desk"), map("name", "chair")));

        assertEquals("desk", Arr.get(root, "products.0.name", FALLBACK));
        assertEquals("chair", Arr.get(root, "products.1.name", FALLBACK));
    }

    @Test
    void returnsLeafValueAtADeepPath() {
        Map<String, Object> root = map("products", map("desk", map("price", 100)));

        assertEquals(100, Arr.get(root, "products.desk.price", 7));
    }

    @Test
    void returnsFallbackForAMissingPath() {
        Map<String, Object> root = map("names", map("developer", "taylor"));

        assertEquals("dayle", Arr.get(root, "names.otherDeveloper", "dayle"));
        assertEquals(7, Arr.get(map("products", map("desk", map("price", 100))),
                "products.chair.price", 7));
    }

    @Test
    void returnsFallbackWhenAScalarSitsOnThePath() {
        Map<String, Object> root = map("products", map("desk", map("price", 100)));

        assertEquals(7, Arr.get(root, "products.desk.price.x", 7));
        assertEquals(FALLBACK, Arr.get(map("a", 1), "a.b", FALLBACK));
    }

    @Test
    void returnsFallbackWhenANullSitsOnThePath() {
        Map<String, Object> root = map("foo", null, "bar", map("baz", null));

        assertEquals(FALLBACK, Arr.get(root, "bar.baz.x", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "foo.x", FALLBACK));
    }

    @Test
    void allowsANullFallbackForAMissingPath() {
        assertNull(Arr.get(map("a", 1), "b", null));
    }

    @Test
    void returnsFallbackOnAnEmptyRoot() {
        assertEquals(FALLBACK, Arr.get(map(), "a.b", FALLBACK));
        assertNull(Arr.get(map(), "a", null));
    }

    @Test
    void returnsAStoredNullAsNullNotTheFallback() {
        Map<String, Object> root = map("foo", null);

        assertNull(Arr.get(root, "foo", FALLBACK));
        assertEquals(true, Arr.has(root, "foo"));
    }

    @Test
    void returnsTheSentinelFallbackOnlyForAMissingPath() {
        Object sentinel = new Object();
        Map<String, Object> root = map("foo", null);

        assertSame(sentinel, Arr.get(root, "missing", sentinel));
        assertNull(Arr.get(root, "foo", sentinel));
    }

    @Test
    void literalKeyWinsOverTheNestedBranch() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(1, Arr.get(root, "a.b", FALLBACK));
    }

    @Test
    void literalKeyIsTriedEvenWhenThePathHasNoDot() {
        Map<String, Object> root = map("name", "taylor");

        assertEquals("taylor", Arr.get(root, "name", FALLBACK));
    }

    @Test
    void nestedBranchAnswersWhenNoLiteralKeyExists() {
        Map<String, Object> root = map("products", map("desk", map("price", 1)));

        assertEquals(map("price", 1), Arr.get(root, "products.desk", FALLBACK));
    }

    @Test
    void stepsIntoAListOnlyByCanonicalIndex() {
        Map<String, Object> root = map("l", list("p", "q"));

        assertEquals("q", Arr.get(root, "l.1", FALLBACK));
        assertEquals("p", Arr.get(root, "l.0", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.01", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.+1", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.-1", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.1.0", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.99999999999", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "l.2", FALLBACK));
    }

    @Test
    void findsAMapKeyWrittenWithALeadingZero() {
        Map<String, Object> root = map("01", "x");

        assertEquals("x", Arr.get(root, "01", FALLBACK));
    }

    @Test
    void readsTheEmptyPathFromTheEmptyRootKey() {
        Map<String, Object> root = map("", "bar", "x", map("", "baz"));

        assertEquals("bar", Arr.get(root, "", FALLBACK));
    }

    @Test
    void readsTheDotPathAsTwoEmptySegments() {
        Map<String, Object> root = map("", map("", "bar"));

        assertEquals("bar", Arr.get(root, ".", FALLBACK));
    }

    @Test
    void readsATrailingEmptySegmentAsTheEmptyKey() {
        Map<String, Object> root = map("", "bar", "x", map("", "baz"), "a", map("", 5));

        assertEquals("baz", Arr.get(root, "x.", FALLBACK));
        assertEquals(5, Arr.get(root, "a.", FALLBACK));
    }

    @Test
    void walksAnEmptyMiddleSegment() {
        Map<String, Object> root = map("a", map("", map("b", "deep")));

        assertEquals("deep", Arr.get(root, "a..b", FALLBACK));
    }

    @Test
    void returnsASupplierFallbackAsAValueWithoutCallingIt() {
        AtomicInteger calls = new AtomicInteger();
        Supplier<String> supplier = () -> {
            calls.incrementAndGet();
            return "computed";
        };

        Object result = Arr.get(map("a", 1), "missing", supplier);

        assertSame(supplier, result);
        assertEquals(0, calls.get());
    }

    @Test
    void doesNotStepIntoAPojoASetOrAnArray() {
        Map<String, Object> root = map(
                "p", new PathFixtures.Plain("x"),
                "s", new java.util.LinkedHashSet<Object>(list("a")),
                "r", new String[] {"a"});

        assertEquals(FALLBACK, Arr.get(root, "p.name", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "s.0", FALLBACK));
        assertEquals(FALLBACK, Arr.get(root, "r.0", FALLBACK));
    }

    @Test
    void doesNotReachANonStringKeyThroughASegment() {
        Map<Integer, String> inner = new LinkedHashMap<>();
        inner.put(10, "x");
        Map<String, Object> root = map("m", inner);

        assertEquals(FALLBACK, Arr.get(root, "m.10", FALLBACK));
        assertEquals(false, Arr.has(root, "m.10"));
    }

    @Test
    void readsNestedLibraryMapsAndLists() {
        Map<String, Object> built = Arr.set(Arr.set(map(), "a.x", 1), "l.0", "p");

        assertEquals(1, Arr.get(built, "a.x", FALLBACK));
        assertEquals("p", Arr.get(built, "l.0", FALLBACK));
        assertEquals(FALLBACK, Arr.get(built, "l.1", FALLBACK));
    }

    @Test
    void returnsTheStoredObjectItselfForMapListAndLeaf() {
        Map<String, Object> inner = map("x", 1);
        Object listValue = list("p", "q");
        Object leaf = new PathFixtures.Plain("leaf");
        Map<String, Object> root = map("a", map("m", inner, "l", listValue, "leaf", leaf));

        assertSame(inner, Arr.get(root, "a.m", FALLBACK));
        assertSame(listValue, Arr.get(root, "a.l", FALLBACK));
        assertSame(leaf, Arr.get(root, "a.leaf", FALLBACK));
    }

    @Test
    void indexOverflowNeverReachesAnElement() {
        Object sentinel = new Object();
        Map<String, Object> root = map("l", list("p", "q"));
        String[] paths = {"l.2147483648", "l.4294967296", "l.18446744073709551616"};

        for (String path : paths) {
            assertSame(sentinel, Arr.get(root, path, sentinel));
            assertFalse(Arr.has(root, path));
        }
        EnumerableMap<String, Object> written =
                Arr.set(map("a", list("p")), "a.4294967296", "z");
        assertEquals(map("a", map("0", "p", "4294967296", "z")), written);
        assertFalse(written.get("a") instanceof List);
    }
}
