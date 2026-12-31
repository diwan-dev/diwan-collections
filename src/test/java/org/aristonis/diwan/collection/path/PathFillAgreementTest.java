// --- about start ---
// desc: Tests that the read that decides a fill and the write agree. For a table of roots and
//   paths, when the path is filled Arr.dataFill returns content equal to the input, and when it
//   is not filled the call either writes something that makes the result differ from the input
//   or throws PATH_SET_CONFLICT; the string path and its segment list give the same outcome.
// outline: plain, star, nested star, list, missing parent, stored null, scalar in the way,
//   empty container and bare trailing star cases
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.aristonis.diwan.collection.path.PathFixtures.deepCopyOf;
import static org.aristonis.diwan.collection.path.PathFixtures.list;
import static org.aristonis.diwan.collection.path.PathFixtures.map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.junit.jupiter.api.Test;

class PathFillAgreementTest {

    private static final String FILLER = "d";

    private record FillCase(Object root, String path) {
    }

    private static List<FillCase> cases() {
        List<FillCase> cases = new ArrayList<>();
        // plain
        cases.add(new FillCase(map("a", 1), "a"));
        cases.add(new FillCase(map("a", 1), "b"));
        cases.add(new FillCase(map("a", map("b", 1)), "a.b"));
        cases.add(new FillCase(map("a", map("b", 1)), "a.c"));
        // star and nested star
        cases.add(new FillCase(map("rows", list(map("k", 1), map("k", 2))), "rows.*.k"));
        cases.add(new FillCase(map("rows", list(map("k", 1), map())), "rows.*.k"));
        cases.add(new FillCase(map("rows", list(map())), "rows.*.k"));
        cases.add(new FillCase(
                map("a", list(map("b", list(map("k", 1)))), "z", 0), "a.*.b.*.k"));
        cases.add(new FillCase(
                map("a", list(map("b", list(map("k", 1), map())))), "a.*.b.*.k"));
        cases.add(new FillCase(map("a", map("x", map("k", 1), "y", map("k", 2))), "a.*.k"));
        cases.add(new FillCase(map("a", map("x", map("k", 1), "y", map())), "a.*.k"));
        // lists
        cases.add(new FillCase(list("x", "y"), "1"));
        cases.add(new FillCase(list("x", "y"), "2"));
        cases.add(new FillCase(list("x", "y"), "5"));
        cases.add(new FillCase(map("a", list("x", "y")), "a.0"));
        cases.add(new FillCase(map("a", list("x", "y")), "a.2"));
        cases.add(new FillCase(list(map("k", 1)), "0.k"));
        cases.add(new FillCase(list(map()), "0.k"));
        // missing parents
        cases.add(new FillCase(map(), "a.b.c"));
        cases.add(new FillCase(map("a", map()), "a.b.c"));
        cases.add(new FillCase(map("a", 1), "b.c"));
        // stored null
        cases.add(new FillCase(map("a", null), "a"));
        cases.add(new FillCase(map("a", map("b", null)), "a.b"));
        cases.add(new FillCase(map("a", null), "a.b"));
        cases.add(new FillCase(map("rows", list(map("k", null), map())), "rows.*.k"));
        cases.add(new FillCase(map("rows", list(null, map("k", 1))), "rows.*.k"));
        // scalar in the way
        cases.add(new FillCase(map("a", 5), "a.b"));
        cases.add(new FillCase(map("a", "text"), "a.b.c"));
        cases.add(new FillCase(map("rows", list(5)), "rows.*.k"));
        cases.add(new FillCase(5, "a"));
        // empty containers
        cases.add(new FillCase(map(), "a"));
        cases.add(new FillCase(list(), "0"));
        cases.add(new FillCase(map("rows", list()), "rows.*.k"));
        cases.add(new FillCase(map("rows", map()), "rows.*.k"));
        cases.add(new FillCase(map("rows", list(map("a", list()))), "rows.*.a.*.k"));
        // bare trailing star
        cases.add(new FillCase(map("rows", list("x", "y")), "rows.*"));
        cases.add(new FillCase(map("rows", map()), "rows.*"));
        cases.add(new FillCase(map("rows", list()), "rows.*"));
        cases.add(new FillCase(map("rows", 5), "rows.*"));
        cases.add(new FillCase(map("rows", null), "rows.*"));
        cases.add(new FillCase(map("rows", map("a", 1)), "rows.*"));
        cases.add(new FillCase(map(), "*"));
        cases.add(new FillCase(list("x"), "*"));
        cases.add(new FillCase(5, "*"));
        return cases;
    }

    @Test
    void fillAgreesWithTheReadThatDecidesItForEveryCase() {
        for (FillCase fillCase : cases()) {
            assertAgrees(fillCase.root(), fillCase.path());
        }
    }

    private static void assertAgrees(Object root, String path) {
        String label = describe(root, path);
        Object before = deepCopyOf(root);
        List<String> segments = PathGrammar.split(path, PathGrammar.MEMBER_DATA_FILL);
        boolean isFilled = PathWalk.isFilled(root, segments, 0);

        assertAgreesFor(isFilled, before, label, () -> Arr.dataFill(root, path, FILLER));
        assertAgreesFor(isFilled, before, label, () -> Arr.dataFill(root, segments, FILLER));
        assertEquals(before, root, label);
    }

    private static void assertAgreesFor(boolean isFilled, Object before, String label,
            Supplier<Object> fill) {
        if (isFilled) {
            assertEquals(before, fill.get(), "filled path must write nothing: " + label);
            return;
        }
        try {
            Object result = fill.get();
            assertNotEquals(before, result, "unfilled path must write something: " + label);
        } catch (DiwanCollectionsException error) {
            assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode(), label);
        }
    }

    @Test
    void unfilledCaseWithAScalarInTheWayThrowsPathSetConflict() {
        Object root = map("a", 5);

        DiwanCollectionsException error =
                assertThrows(
                        DiwanCollectionsException.class, () -> Arr.dataFill(root, "a.b", FILLER));

        assertEquals(DiwanCollectionsErrorCode.PATH_SET_CONFLICT, error.errorCode());
    }

    private static String describe(Object root, String path) {
        return "root " + root + ", path " + path;
    }
}
