// --- about start ---
// desc: Tests the default newList and sameness hooks and a subclass that does not override them.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.DiwanCollectionsErrorCode;
import org.aristonis.diwan.collection.DiwanCollectionsException;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

class AbstractEnumerableListHookDefaultsTest {

    private static final class ArrayBacked extends AbstractEnumerableList<String> {

        private final List<String> items;

        ArrayBacked(String... items) {
            this.items = new ArrayList<>(Arrays.asList(items));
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

    private static final class KeepingList extends AbstractEnumerableList<String> {

        private final List<String> items;
        private List<String> captured;

        KeepingList(String... items) {
            this.items = new ArrayList<>(Arrays.asList(items));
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
            captured = elements;
            return super.newList(elements);
        }
    }

    private static final class NullNewList extends AbstractEnumerableList<String> {

        private final List<String> items;

        NullNewList(String... items) {
            this.items = new ArrayList<>(Arrays.asList(items));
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

    private static final class HandWritten extends AbstractList<String>
            implements EnumerableList<String> {

        private final List<String> items;

        HandWritten(String... items) {
            this.items = new ArrayList<>(Arrays.asList(items));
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
        public boolean isEmpty() {
            return items.isEmpty();
        }
    }

    private static void assertPlain(List<String> expected, EnumerableList<String> actual) {
        assertNotNull(actual);
        assertEquals(expected, actual);
        assertFalse(actual instanceof ArrayBacked);
        assertFalse(actual instanceof HandWritten);
    }

    @Test
    void defaultNewListReturnsReadOnlyListEqualToTheElements() {
        ArrayBacked source = new ArrayBacked("a", "b");
        List<String> elements = new ArrayList<>(Arrays.asList("x", "y", "z"));

        EnumerableList<String> result = source.newList(elements);

        assertEquals(Arrays.asList("x", "y", "z"), result);
        assertThrows(UnsupportedOperationException.class, () -> result.add("w"));
    }

    @Test
    void defaultNewListKeepsNullElements() {
        ArrayBacked source = new ArrayBacked("a");
        List<String> elements = new ArrayList<>(Arrays.asList("x", null, "z"));

        EnumerableList<String> result = source.newList(elements);

        assertEquals(Arrays.asList("x", null, "z"), result);
        assertNull(result.get(1));
    }

    @Test
    void defaultNewListIsNotTheSourceList() {
        ArrayBacked source = new ArrayBacked("a", "b");

        EnumerableList<String> result = source.newList(new ArrayList<>(Arrays.asList("a", "b")));

        assertFalse(result == source);
    }

    @Test
    void defaultSamenessReturnsTheSameInstance() {
        ArrayBacked source = new ArrayBacked("a");
        Object element = new Object();

        Object key = source.sameness(element);

        assertSame(element, key);
    }

    @Test
    void defaultSamenessOfNullIsNull() {
        ArrayBacked source = new ArrayBacked("a");

        assertNull(source.sameness(null));
    }

    @Test
    void plainSubclassFilterGivesAPlainListWithTheSameElements() {
        ArrayBacked source = new ArrayBacked("a", "bb", "cc", "d");

        EnumerableList<String> result = source.filter(text -> text.length() == 2);

        assertPlain(Arrays.asList("bb", "cc"), result);
    }

    @Test
    void plainSubclassUniqueGivesAPlainListWithTheSameElements() {
        ArrayBacked source = new ArrayBacked("a", "b", "a", "c", "b");

        EnumerableList<String> result = source.unique();

        assertPlain(Arrays.asList("a", "b", "c"), result);
    }

    @Test
    void plainSubclassReverseGivesAPlainListWithTheSameElements() {
        ArrayBacked source = new ArrayBacked("a", "b", "c");

        EnumerableList<String> result = source.reverse();

        assertPlain(Arrays.asList("c", "b", "a"), result);
    }

    @Test
    void plainSubclassSortByGivesAPlainListWithTheSameElements() {
        ArrayBacked source = new ArrayBacked("ccc", "a", "bb");

        EnumerableList<String> result = source.sortedBy(String::length);

        assertPlain(Arrays.asList("a", "bb", "ccc"), result);
    }

    @Test
    void handWrittenFilterGivesAPlainList() {
        HandWritten source = new HandWritten("a", "bb", "cc");

        assertPlain(Arrays.asList("bb", "cc"), source.filter(text -> text.length() == 2));
    }

    @Test
    void handWrittenRejectGivesAPlainList() {
        HandWritten source = new HandWritten("a", "bb", "cc");

        assertPlain(Arrays.asList("a"), source.reject(text -> text.length() == 2));
    }

    @Test
    void handWrittenSortByGivesAPlainList() {
        HandWritten source = new HandWritten("ccc", "a", "bb");

        assertPlain(Arrays.asList("a", "bb", "ccc"), source.sortedBy(String::length));
    }

    @Test
    void handWrittenUniqueGivesAPlainListAndKeepsTheFirstOfEachEqualGroup() {
        HandWritten source = new HandWritten("b", "a", "b", "c", "a");

        assertPlain(Arrays.asList("b", "a", "c"), source.unique());
    }

    @Test
    void handWrittenDuplicatesGivesAPlainList() {
        HandWritten source = new HandWritten("a", "b", "a", "c", "b", "a");

        assertPlain(Arrays.asList("a", "b", "a"), source.duplicates());
    }

    @Test
    void handWrittenDiffGivesAPlainList() {
        HandWritten source = new HandWritten("a", "b", "c");

        assertPlain(Arrays.asList("a", "c"), source.diff(Arrays.asList("b")));
    }

    @Test
    void handWrittenIntersectionGivesAPlainList() {
        HandWritten source = new HandWritten("a", "b", "c");

        assertPlain(Arrays.asList("b"), source.intersection(Arrays.asList("b", "z")));
    }

    @Test
    void handWrittenConcatGivesAPlainList() {
        HandWritten source = new HandWritten("a", "b");

        assertPlain(Arrays.asList("a", "b", "c"), source.concat(Arrays.asList("c")));
    }

    @Test
    void handWrittenReverseGivesAPlainList() {
        HandWritten source = new HandWritten("a", "b", "c");

        assertPlain(Arrays.asList("c", "b", "a"), source.reverse());
    }

    @Test
    void handWrittenPartitionGivesTwoPlainLists() {
        HandWritten source = new HandWritten("a", "bb", "c", "dd");

        Partition<String> result = source.partition(text -> text.length() == 2);

        assertPlain(Arrays.asList("bb", "dd"), result.passed());
        assertPlain(Arrays.asList("a", "c"), result.failed());
    }

    @Test
    void hookMembersAreNotDeclaredOnTheListInterface() {
        for (Method method : EnumerableList.class.getDeclaredMethods()) {
            assertFalse(method.getName().equals("newList"), "interface declares newList");
            assertFalse(method.getName().equals("sameness"), "interface declares sameness");
        }
        assertTrue(EnumerableList.class.getDeclaredMethods().length > 0);
    }

    @Test
    void defaultNewListKeepsTheElementsOfAFilterInOrderAndIsNotTheReceiver() {
        KeepingList source = new KeepingList("a", "bb", "c", "dd");

        EnumerableList<String> result = source.filter(text -> text.length() == 2);

        assertEquals(Arrays.asList("bb", "dd"), result);
        assertNotSame(source, result);
    }

    @Test
    void defaultNewListPassesANullElementThrough() {
        KeepingList source = new KeepingList("a", null, "c");

        EnumerableList<String> result = source.filter(text -> true);

        assertEquals(Arrays.asList("a", null, "c"), result);
        assertNull(result.get(1));
    }

    @Test
    void defaultNewListKeepsItsArgumentSoLaterAdditionsShowInTheResult() {
        KeepingList source = new KeepingList("a", "b");
        EnumerableList<String> result = source.filter(text -> true);
        assertEquals(2, result.size());

        source.captured.add("c");

        assertEquals(3, result.size());
        assertEquals(Arrays.asList("a", "b", "c"), result);
    }

    @Test
    void defaultNewListGivesADifferentObjectOnEveryCall() {
        KeepingList source = new KeepingList("a", "b");

        EnumerableList<String> first = source.filter(text -> true);
        EnumerableList<String> second = source.filter(text -> true);

        assertNotSame(first, second);
    }

    @Test
    void filterRejectsANullNewListResultWithTheCallbackCode() {
        NullNewList source = new NullNewList("a", "b");

        DiwanCollectionsException error =
                assertThrows(DiwanCollectionsException.class, () -> source.filter(text -> true));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "filter", "argument", "newList"), error.context());
    }

    @Test
    void groupByGroupsAreLibraryListsWithTheElementsInOrder() {
        ArrayBacked source = new ArrayBacked("a", "bb", "cc", "d");

        EnumerableMap<Integer, EnumerableList<String>> groups = source.groupBy(String::length);

        assertPlain(Arrays.asList("a", "d"), groups.get(1));
        assertPlain(Arrays.asList("bb", "cc"), groups.get(2));
    }

    @Test
    void groupByKeepsNullElementsInTheirGroup() {
        ArrayBacked source = new ArrayBacked("a", null, "b");

        EnumerableMap<String, EnumerableList<String>> groups = source.groupBy(text -> "all");

        assertEquals(Arrays.asList("a", null, "b"), groups.get("all"));
    }

    @Test
    void groupByGroupIsNotTheReceiver() {
        ArrayBacked source = new ArrayBacked("a", "b");

        EnumerableMap<String, EnumerableList<String>> groups = source.groupBy(text -> "all");

        assertNotSame(source, groups.get("all"));
    }

    @Test
    void groupByRejectsANullNewListResultWithTheCallbackCode() {
        NullNewList source = new NullNewList("a", "b");

        DiwanCollectionsException error = assertThrows(
                DiwanCollectionsException.class, () -> source.groupBy(text -> text));

        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals(Map.of("member", "groupBy", "argument", "newList"), error.context());
    }
}
