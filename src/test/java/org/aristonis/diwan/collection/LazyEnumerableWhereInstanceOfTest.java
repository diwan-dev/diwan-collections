// --- about start ---
// desc: Tests that whereInstanceOf on a lazy view matches the list results, checks its
//   arguments at the call and reads and closes the source like filter.
// outline: list parity, typed form, varargs form, zero classes, null items, null arguments,
//   take, laziness, closing
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Iterator;
import java.util.List;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.PullCountingIterable;
import org.junit.jupiter.api.Test;

class LazyEnumerableWhereInstanceOfTest {

    private record Row(int id) {}

    private static List<Object> mixedItems() {
        return asList(1, "a", 2L, null, "b", 3.5, "c", 3);
    }

    @Test
    void theTypedFormGivesTheListResultOnEveryRow() {
        List<Class<?>> classes = asList(String.class, Integer.class, Number.class,
                CharSequence.class, Object.class, Row.class);

        for (Class<?> type : classes) {
            assertEquals(EnumerableList.of(mixedItems()).whereInstanceOf(type),
                    LazyEnumerable.from(mixedItems()).whereInstanceOf(type).toList(),
                    type.getName());
        }
    }

    @Test
    void theVarargsFormGivesTheListResultOnEveryRow() {
        List<Class<?>[]> calls = asList(new Class<?>[] {String.class, Integer.class},
                new Class<?>[] {Number.class, Integer.class}, new Class<?>[] {Row.class},
                new Class<?>[] {Object.class, String.class}, new Class<?>[0]);

        for (Class<?>[] types : calls) {
            assertEquals(EnumerableList.of(mixedItems()).whereInstanceOf(types),
                    LazyEnumerable.from(mixedItems()).whereInstanceOf(types).toList());
        }
    }

    @Test
    void theTypedFormKeepsTheSameInstancesWithoutACast() {
        String a = new String("a");
        String b = new String("b");
        List<Object> source = asList(1, a, null, b);

        List<String> result = LazyEnumerable.from(source).whereInstanceOf(String.class)
                .toList();

        assertEquals(2, result.size());
        assertSame(a, result.get(0));
        assertSame(b, result.get(1));
    }

    @Test
    void subtypesAndInterfacesMatch() {
        StringBuilder builder = new StringBuilder("b");
        List<Object> source = asList(1, 2L, "t", builder, null);

        assertEquals(asList(1, 2L), LazyEnumerable.from(source).whereInstanceOf(Number.class)
                .toList());
        assertEquals(asList("t", builder), LazyEnumerable.from(source)
                .whereInstanceOf(CharSequence.class).toList());
    }

    @Test
    void theVarargsFormKeepsSourceOrderWithoutDuplicates() {
        List<Object> source = asList("a", 1, 2L, "b", 3.5);

        assertEquals(asList(1, 2L), LazyEnumerable.from(source)
                .whereInstanceOf(Integer.class, Long.class).toList());
        assertEquals(asList("a", 1, 2L, "b", 3.5), LazyEnumerable.from(source)
                .whereInstanceOf(Object.class, Number.class, String.class).toList());
    }

    @Test
    void noClassesAMissAPrimitiveClassAndOnlyNullsGiveAnEmptyResult() {
        List<Object> source = asList(1, "a");
        Class<?>[] none = new Class<?>[0];

        assertTrue(LazyEnumerable.from(source).whereInstanceOf().toList().isEmpty());
        assertTrue(LazyEnumerable.from(source).whereInstanceOf(none).toList().isEmpty());
        assertTrue(LazyEnumerable.from(source).whereInstanceOf(Row.class).toList().isEmpty());
        assertTrue(LazyEnumerable.from(source).whereInstanceOf(int.class).toList().isEmpty());
        assertTrue(LazyEnumerable.from(source).whereInstanceOf(int.class, Row.class).toList()
                .isEmpty());
        assertTrue(LazyEnumerable.from(asList(null, null)).whereInstanceOf(Object.class)
                .toList().isEmpty());
        assertTrue(LazyEnumerable.from(asList(null, null))
                .whereInstanceOf(Object.class, String.class).toList().isEmpty());
        assertTrue(LazyEnumerable.from(asList()).whereInstanceOf(String.class).toList()
                .isEmpty());
    }

    @Test
    void aSingleClassBindsToTheTypedFormAndSeveralBindToTheVarargsForm() {
        Class<?> variable = String.class;
        LazyEnumerable<Object> source = LazyEnumerable.from(asList("a", 1));

        LazyEnumerable<String> typed = source.whereInstanceOf(String.class);
        LazyEnumerable<?> viaVariable = source.whereInstanceOf(variable);
        LazyEnumerable<Object> viaTwo = source.whereInstanceOf(String.class, Integer.class);

        assertEquals(asList("a"), typed.toList());
        assertEquals(asList("a"), viaVariable.toList());
        assertEquals(asList("a", 1), viaTwo.toList());
    }

    @Test
    void aTypesArrayChangedAfterTheCallDoesNotChangeTheResult() {
        Class<?>[] types = {String.class};
        LazyEnumerable<Object> source = LazyEnumerable.from(asList("a", 1));
        LazyEnumerable<Object> view = source.whereInstanceOf(types);

        types[0] = Integer.class;

        assertEquals(asList("a"), view.toList());
    }

    @Test
    void aNullTypeTypesArrayOrTypesElementThrowsBeforeTheSourceIsOpened() {
        PullCountingIterable<Object> pulls = new PullCountingIterable<>(mixedItems());
        CloseCountingSource<Object> closing = new CloseCountingSource<>(mixedItems());
        LazyEnumerable<Object> viaPulls = LazyEnumerable.from(pulls);
        LazyEnumerable<Object> viaClosing = LazyEnumerable.from(closing);
        Class<String> nullType = null;
        Class<?>[] nullTypes = null;

        assertEquals("type", assertThrows(NullPointerException.class,
                () -> viaPulls.whereInstanceOf(nullType)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> viaClosing.whereInstanceOf(nullTypes)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> viaPulls.whereInstanceOf(String.class, null)).getMessage());
        assertEquals("types", assertThrows(NullPointerException.class,
                () -> viaClosing.whereInstanceOf(null, String.class)).getMessage());
        assertEquals(0, pulls.iteratorCalls());
        assertEquals(0, pulls.nextCalls());
        assertEquals(0, closing.iteratorCalls());
        assertEquals(0, closing.closeCount());
    }

    @Test
    void bothFormsReadNothingUntilTheFirstElementIsAskedFor() {
        PullCountingIterable<Object> source = new PullCountingIterable<>(mixedItems());

        LazyEnumerable.from(source).whereInstanceOf(String.class);
        LazyEnumerable.from(source).whereInstanceOf(String.class, Integer.class);

        assertEquals(0, source.iteratorCalls());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void takeTwoPullsExactlyTheElementsNeededForTwoMatches() {
        PullCountingIterable<Object> typed = new PullCountingIterable<>(mixedItems());
        PullCountingIterable<Object> varargs = new PullCountingIterable<>(mixedItems());

        List<String> strings = LazyEnumerable.from(typed).whereInstanceOf(String.class).take(2)
                .toList();
        List<Object> numbers = LazyEnumerable.from(varargs)
                .whereInstanceOf(Long.class, Double.class).take(2).toList();

        assertEquals(asList("a", "b"), strings);
        assertEquals(5, typed.nextCalls());
        assertEquals(asList(2L, 3.5), numbers);
        assertEquals(6, varargs.nextCalls());
    }

    @Test
    void hasNextTwiceBeforeNextPullsOnce() {
        PullCountingIterable<Object> source = new PullCountingIterable<>(mixedItems());
        Iterator<String> iterator = LazyEnumerable.from(source).whereInstanceOf(String.class)
                .iterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertEquals(2, source.nextCalls());
        assertEquals("a", iterator.next());
        assertEquals("b", iterator.next());
        assertEquals(5, source.nextCalls());
    }

    @Test
    void anEmptySourcePullsNothingBeyondTheFirstCheck() {
        PullCountingIterable<Object> source = new PullCountingIterable<>(asList());

        assertFalse(LazyEnumerable.from(source).whereInstanceOf(String.class).iterator()
                .hasNext());
        assertFalse(LazyEnumerable.from(source).whereInstanceOf(String.class, Integer.class)
                .iterator().hasNext());
        assertEquals(0, source.nextCalls());
    }

    @Test
    void twoPassesReadTheSourceTwiceAndCloseItOnceEach() {
        CloseCountingSource<Object> source = new CloseCountingSource<>(mixedItems());
        LazyEnumerable<String> view = LazyEnumerable.from(source).whereInstanceOf(String.class);

        assertEquals(asList("a", "b", "c"), view.toList());
        assertEquals(1, source.closeCount());
        assertEquals(asList("a", "b", "c"), view.toList());
        assertEquals(2, source.iteratorCalls());
        assertEquals(2, source.closeCount());
    }

    @Test
    void bothFormsCloseTheSourceOnceOnEarlyStop() {
        CloseCountingSource<Object> taken = new CloseCountingSource<>(mixedItems());
        CloseCountingSource<Object> found = new CloseCountingSource<>(mixedItems());

        assertEquals(asList("a", "b"), LazyEnumerable.from(taken).whereInstanceOf(String.class)
                .take(2).toList());
        assertEquals("a", LazyEnumerable.from(found)
                .whereInstanceOf(String.class, Long.class).findFirst().orElseThrow());

        assertEquals(1, taken.closeCount());
        assertEquals(1, found.closeCount());
    }

    @Test
    void aDownstreamFailureIsRethrownAsTheSameInstanceAndTheSourceClosesOnce() {
        IllegalStateException failure = new IllegalStateException("boom");
        CloseCountingSource<Object> typed = new CloseCountingSource<>(mixedItems());
        CloseCountingSource<Object> varargs = new CloseCountingSource<>(mixedItems());

        IllegalStateException thrownTyped = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(typed).whereInstanceOf(String.class).map(text -> {
                    throw failure;
                }).toList());
        IllegalStateException thrownVarargs = assertThrows(IllegalStateException.class,
                () -> LazyEnumerable.from(varargs).whereInstanceOf(String.class, Long.class)
                        .map(item -> {
                            throw failure;
                        }).toList());

        assertSame(failure, thrownTyped);
        assertSame(failure, thrownVarargs);
        assertEquals(1, typed.closeCount());
        assertEquals(1, varargs.closeCount());
    }
}
