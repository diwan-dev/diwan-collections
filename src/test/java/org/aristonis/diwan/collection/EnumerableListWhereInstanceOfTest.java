// --- about start ---
// desc: Tests that whereInstanceOf keeps the elements of a class as a plain typed list and the
//   elements of any of several classes as the receiver's own list type.
// outline: typed form, varargs form, overload pick, zero classes, null items, null arguments,
//   plain result
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.aristonis.diwan.collection.LazyFixtures.assertReadOnly;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.aristonis.diwan.collection.list.HookedListFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListWhereInstanceOfTest {

    private record Row(int id) {}

    private static EnumerableList<Object> mixed(Object... items) {
        return EnumerableList.of(asList(items));
    }

    private static <T> void assertSameItems(List<?> expected, List<T> actual) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertSame(expected.get(i), actual.get(i));
        }
    }

    @Test
    void theTypedFormKeepsTheInstancesOfTheClassWithoutACast() {
        String a = new String("a");
        String b = new String("b");
        Row row = new Row(1);
        EnumerableList<Object> source = mixed(1, a, 2L, null, 3.5, b, row);

        EnumerableList<String> strings = source.whereInstanceOf(String.class);
        EnumerableList<Integer> integers = source.whereInstanceOf(Integer.class);

        assertSameItems(asList(a, b), strings);
        assertEquals(asList(1), integers);
        assertReadOnly(strings);
        assertSameItems(asList(row), source.whereInstanceOf(Row.class));
    }

    @Test
    void subtypesAndInterfacesMatch() {
        String text = new String("t");
        StringBuilder builder = new StringBuilder("b");
        EnumerableList<Object> source = mixed(1, 2L, 3.5, text, builder, null);

        EnumerableList<Number> numbers = source.whereInstanceOf(Number.class);
        EnumerableList<CharSequence> sequences = source.whereInstanceOf(CharSequence.class);
        EnumerableList<Object> everything = source.whereInstanceOf(Object.class);

        assertEquals(asList(1, 2L, 3.5), numbers);
        assertSameItems(asList(text, builder), sequences);
        assertEquals(asList(1, 2L, 3.5, text, builder), everything);
        assertReadOnly(numbers);
        assertReadOnly(sequences);
        assertReadOnly(everything);
    }

    @Test
    void aClassNothingMatchesAndAnEmptyListGiveAnEmptyResult() {
        assertTrue(mixed(1, "a").whereInstanceOf(Row.class).isEmpty());
        assertTrue(mixed().whereInstanceOf(String.class).isEmpty());
        assertTrue(mixed().whereInstanceOf(String.class, Integer.class).isEmpty());
    }

    @Test
    void aPrimitiveClassMatchesNothing() {
        EnumerableList<Object> source = mixed(1, 2);

        assertTrue(source.whereInstanceOf(int.class).isEmpty());
        assertTrue(source.whereInstanceOf(int.class, long.class).isEmpty());
        assertEquals(asList(1, 2), source.whereInstanceOf(Integer.class));
    }

    @Test
    void aListOfOnlyNullsGivesAnEmptyResultOnEveryForm() {
        EnumerableList<Object> source = mixed(null, null);

        assertTrue(source.whereInstanceOf(Object.class).isEmpty());
        assertTrue(source.whereInstanceOf(Object.class, String.class).isEmpty());
        assertTrue(source.whereInstanceOf().isEmpty());
    }

    @Test
    void theVarargsFormKeepsTheReceiverTypeInSourceOrder() {
        EnumerableList<Object> source = mixed("a", 1, 2L, "b", 3.5, 3);

        EnumerableList<Object> result = source.whereInstanceOf(Integer.class, Long.class);

        assertEquals(asList(1, 2L, 3), result);
        assertReadOnly(result);
    }

    @Test
    void overlappingAndRepeatedClassesGiveNoDuplicates() {
        EnumerableList<Object> source = mixed(1, "a", 2L);

        assertEquals(asList(1, 2L), source.whereInstanceOf(Number.class, Integer.class));
        assertEquals(asList("a"), source.whereInstanceOf(String.class, String.class));
    }

    @Test
    void theVarargsFormDropsNullItems() {
        EnumerableList<Object> source = mixed(null, "a", null);

        assertEquals(asList("a"), source.whereInstanceOf(String.class, Integer.class));
        assertEquals(asList("a"), source.whereInstanceOf(Object.class, String.class));
    }

    @Test
    void noClassesGiveAnEmptyResultNeverEverything() {
        EnumerableList<Object> source = mixed(1, "a");
        Class<?>[] none = new Class<?>[0];

        assertTrue(source.whereInstanceOf().isEmpty());
        assertTrue(source.whereInstanceOf(none).isEmpty());
    }

    @Test
    void aSingleClassBindsToTheTypedFormAndSeveralBindToTheVarargsForm() {
        EnumerableList<Object> source = mixed("a", 1);
        Class<?> variable = String.class;
        Class<?>[] array = new Class<?>[] {String.class};

        EnumerableList<String> typed = source.whereInstanceOf(String.class);
        EnumerableList<?> viaVariable = source.whereInstanceOf(variable);
        EnumerableList<Object> viaTwo = source.whereInstanceOf(String.class, Integer.class);
        EnumerableList<Object> viaArray = source.whereInstanceOf(array);

        assertEquals(asList("a"), typed);
        assertEquals(asList("a"), viaVariable);
        assertEquals(asList("a", 1), viaTwo);
        assertEquals(asList("a"), viaArray);
    }

    @Test
    void theTypedFormOnAHookedListIsPlainAndNeverCallsNewList() {
        String a = new String("a");
        HookedListFixtures.Counting<Object> hooked =
                new HookedListFixtures.Counting<>(asList(a, 1, null));

        EnumerableList<String> result = hooked.whereInstanceOf(String.class);

        assertSameItems(asList(a), result);
        assertEquals(0, hooked.newListCalls());
        assertFalse(result instanceof HookedListFixtures.Counting);
        assertReadOnly(hooked.whereInstanceOf(Object.class));
    }

    @Test
    void theVarargsFormOnAHookedListKeepsItsTypeAndCallsNewListOnce() {
        HookedListFixtures.Counting<Object> hooked =
                new HookedListFixtures.Counting<>(asList("a", 1, 2L));

        EnumerableList<Object> result = hooked.whereInstanceOf(Integer.class, Long.class);

        assertTrue(result instanceof HookedListFixtures.Counting);
        assertEquals(asList(1, 2L), result);
        assertEquals(1, hooked.newListCalls());
        assertEquals(asList(asList(1, 2L)), hooked.received());
    }

    @Test
    void aTypesArrayChangedAfterTheCallDoesNotChangeTheResult() {
        EnumerableList<Object> source = mixed("a", 1, 2L);
        Class<?>[] types = {String.class};

        EnumerableList<Object> result = source.whereInstanceOf(types);
        types[0] = Integer.class;

        assertEquals(asList("a"), result);
    }

    @Test
    void aNullTypeTypesArrayOrTypesElementThrowsNamedNullPointerException() {
        EnumerableList<Object> source = EnumerableList.of(asList("a", 1));
        Class<String> nullType = null;
        Class<?>[] nullTypes = null;

        assertEquals("type", assertThrows(NullPointerException.class,
                () -> source.whereInstanceOf(nullType)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> source.whereInstanceOf(nullTypes)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> source.whereInstanceOf(String.class, null)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> source.whereInstanceOf(null, String.class)).getMessage());
        assertEquals(asList("a", 1), source);
    }
}
