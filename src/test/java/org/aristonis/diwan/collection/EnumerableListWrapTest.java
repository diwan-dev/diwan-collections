// --- about start ---
// desc: Tests EnumerableList.wrap, which holds one value as the single element of a read-only list.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.List;
import org.aristonis.diwan.collection.path.PathFixtures;
import org.junit.jupiter.api.Test;

class EnumerableListWrapTest {

    @Test
    void wrapOfStringReturnsOneElementList() {
        // Arrange
        String value = "a";

        // Act
        EnumerableList<String> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(Arrays.asList("a"), result);
    }

    @Test
    void wrapOfEmptyStringReturnsOneElementList() {
        // Arrange
        String value = "";

        // Act
        EnumerableList<String> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(Arrays.asList(""), result);
    }

    @Test
    void wrapOfFalseReturnsOneElementList() {
        // Arrange
        Boolean value = Boolean.FALSE;

        // Act
        EnumerableList<Boolean> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(Arrays.asList(Boolean.FALSE), result);
    }

    @Test
    void wrapOfZeroReturnsOneElementList() {
        // Arrange
        Integer value = 0;

        // Act
        EnumerableList<Integer> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(Arrays.asList(0), result);
    }

    @Test
    void wrapOfNullReturnsEmptyList() {
        // Arrange
        String value = null;

        // Act
        EnumerableList<String> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(Arrays.asList(), result);
    }

    @Test
    void wrapOfListReturnsListWithSizeOne() {
        // Arrange
        List<String> items = Arrays.asList("a", "b");

        // Act
        EnumerableList<List<String>> result = EnumerableList.wrap(items);

        // Assert
        assertEquals(1, result.size());
    }

    @Test
    void wrapOfListKeepsTheSameListAsElementZero() {
        // Arrange
        List<String> items = Arrays.asList("a", "b");

        // Act
        EnumerableList<List<String>> result = EnumerableList.wrap(items);

        // Assert
        assertSame(items, result.get(0));
    }

    @Test
    void wrapOfListHoldsItemsThatReadBackInOrder() {
        // Arrange
        List<String> items = Arrays.asList("a", "b");

        // Act
        EnumerableList<List<String>> result = EnumerableList.wrap(items);

        // Assert
        assertEquals(Arrays.asList("a", "b"), EnumerableList.of(result.get(0)));
    }

    @Test
    void wrapOfPlainObjectReturnsOneElementList() {
        // Arrange
        PathFixtures.Plain value = new PathFixtures.Plain("p");

        // Act
        EnumerableList<PathFixtures.Plain> result = EnumerableList.wrap(value);

        // Assert
        assertEquals(1, result.size());
    }

    @Test
    void wrapResultRejectsChanges() {
        // Arrange
        EnumerableList<String> result = EnumerableList.wrap("a");

        // Act and Assert
        PathFixtures.assertReadOnly(result);
    }

    @Test
    void wrapResultIsReturnedUnchangedByOf() {
        // Arrange
        EnumerableList<String> result = EnumerableList.wrap("a");

        // Act
        EnumerableList<String> copy = EnumerableList.of(result);

        // Assert
        assertSame(result, copy);
    }

    @Test
    void wrapOfListHasGenericTypeOfListOfList() {
        // Arrange
        List<String> items = Arrays.asList("a", "b");

        // Act
        EnumerableList<List<String>> result = EnumerableList.wrap(items);

        // Assert
        assertEquals(1, result.size());
    }

    @Test
    void wrapOfWrapHoldsInnerListAsOnlyElement() {
        // Arrange
        EnumerableList<String> inner = EnumerableList.wrap("a");

        // Act
        EnumerableList<EnumerableList<String>> outer = EnumerableList.wrap(inner);

        // Assert
        assertSame(inner, outer.get(0));
    }

    @Test
    void wrapOfWrapHasSizeOne() {
        // Arrange
        EnumerableList<String> inner = EnumerableList.wrap("a");

        // Act
        EnumerableList<EnumerableList<String>> outer = EnumerableList.wrap(inner);

        // Assert
        assertEquals(1, outer.size());
    }

    @Test
    void wrapOfEnumerableListHoldsItAsOneElement() {
        // Arrange
        EnumerableList<String> source = EnumerableList.of(Arrays.asList("a", "b"));

        // Act
        EnumerableList<EnumerableList<String>> result = EnumerableList.wrap(source);

        // Assert
        assertSame(source, result.get(0));
    }
}
