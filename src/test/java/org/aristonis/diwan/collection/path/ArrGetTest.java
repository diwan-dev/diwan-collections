// --- about start ---
// desc: Tests Arr.get: dot path reads, the always-walk rule, canonical list indexes,
//   malformed paths, a stored null against a missing path, and values that are not nodes.
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.contracts.error.ErrorKind;
import org.junit.jupiter.api.Test;

class ArrGetTest {

    private static final String FALLBACK = "d";

    @Test
    void readsNestedKeyAndFallsBackForADottedKeyAlone() {
        Map<String, Object> nested = map("products", map("desk", map("price", 100)));
        Map<String, Object> dottedKey = map("products.desk", map("price", 100));

        assertEquals(map("price", 100), Arr.get(nested, "products.desk", FALLBACK));
        assertEquals(FALLBACK, Arr.get(dottedKey, "products.desk", FALLBACK));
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
    void dottedPathAlwaysWalksTheNestedBranch() {
        Map<String, Object> root = map("a.b", 1, "a", map("b", 2));

        assertEquals(2, Arr.get(root, "a.b", FALLBACK));
    }

    @Test
    void dottedKeyAloneGivesTheFallback() {
        Map<String, Object> root = map("a.b", 1);

        assertEquals("fb", Arr.get(root, "a.b", "fb"));
    }

    @Test
    void aPathWithoutADotReadsTheRootKey() {
        Map<String, Object> root = map("name", "taylor");

        assertEquals("taylor", Arr.get(root, "name", FALLBACK));
    }

    @Test
    void nestedBranchAnswersForANestedPath() {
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
    void canonicalIndexTenIsReadNumerically() {
        Object[] items = new Object[12];
        for (int i = 0; i < items.length; i++) {
            items[i] = "e" + i;
        }
        Map<String, Object> root = map("l", list(items));

        assertEquals("e10", Arr.get(root, "l.10", FALLBACK));
        assertEquals("e2", Arr.get(root, "l.2", FALLBACK));
        assertTrue(Arr.has(root, "l.10"));
    }

    @Test
    void findsAMapKeyWrittenWithALeadingZero() {
        Map<String, Object> root = map("01", "x");

        assertEquals("x", Arr.get(root, "01", FALLBACK));
    }

    @Test
    void rejectsAPathWithAnEmptySegmentAtItsFirstEmptyPosition() {
        Map<String, Object> root = map("", map("", "bar"), "a", map("", 5));
        String[] paths = {"", ".", "a.", ".a", "a..b"};
        int[] positions = {0, 0, 1, 0, 1};

        for (int i = 0; i < paths.length; i++) {
            String path = paths[i];
            DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                    () -> Arr.get(root, path, FALLBACK));

            assertEquals(DiwanCollectionsErrorCode.PATH_MALFORMED, error.errorCode());
            assertEquals(ErrorKind.USAGE, error.errorCode().kind());
            assertEquals("get", error.context().get("member"));
            assertEquals(positions[i], error.context().get("position"));
            assertEquals(2, error.context().size());
        }
    }

    @Test
    void malformedPathErrorHoldsNoPathText() {
        Map<String, Object> root = map("secret", map("x", 1));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.get(root, "secret..x", FALLBACK));

        assertFalse(error.getMessage().contains("secret"));
        assertFalse(error.context().toString().contains("secret"));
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
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> Arr.set(map("a", list("p")), "a.4294967296", "z"));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
        assertEquals(1, error.context().get("position"));
        assertEquals("set", error.context().get("member"));
    }
}
