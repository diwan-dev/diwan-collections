// --- about start ---
// desc: Tests the Partition holder and its Kotlin component functions.
// --- about end ---
package org.aristonis.diwan.collection.list;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import org.aristonis.diwan.collection.EnumerableList;
import org.junit.jupiter.api.Test;

class PartitionTest {

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    // passed() and failed()

    @Test
    void passedReturnsTheListGivenAsPassed() {
        EnumerableList<String> passed = strings("a");
        EnumerableList<String> failed = strings("b");
        Partition<String> partition = new Partition<>(passed, failed);

        assertSame(passed, partition.passed());
    }

    @Test
    void failedReturnsTheListGivenAsFailed() {
        EnumerableList<String> passed = strings("a");
        EnumerableList<String> failed = strings("b");
        Partition<String> partition = new Partition<>(passed, failed);

        assertSame(failed, partition.failed());
    }

    @Test
    void bothPartsMayBeEmpty() {
        Partition<String> partition = new Partition<>(strings(), strings());

        assertTrue(partition.passed().isEmpty());
        assertTrue(partition.failed().isEmpty());
    }

    // component1() and component2()

    @Test
    void component1ReturnsThePassedList() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertSame(partition.passed(), partition.component1());
    }

    @Test
    void component2ReturnsTheFailedList() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertSame(partition.failed(), partition.component2());
    }

    // class shape

    @Test
    void partitionIsAPublicFinalClass() {
        int modifiers = Partition.class.getModifiers();

        assertTrue(Modifier.isPublic(modifiers));
        assertTrue(Modifier.isFinal(modifiers));
    }

    @Test
    void partitionIsNotARecord() {
        assertFalse(Partition.class.isRecord());
    }

    @Test
    void publicAccessorsReturnEnumerableList() throws NoSuchMethodException {
        String[] names = {"passed", "failed", "component1", "component2"};

        for (String name : names) {
            assertEquals(
                    EnumerableList.class, Partition.class.getMethod(name).getReturnType(), name);
        }
    }

    // read-only parts

    @Test
    void passedRejectsAdd() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().add("x"));
    }

    @Test
    void passedRejectsAddAtIndex() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().add(0, "x"));
    }

    @Test
    void passedRejectsSet() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().set(0, "x"));
    }

    @Test
    void passedRejectsRemoveAtIndex() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().remove(0));
    }

    @Test
    void passedRejectsClear() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().clear());
    }

    @Test
    void passedRejectsSort() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.passed().sort(null));
    }

    @Test
    void failedRejectsAdd() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().add("x"));
    }

    @Test
    void failedRejectsAddAtIndex() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().add(0, "x"));
    }

    @Test
    void failedRejectsSet() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().set(0, "x"));
    }

    @Test
    void failedRejectsRemoveAtIndex() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().remove(0));
    }

    @Test
    void failedRejectsClear() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().clear());
    }

    @Test
    void failedRejectsSort() {
        Partition<String> partition = new Partition<>(strings("a"), strings("b"));

        assertThrows(UnsupportedOperationException.class, () -> partition.failed().sort(null));
    }
}
