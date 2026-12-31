// --- about start ---
// desc: Tests the hooks from a subclass in another package.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.aristonis.diwan.collection.list.Partition;
import org.junit.jupiter.api.Test;

class ExternalSubclassHookTest {

    private static final class Tagged extends AbstractEnumerableList<String> {

        private final List<String> items;

        Tagged(List<String> items) {
            this.items = List.copyOf(items);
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
            EnumerableList<String> byDefault = super.newList(elements);
            assertEquals(elements, byDefault);
            return new Tagged(elements);
        }

        @Override
        protected Object sameness(Object element) {
            if (element instanceof String text) {
                return text.toLowerCase();
            }
            return super.sameness(element);
        }
    }

    @Test
    void uniqueReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "A", "b"));

        EnumerableList<String> result = source.unique();

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "b"), result);
    }

    @Test
    void filterReturnsTagged() {
        Tagged source = new Tagged(List.of("a", "bb", "c"));

        EnumerableList<String> result = source.filter(text -> text.length() == 1);

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "c"), result);
    }

    @Test
    void whereReturnsTagged() {
        Tagged source = new Tagged(Arrays.asList("a", "bb", "c"));

        EnumerableList<String> result = source.where(String::length, 1);

        assertInstanceOf(Tagged.class, result);
        assertEquals(Arrays.asList("a", "c"), result);
    }

    @Test
    void whereCallsNewListOnceAndRejectsANullResultNamingFilter() {
        HookedListFixtures.Counting<String> counting =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "bb"));
        HookedListFixtures.NullNewList<String> broken =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "bb"));

        counting.where(String::length, 1);
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> broken.where(String::length, 1));

        assertEquals(1, counting.newListCalls());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals("filter", error.context().get("member"));
    }

    @Test
    void whereNullFormsReturnTagged() {
        Tagged source = new Tagged(Arrays.asList("a", "", "b"));

        assertInstanceOf(Tagged.class, source.whereNull(text -> text.isEmpty() ? null : text));
        assertInstanceOf(Tagged.class, source.whereNotNull(text -> text.isEmpty() ? null : text));
        assertInstanceOf(Tagged.class, source.whereNotNull());
        assertEquals(Arrays.asList("a", "", "b"), source.whereNotNull());
        assertEquals(Arrays.asList(""), source.whereNull(text -> text.isEmpty() ? null : text));
    }

    @Test
    void whereNullFormsCallNewListOnceAndRejectANullResultNamingTheirMember() {
        HookedListFixtures.Counting<String> nulls =
                new HookedListFixtures.Counting<>(Arrays.asList("a", null));
        HookedListFixtures.Counting<String> others =
                new HookedListFixtures.Counting<>(Arrays.asList("a", null));
        HookedListFixtures.Counting<String> items =
                new HookedListFixtures.Counting<>(Arrays.asList("a", null));
        HookedListFixtures.NullNewList<String> brokenNull =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", null));
        HookedListFixtures.NullNewList<String> brokenNotNullKey =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", null));
        HookedListFixtures.NullNewList<String> brokenNotNull =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", null));

        nulls.whereNull(text -> text);
        others.whereNotNull(text -> text);
        items.whereNotNull();
        DiwanCollectionsException whereNull = assertThrows(DiwanCollectionsException.class,
                () -> brokenNull.whereNull(text -> text));
        DiwanCollectionsException whereNotNullKey = assertThrows(DiwanCollectionsException.class,
                () -> brokenNotNullKey.whereNotNull(text -> text));
        DiwanCollectionsException whereNotNull = assertThrows(DiwanCollectionsException.class,
                brokenNotNull::whereNotNull);

        assertEquals(1, nulls.newListCalls());
        assertEquals(1, others.newListCalls());
        assertEquals(1, items.newListCalls());
        assertEquals("filter", whereNull.context().get("member"));
        assertEquals("reject", whereNotNullKey.context().get("member"));
        assertEquals("filter", whereNotNull.context().get("member"));
    }

    @Test
    void whereInFormsReturnTagged() {
        Tagged source = new Tagged(Arrays.asList("a", "bb", "c"));

        assertInstanceOf(Tagged.class, source.whereIn(String::length, Arrays.asList(1)));
        assertInstanceOf(Tagged.class, source.whereNotIn(String::length, Arrays.asList(1)));
        assertEquals(Arrays.asList("a", "c"), source.whereIn(String::length, Arrays.asList(1)));
        assertEquals(Arrays.asList("bb"), source.whereNotIn(String::length, Arrays.asList(1)));
    }

    @Test
    void whereInFormsCallNewListOnceAndRejectANullResultNamingTheirMember() {
        HookedListFixtures.Counting<String> within =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "bb"));
        HookedListFixtures.Counting<String> without =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "bb"));
        HookedListFixtures.NullNewList<String> brokenIn =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "bb"));
        HookedListFixtures.NullNewList<String> brokenNotIn =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "bb"));

        within.whereIn(String::length, Arrays.asList(1));
        without.whereNotIn(String::length, Arrays.asList(1));
        DiwanCollectionsException whereIn = assertThrows(DiwanCollectionsException.class,
                () -> brokenIn.whereIn(String::length, Arrays.asList(1)));
        DiwanCollectionsException whereNotIn = assertThrows(DiwanCollectionsException.class,
                () -> brokenNotIn.whereNotIn(String::length, Arrays.asList(1)));

        assertEquals(1, within.newListCalls());
        assertEquals(1, without.newListCalls());
        assertEquals("filter", whereIn.context().get("member"));
        assertEquals("reject", whereNotIn.context().get("member"));
    }

    @Test
    void whereBetweenFormsReturnTagged() {
        Tagged source = new Tagged(Arrays.asList("a", "bb", "c"));

        assertInstanceOf(Tagged.class, source.whereBetween(String::length, 1, 1));
        assertInstanceOf(Tagged.class, source.whereNotBetween(String::length, 1, 1));
        assertEquals(Arrays.asList("a", "c"), source.whereBetween(String::length, 1, 1));
        assertEquals(Arrays.asList("bb"), source.whereNotBetween(String::length, 1, 1));
    }

    @Test
    void whereBetweenFormsCallNewListOnceAndRejectANullResultNamingTheirMember() {
        HookedListFixtures.Counting<String> within =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "bb"));
        HookedListFixtures.Counting<String> without =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "bb"));
        HookedListFixtures.NullNewList<String> brokenBetween =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "bb"));
        HookedListFixtures.NullNewList<String> brokenNotBetween =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "bb"));

        within.whereBetween(String::length, 1, 1);
        without.whereNotBetween(String::length, 1, 1);
        DiwanCollectionsException whereBetween = assertThrows(DiwanCollectionsException.class,
                () -> brokenBetween.whereBetween(String::length, 1, 1));
        DiwanCollectionsException whereNotBetween = assertThrows(DiwanCollectionsException.class,
                () -> brokenNotBetween.whereNotBetween(String::length, 1, 1));

        assertEquals(1, within.newListCalls());
        assertEquals(1, without.newListCalls());
        assertEquals("filter", whereBetween.context().get("member"));
        assertEquals("reject", whereNotBetween.context().get("member"));
    }

    @Test
    void whereInstanceOfTypedFormReturnsAPlainListAndNeverCallsNewList() {
        HookedListFixtures.Counting<Object> counting =
                new HookedListFixtures.Counting<>(Arrays.asList("a", 1, "b"));

        EnumerableList<String> result = counting.whereInstanceOf(String.class);

        assertEquals(Arrays.asList("a", "b"), result);
        assertEquals(0, counting.newListCalls());
        assertFalse(result instanceof HookedListFixtures.Counting);
    }

    @Test
    void whereInstanceOfVarargsFormReturnsTaggedAndCallsNewListOnce() {
        Tagged source = new Tagged(Arrays.asList("a", "bb", "c"));
        HookedListFixtures.Counting<Object> counting =
                new HookedListFixtures.Counting<>(Arrays.asList("a", 1, "b"));

        EnumerableList<Object> result = counting.whereInstanceOf(String.class, Long.class);

        assertInstanceOf(Tagged.class, source.whereInstanceOf(String.class, Long.class));
        assertEquals(Arrays.asList("a", "bb", "c"),
                source.whereInstanceOf(String.class, Long.class));
        assertEquals(Arrays.asList("a", "b"), result);
        assertEquals(1, counting.newListCalls());
    }

    @Test
    void whereInstanceOfVarargsFormRejectsANullNewListResultNamingFilter() {
        HookedListFixtures.NullNewList<Object> broken =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", 1));

        DiwanCollectionsException thrown = assertThrows(DiwanCollectionsException.class,
                () -> broken.whereInstanceOf(String.class, Long.class));

        assertEquals("filter", thrown.context().get("member"));
    }

    @Test
    void partitionReturnsTaggedForBothHalves() {
        Tagged source = new Tagged(List.of("a", "bb", "c"));

        Partition<String> result = source.partition(text -> text.length() == 1);

        assertInstanceOf(Tagged.class, result.passed());
        assertInstanceOf(Tagged.class, result.failed());
        assertEquals(List.of("a", "c"), result.passed());
        assertEquals(List.of("bb"), result.failed());
    }

    @Test
    void diffReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "B", "c"));

        EnumerableList<String> result = source.diff(List.of("A", "b"));

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("c"), result);
    }

    @Test
    void intersectionReturnsTaggedAndComparesBySameness() {
        Tagged source = new Tagged(List.of("a", "B", "c"));

        EnumerableList<String> result = source.intersection(List.of("A", "b"));

        assertInstanceOf(Tagged.class, result);
        assertEquals(List.of("a", "B"), result);
    }

    @Test
    void shuffledReturnsTaggedCallsNewListOnceAndRejectsANullResultNamingShuffled() {
        Tagged source = new Tagged(List.of("a", "b", "c"));
        HookedListFixtures.Counting<String> counting =
                new HookedListFixtures.Counting<>(Arrays.asList("a", "b", "c"));
        HookedListFixtures.NullNewList<String> broken =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "b", "c"));

        EnumerableList<String> result = source.shuffled(new Random(42));
        counting.shuffled(new Random(42));
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> broken.shuffled(new Random(42)));

        assertInstanceOf(Tagged.class, result);
        assertEquals(1, counting.newListCalls());
        assertEquals(DiwanCollectionsErrorCode.NULL_CALLBACK_RESULT, error.errorCode());
        assertEquals("shuffled", error.context().get("member"));
    }

    @Test
    void chunkByGivesTaggedInnerListsAndAPlainOuterListAndNamesChunkByOnANullResult() {
        Tagged source = new Tagged(List.of("a", "a", "b"));
        HookedListFixtures.NullNewList<String> broken =
                new HookedListFixtures.NullNewList<>(Arrays.asList("a", "a", "b"));

        EnumerableList<EnumerableList<String>> result = source.chunkBy(text -> text);
        DiwanCollectionsException error = assertThrows(DiwanCollectionsException.class,
                () -> broken.chunkBy(text -> text));

        assertFalse(Tagged.class.isInstance(result));
        assertEquals(2, result.size());
        assertInstanceOf(Tagged.class, result.get(0));
        assertInstanceOf(Tagged.class, result.get(1));
        assertEquals(List.of("a", "a"), result.get(0));
        assertEquals(List.of("b"), result.get(1));
        assertEquals("chunkBy", error.context().get("member"));
    }

    @Test
    void applyWhenEmptyNeverCallsNewListAndReturnsTheCallbackResultAsReturned() {
        HookedListFixtures.Counting<String> empty =
                new HookedListFixtures.Counting<>(Arrays.<String>asList());
        EnumerableList<String> sentinel = EnumerableList.of(Arrays.asList("x"));

        EnumerableList<String> result = empty.applyWhenEmpty(list -> sentinel);

        assertSame(sentinel, result);
        assertEquals(0, empty.newListCalls());
    }
}
