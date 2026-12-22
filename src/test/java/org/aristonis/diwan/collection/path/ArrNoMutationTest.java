// --- about start ---
// desc: Tests that the Arr members accept read-only inputs, never change their input, share
//   every untouched branch with it and keep no static state.
// outline: frozen inputs per member, no hidden mutation, shared and copied nodes, read-only
//   list results, static state
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.junit.jupiter.api.Test;

class ArrNoMutationTest {

    private static final String FALLBACK = "fallback";

    /** The nested input each test builds for itself: maps, lists, a scalar, a null, a dot key. */
    private static Map<String, Object> nested() {
        return PathFixtures.map(
                "a", PathFixtures.map(
                        "b", PathFixtures.list(
                                PathFixtures.map("c", 1),
                                PathFixtures.map("d", 2)),
                        "e", "scalar"),
                "x", PathFixtures.map("y", 5),
                "n", null,
                "list", PathFixtures.list(10, 20, 30),
                "k.dot", "literal");
    }

    /** The nested input without its dotted key, which Arr.dot rejects. */
    private static Map<String, Object> nestedWithoutDottedKey() {
        Map<String, Object> input = nested();
        input.remove("k.dot");
        return input;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> frozenNested() {
        return (Map<String, Object>) PathFixtures.frozen(nested());
    }

    @SuppressWarnings("unchecked")
    private static Object child(Object node, Object key) {
        if (node instanceof Map) {
            return ((Map<String, Object>) node).get(key);
        }
        return ((List<Object>) node).get((Integer) key);
    }

    @Test
    void getOnReadOnlyInputReadsExistingMissingScalarAndListPaths() {
        Map<String, Object> input = frozenNested();

        assertDoesNotThrow(() -> Arr.get(input, "a.b.0.c", FALLBACK));
        assertEquals(1, Arr.get(input, "a.b.0.c", FALLBACK));
        assertEquals(FALLBACK, Arr.get(input, "a.zz", FALLBACK));
        assertEquals(FALLBACK, Arr.get(input, "a.e.q", FALLBACK));
        assertEquals(20, Arr.get(input, "list.1", FALLBACK));
        assertEquals(FALLBACK, Arr.get(input, "k.dot", FALLBACK));
        assertEquals(null, Arr.get(input, "n", FALLBACK));
    }

    @Test
    void getAsOnReadOnlyInputReadsTypedAndNullValues() {
        Map<String, Object> input = frozenNested();

        assertEquals(Optional.of("scalar"), Arr.getAs(input, "a.e", String.class));
        assertEquals(Optional.empty(), Arr.getAs(input, "n", String.class));
        assertEquals(Optional.empty(), Arr.getAs(input, "a.zz", String.class));
        assertEquals(Optional.of(30), Arr.getAs(input, "list.2", Integer.class));
    }

    @Test
    void hasOnReadOnlyInputChecksSinglePathsAndPathLists() {
        Map<String, Object> input = frozenNested();

        assertTrue(Arr.has(input, "a.b.1.d"));
        assertTrue(Arr.has(input, "n"));
        assertFalse(Arr.has(input, "a.e.q"));
        assertFalse(Arr.has(input, "list.3"));
        assertTrue(Arr.has(input, Arrays.asList("a.e", "x.y")));
        assertFalse(Arr.has(input, Arrays.asList("a.e", "k.dot")));
        assertFalse(Arr.has(input, Arrays.asList("a.e", "x.zz")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void setOnReadOnlyInputWritesAtExistingAndMissingPathsAndRefusesAScalar() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> existing = Arr.set(input, "a.b.0.c", 9);
        Map<String, Object> expectedExisting = nested();
        List<Object> existingB = (List<Object>) child(expectedExisting.get("a"), "b");
        ((Map<String, Object>) existingB.get(0)).put("c", 9);
        assertEquals(expectedExisting, existing);

        Map<String, Object> created = Arr.set(input, "new.deep.key", "v");
        Map<String, Object> expectedCreated = nested();
        expectedCreated.put("new", PathFixtures.map("deep", PathFixtures.map("key", "v")));
        assertEquals(expectedCreated, created);

        assertThrows(DiwanCollectionsException.class, () -> Arr.set(input, "a.e.q", "v"));
        assertEquals(nested(), input);
    }

    @Test
    @SuppressWarnings("unchecked")
    void forgetOnReadOnlyInputRemovesAtPathAndIgnoresDottedKeyAndMissingPath() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> expectedPath = nested();
        ((Map<String, Object>) expectedPath.get("a")).remove("e");
        assertEquals(expectedPath, Arr.forget(input, "a.e"));

        assertEquals(nested(), Arr.forget(input, "k.dot"));

        assertEquals(nested(), Arr.forget(input, "a.e.q"));
        assertEquals(nested(), Arr.forget(input, "zz.yy"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void dotOnReadOnlyInputFlattensMapsAndLists() {
        Map<String, Object> input =
                (Map<String, Object>) PathFixtures.frozen(nestedWithoutDottedKey());

        Map<String, Object> expected = PathFixtures.map(
                "a.b.0.c", 1,
                "a.b.1.d", 2,
                "a.e", "scalar",
                "x.y", 5,
                "n", null,
                "list.0", 10,
                "list.1", 20,
                "list.2", 30);

        assertEquals(expected, Arr.dot(input));
    }

    @Test
    void undotOnReadOnlyInputExpandsDotKeysIntoMapsAndLists() {
        @SuppressWarnings("unchecked")
        Map<String, Object> input = (Map<String, Object>) PathFixtures.frozen(PathFixtures.map(
                "a.b.0", 1,
                "a.b.1", 2,
                "c.d", "v",
                "z", null));
        Map<String, Object> expected = PathFixtures.map(
                "a", PathFixtures.map("b", PathFixtures.list(1, 2)),
                "c", PathFixtures.map("d", "v"),
                "z", null);

        assertEquals(expected, Arr.undot(input));
    }

    @Test
    void dataGetOnReadOnlyInputReadsPathsSegmentsAndWildcards() {
        Map<String, Object> input = frozenNested();

        assertEquals(1, Arr.dataGet(input, "a.b.0.c", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(input, "a.e.q", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(input, "k.dot", FALLBACK));
        assertEquals("literal", Arr.dataGet(input, Arrays.asList("k.dot"), FALLBACK));
        assertEquals(PathFixtures.list(1, null), Arr.dataGet(input, "a.b.*.c", FALLBACK));
        assertEquals(PathFixtures.list(10, 20, 30), Arr.dataGet(input, "list.*", FALLBACK));
        assertEquals(PathFixtures.list(1, 2), Arr.dataGet(input, "a.b.*.*", FALLBACK));
        assertEquals(FALLBACK, Arr.dataGet(input, "a.e.*", FALLBACK));
    }

    @Test
    @SuppressWarnings("unchecked")
    void dataSetOnReadOnlyInputWritesPathsSegmentsAndWildcards() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> expectedPath = nested();
        ((Map<String, Object>) expectedPath.get("x")).put("y", 6);
        assertEquals(expectedPath, Arr.dataSet(input, "x.y", 6));
        assertEquals(expectedPath, Arr.dataSet(input, Arrays.asList("x", "y"), 6));

        Map<String, Object> expectedStar = nested();
        List<Object> elements = (List<Object>) child(expectedStar.get("a"), "b");
        ((Map<String, Object>) elements.get(0)).put("c", 7);
        ((Map<String, Object>) elements.get(1)).put("c", 7);
        assertEquals(expectedStar, Arr.dataSet(input, "a.b.*.c", 7));
    }

    @Test
    void dataSetOnReadOnlyListRootWritesEveryElement() {
        Object input = PathFixtures.frozen(PathFixtures.list(
                PathFixtures.map("a", 1), PathFixtures.map("a", 2)));

        Object result = Arr.dataSet(input, "*.a", 0);

        assertEquals(
                PathFixtures.list(PathFixtures.map("a", 0), PathFixtures.map("a", 0)), result);
    }

    @Test
    void setLeavesPlainMutableInputEqualToItsCopy() {
        Map<String, Object> input = nested();
        Object before = PathFixtures.deepCopyOf(input);

        Arr.set(input, "a.b.0.c", 9);
        Arr.set(input, "new.deep.key", "v");
        assertThrows(DiwanCollectionsException.class, () -> Arr.set(input, "a.e.q", "v"));

        assertEquals(before, input);
    }

    @Test
    void forgetLeavesPlainMutableInputEqualToItsCopy() {
        Map<String, Object> input = nested();
        Object before = PathFixtures.deepCopyOf(input);

        Arr.forget(input, "a.e");
        Arr.forget(input, "list.1");
        Arr.forget(input, "k.dot");

        assertEquals(before, input);
    }

    @Test
    void undotLeavesPlainMutableInputEqualToItsCopy() {
        Map<String, Object> input = PathFixtures.map("a.b.0", 1, "a.b.1", 2, "c.d", "v");
        Object before = PathFixtures.deepCopyOf(input);

        Arr.undot(input);

        assertEquals(before, input);
    }

    @Test
    void dotLeavesPlainMutableInputEqualToItsCopy() {
        Map<String, Object> input = nestedWithoutDottedKey();
        Object before = PathFixtures.deepCopyOf(input);

        Arr.dot(input);

        assertEquals(before, input);
    }

    @Test
    void dataSetLeavesPlainMutableInputEqualToItsCopyIncludingWildcard() {
        Map<String, Object> input = nested();
        Object before = PathFixtures.deepCopyOf(input);

        Arr.dataSet(input, "x.y", 6);
        Arr.dataSet(input, "a.b.*.c", 7);
        Arr.dataSet(input, "list.*", 0);
        assertThrows(DiwanCollectionsException.class, () -> Arr.dataSet(input, "a.e.*", 0));

        assertEquals(before, input);
    }

    @Test
    void setSharesUntouchedBranchesAndCopiesPathNodes() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> result = Arr.set(input, "a.b.0.c", 9);

        assertSame(input.get("x"), result.get("x"));
        assertSame(input.get("list"), result.get("list"));
        assertNotSame(input.get("a"), result.get("a"));
        Object inputB = child(input.get("a"), "b");
        Object resultB = child(result.get("a"), "b");
        assertNotSame(inputB, resultB);
        assertNotSame(child(inputB, 0), child(resultB, 0));
        assertSame(child(inputB, 1), child(resultB, 1));
        assertSame(child(input.get("a"), "e"), child(result.get("a"), "e"));
    }

    @Test
    void forgetSharesUntouchedBranchesAndCopiesPathNodes() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> result = Arr.forget(input, "a.b.0.c");

        assertSame(input.get("x"), result.get("x"));
        assertSame(input.get("list"), result.get("list"));
        assertNotSame(input.get("a"), result.get("a"));
        Object inputB = child(input.get("a"), "b");
        Object resultB = child(result.get("a"), "b");
        assertNotSame(child(inputB, 0), child(resultB, 0));
        assertSame(child(inputB, 1), child(resultB, 1));
    }

    @Test
    @SuppressWarnings("unchecked")
    void dataSetSharesUntouchedBranchesAndCopiesPathNodes() {
        Map<String, Object> input = frozenNested();

        Map<String, Object> result = (Map<String, Object>) Arr.dataSet(input, "x.y", 6);

        assertSame(input.get("a"), result.get("a"));
        assertSame(input.get("list"), result.get("list"));
        assertNotSame(input.get("x"), result.get("x"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void aSetResultListIsReadOnlyAndLeavesTheInputUnchanged() {
        Map<String, Object> input = PathFixtures.map("l", PathFixtures.list("x"));

        Map<String, Object> result = Arr.set(input, "l.1", "y");

        assertReadOnlyList((List<Object>) result.get("l"));
        assertEquals(PathFixtures.map("l", PathFixtures.list("x")), input);
    }

    @Test
    @SuppressWarnings("unchecked")
    void aForgetResultListAfterAShiftIsReadOnlyAndLeavesTheInputUnchanged() {
        Map<String, Object> input = PathFixtures.map("l", PathFixtures.list("x", "y", "z"));

        Map<String, Object> result = Arr.forget(input, "l.0");

        List<Object> shifted = (List<Object>) result.get("l");
        assertEquals(PathFixtures.list("y", "z"), shifted);
        assertReadOnlyList(shifted);
        assertEquals(PathFixtures.map("l", PathFixtures.list("x", "y", "z")), input);
    }

    @Test
    @SuppressWarnings("unchecked")
    void callerMutationAfterTheCallLeavesCopiedPathNodesUnchanged() {
        Map<String, Object> setInput = twoBranches();
        Map<String, Object> forgetInput = twoBranches();
        Map<String, Object> dataSetInput = twoBranches();

        Map<String, Object> set = Arr.set(setInput, "a.b", 2);
        Map<String, Object> forgotten = Arr.forget(forgetInput, "a.b");
        Map<String, Object> dataSet = (Map<String, Object>) Arr.dataSet(dataSetInput, "a.b", 2);
        for (Map<String, Object> input : List.of(setInput, forgetInput, dataSetInput)) {
            ((Map<String, Object>) input.get("a")).put("b", 9);
            ((Map<String, Object>) input.get("a")).put("c", 9);
            ((Map<String, Object>) input.get("k")).put("x", 9);
        }

        assertEquals(2, Arr.get(set, "a.b", null));
        assertEquals(9, Arr.get(set, "k.x", null));
        assertFalse(Arr.has(forgotten, "a.b"));
        assertEquals(3, Arr.get(forgotten, "a.c", null));
        assertEquals(9, Arr.get(forgotten, "k.x", null));
        assertEquals(2, Arr.get(dataSet, "a.b", null));
        assertEquals(3, Arr.get(dataSet, "a.c", null));
        assertEquals(9, Arr.get(dataSet, "k.x", null));
    }

    private static Map<String, Object> twoBranches() {
        return PathFixtures.map(
                "a", PathFixtures.map("b", 1, "c", 3),
                "k", PathFixtures.map("x", 1));
    }

    private static void assertReadOnlyList(List<Object> list) {
        assertFalse(list.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> list.set(0, "z"));
        assertThrows(UnsupportedOperationException.class,
                () -> list.sort(Comparator.comparing(Object::toString)));
        assertThrows(UnsupportedOperationException.class, () -> list.replaceAll(item -> "z"));
        assertThrows(UnsupportedOperationException.class, () -> list.add("z"));
    }

    @Test
    void utilityClassesDeclareNoNonFinalStaticField() {
        for (Class<?> type : new Class<?>[] {
            Arr.class, PathGrammar.class, PathWalk.class, PathWriting.class,
            PathFlattening.class, TreeCopying.class}) {
            for (Field field : type.getDeclaredFields()) {
                if (field.isSynthetic() || !Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                assertTrue(Modifier.isFinal(field.getModifiers()),
                        type.getSimpleName() + "." + field.getName() + " must be final");
            }
        }
    }

    @Test
    void helperClassesAreNotPublic() {
        assertFalse(Modifier.isPublic(PathGrammar.class.getModifiers()));
        assertFalse(Modifier.isPublic(PathWalk.class.getModifiers()));
        assertFalse(Modifier.isPublic(PathWriting.class.getModifiers()));
        assertFalse(Modifier.isPublic(PathFlattening.class.getModifiers()));
        assertFalse(Modifier.isPublic(TreeCopying.class.getModifiers()));
    }
}
