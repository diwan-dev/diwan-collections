// --- about start ---
// desc: Tests that a null newList result fails with NULL_CALLBACK_RESULT in every operation.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class SubclassHookFailureTest {

    private static final String CODE_PREFIX = "diwan.collections.NULL_CALLBACK_RESULT: ";

    private static class Base extends AbstractEnumerableList<String> {
        private final List<String> items;

        Base(List<String> elements) {
            this.items = new ArrayList<>(elements);
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }
    }

    private static final class Broken extends Base {
        Broken(List<String> elements) {
            super(elements);
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            return null;
        }
    }

    private static final class Throwing extends Base {
        Throwing(List<String> elements) {
            super(elements);
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            throw new IllegalStateException("no result list");
        }
    }

    private static Broken broken() {
        return new Broken(asList("b", "a", "b", "c"));
    }

    private static void assertNullResult(String member, Consumer<Broken> operation) {
        Broken receiver = broken();

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> operation.accept(receiver));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", member, "argument", "newList"), error.context());
        assertTrue(error.getMessage().startsWith(CODE_PREFIX));
        assertEquals(asList("b", "a", "b", "c"), new ArrayList<>(receiver));
    }

    @Test
    void sortedByRejectsANullNewListResult() {
        assertNullResult("sortedBy", list -> list.sortedBy(element -> element));
    }

    @Test
    void sortUsingRejectsANullNewListResult() {
        assertNullResult("sortUsing", list -> list.sortUsing(Comparator.naturalOrder()));
    }

    @Test
    void uniqueRejectsANullNewListResult() {
        assertNullResult("unique", Broken::unique);
    }

    @Test
    void duplicatesRejectsANullNewListResult() {
        assertNullResult("duplicates", Broken::duplicates);
    }

    @Test
    void diffRejectsANullNewListResult() {
        assertNullResult("diff", list -> list.diff(asList("x")));
    }

    @Test
    void intersectionRejectsANullNewListResult() {
        assertNullResult("intersection", list -> list.intersection(asList("a")));
    }

    @Test
    void filterRejectsANullNewListResult() {
        assertNullResult("filter", list -> list.filter(element -> true));
    }

    @Test
    void rejectRejectsANullNewListResult() {
        assertNullResult("reject", list -> list.reject(element -> false));
    }

    @Test
    void concatRejectsANullNewListResult() {
        assertNullResult("concat", list -> list.concat(asList("z")));
    }

    @Test
    void reverseRejectsANullNewListResult() {
        assertNullResult("reverse", Broken::reverse);
    }

    @Test
    void partitionRejectsANullNewListResult() {
        assertNullResult("partition", list -> list.partition(element -> true));
    }

    @Test
    void padStillWorksWhenNewListReturnsNull() {
        EnumerableList<String> padded = broken().pad(6, "z");

        assertEquals(asList("b", "a", "b", "c", "z", "z"), padded);
    }

    @Test
    void mapStillWorksWhenNewListReturnsNull() {
        EnumerableList<String> mapped = broken().map(String::toUpperCase);

        assertEquals(asList("B", "A", "B", "C"), mapped);
    }

    @Test
    void newListFailureIsPassedOnUnchanged() {
        Throwing receiver = new Throwing(asList("b", "a"));

        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> receiver.filter(element -> true));

        assertEquals("no result list", error.getMessage());
    }
}
