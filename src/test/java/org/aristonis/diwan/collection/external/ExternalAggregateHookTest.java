// --- about start ---
// desc: Tests the aggregate hooks from a subclass in another package.
// --- about end ---
package org.aristonis.diwan.collection.external;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.aristonis.diwan.collection.AbstractEnumerableList;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class ExternalAggregateHookTest {

    private static final class Tagged extends AbstractEnumerableList<String> {

        private final List<String> items;
        private int newListCalls;

        Tagged(List<String> items) {
            this.items = new ArrayList<>(items);
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            newListCalls++;
            return new Tagged(elements);
        }

        @Override
        protected Object sameness(Object element) {
            return ((String) element).toLowerCase(Locale.ROOT);
        }
    }

    private static final class NullTagged extends AbstractEnumerableList<String> {

        private final List<String> items;

        NullTagged(List<String> items) {
            this.items = new ArrayList<>(items);
        }

        @Override
        public String get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<String> newList(List<String> elements) {
            return null;
        }
    }

    private static Tagged tagged(String... values) {
        return new Tagged(Arrays.asList(values));
    }

    @Test
    void modeReturnsAnInstanceOfTheSubclass() {
        Tagged list = tagged("a", "b", "b");

        EnumerableList<String> result = list.mode();

        assertInstanceOf(Tagged.class, result);
    }

    @Test
    void modeGroupsElementsBySamenessOverrideAndReturnsFirstSeenRepresentative() {
        Tagged list = tagged("a", "A", "b", "a");

        EnumerableList<String> result = list.mode();

        assertEquals(Arrays.asList("a"), result);
        assertEquals(1, list.newListCalls);
    }

    @Test
    void modeOfEmptySubclassListReturnsEmptyInstanceAndCallsNewListOnce() {
        Tagged list = tagged();

        EnumerableList<String> result = list.mode();

        assertInstanceOf(Tagged.class, result);
        assertTrue(result.isEmpty());
        assertEquals(1, list.newListCalls);
    }

    @Test
    void modeWithFunctionReturnsAListThatIsNotTheSubclassAndSkipsNewList() {
        Tagged list = tagged("a", "A", "b");

        EnumerableList<String> result = list.mode(s -> s.toUpperCase(Locale.ROOT));

        assertFalse(result instanceof Tagged);
        assertEquals(0, list.newListCalls);
    }

    @Test
    void aggregatesOtherThanModeNeverCallNewList() {
        Tagged list = tagged("1", "2", "3");

        list.sum(Long::parseLong);
        list.sumDouble(Double::parseDouble);
        list.sumDecimal(s -> new BigDecimal(s), 2);
        list.avg(Double::parseDouble);
        list.median(Double::parseDouble);
        list.min(s -> s);
        list.max(s -> s);
        list.percentage(s -> s.equals("1"), 2);
        list.percentageDecimal(s -> s.equals("1"), 2);
        list.every(s -> !s.isEmpty());

        assertEquals(0, list.newListCalls);
    }

    @Test
    void modeFailsWithNullCallbackResultWhenNewListReturnsNull() {
        NullTagged list = new NullTagged(Arrays.asList("a", "b"));

        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                list::mode);

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "mode", "argument", "newList"), error.context());
        assertEquals("diwan.collections.NULL_CALLBACK_RESULT: mode newList returned null",
                error.getMessage());
    }
}
