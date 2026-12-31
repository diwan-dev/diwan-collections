// --- about start ---
// desc: Tests which lists adopt returns unchanged, adopting twice and that of copies adopted.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.junit.jupiter.api.Test;

class EnumerableListAdoptOwnershipTest {

    private static final class Nested extends AbstractEnumerableList<Integer> {

        private final List<Integer> items;

        Nested(Integer... items) {
            this.items = new ArrayList<>(Arrays.asList(items));
        }

        @Override
        public Integer get(int index) {
            return items.get(index);
        }

        @Override
        public int size() {
            return items.size();
        }

        @Override
        protected EnumerableList<Integer> newList(List<Integer> elements) {
            throw new AssertionError("newList must not be called");
        }
    }

    @Test
    void adoptReturnsTheSameInstanceForALibraryCopyMadeByOf() {
        EnumerableList<Integer> copy = EnumerableList.of(Arrays.asList(1, 2, 3));

        assertSame(copy, EnumerableList.adopt(copy));
    }

    @Test
    void adoptReturnsTheSameInstanceForTheResultOfFilterOnAPlainList() {
        List<Integer> plain = new ArrayList<>(Arrays.asList(1, 2, 3, 4));
        EnumerableList<Integer> filtered = EnumerableList.adopt(plain).filter(value -> value > 1);

        assertSame(filtered, EnumerableList.adopt(filtered));
    }

    @Test
    void adoptReturnsTheSameInstanceForTheResultOfMake() {
        EnumerableList<Integer> made = EnumerableList.make(1, 2, 3);

        assertSame(made, EnumerableList.adopt(made));
    }

    @Test
    void adoptReturnsTheSameInstanceForTheResultOfTimes() {
        EnumerableList<Integer> made = EnumerableList.times(3, index -> index * 2);

        assertSame(made, EnumerableList.adopt(made));
    }

    @Test
    void adoptReturnsTheSameInstanceForTheResultOfRange() {
        EnumerableList<Integer> made = EnumerableList.range(1, 4);

        assertSame(made, EnumerableList.adopt(made));
    }

    @Test
    void adoptReturnsTheSameInstanceForTheResultOfEmpty() {
        EnumerableList<Integer> made = EnumerableList.empty();

        assertSame(made, EnumerableList.adopt(made));
    }

    @Test
    void adoptingAnAdoptedListReturnsTheAdoptedInstance() {
        List<Integer> backing = new ArrayList<>(Arrays.asList(1, 2));
        EnumerableList<Integer> adopted = EnumerableList.adopt(backing);

        assertSame(adopted, EnumerableList.adopt(adopted));
    }

    @Test
    void ofCopiesAnAdoptedListSoTheResultIsAnotherInstance() {
        List<Integer> backing = new ArrayList<>(Arrays.asList(1, 2));
        EnumerableList<Integer> adopted = EnumerableList.adopt(backing);

        EnumerableList<Integer> copy = EnumerableList.of(adopted);

        assertNotSame(adopted, copy);
        assertEquals(Arrays.asList(1, 2), copy);
    }

    @Test
    void ofResultOfAnAdoptedListIgnoresALaterChangeToTheBackingList() {
        List<Integer> backing = new ArrayList<>(Arrays.asList(1, 2));
        EnumerableList<Integer> adopted = EnumerableList.adopt(backing);
        EnumerableList<Integer> copy = EnumerableList.of(adopted);

        backing.add(3);

        assertEquals(2, copy.size());
        assertEquals(Arrays.asList(1, 2), copy);
    }

    @Test
    void ofReturnsTheSameInstanceForALibraryCopy() {
        EnumerableList<Integer> copy = EnumerableList.of(Arrays.asList(1, 2, 3));

        assertSame(copy, EnumerableList.of(copy));
    }

    @Test
    void ofResultOfAnArrayListIgnoresALaterChangeToThatList() {
        List<Integer> source = new ArrayList<>(Arrays.asList(1, 2));
        EnumerableList<Integer> copy = EnumerableList.of(source);

        source.add(3);

        assertEquals(Arrays.asList(1, 2), copy);
    }

    @Test
    void adoptOfASubclassOfTheBaseClassReadsTheSameElementsInAnotherClass() {
        Nested nested = new Nested(1, 2, 3);

        EnumerableList<Integer> result = EnumerableList.adopt(nested);

        assertEquals(Arrays.asList(1, 2, 3), result);
        assertFalse(result instanceof Nested);
    }

    @Test
    void filterOnTheAdoptResultOfASubclassNeverCallsTheSubclassNewList() {
        Nested nested = new Nested(1, 2, 3, 4);

        EnumerableList<Integer> filtered = EnumerableList.adopt(nested).filter(value -> value > 2);

        assertEquals(Arrays.asList(3, 4), filtered);
    }
}
