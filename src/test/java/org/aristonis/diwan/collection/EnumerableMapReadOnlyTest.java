// --- about start ---
// desc: Tests that every change method and every view of a read-only EnumerableMap throws,
//       on maps from of and adopt and on the results of sortKeys(Comparator), mergeWith, union
//       and combine.
// outline: Subject; subjectsOf; resultSubjectsOf; assertResultContent; one test per change
//   method and view
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

class EnumerableMapReadOnlyTest {

    private static final String READ_ONLY_MESSAGE = "read-only";

    /** One read-only map of each kind, with the backing map it was built from. */
    private record Subject(String kind, Map<String, Integer> backing,
            EnumerableMap<String, Integer> map) {
    }

    private static Map<String, Integer> seed() {
        return MapFixtures.<String, Integer>mapOf("a", 1, "b", 2, "c", 3);
    }

    private static List<Subject> subjectsOf(Map<String, Integer> data) {
        Map<String, Integer> ofSource = new LinkedHashMap<>(data);
        Map<String, Integer> adoptSource = new LinkedHashMap<>(data);
        List<Subject> subjects = new ArrayList<>(Arrays.asList(
                new Subject("of", ofSource, EnumerableMap.of(ofSource)),
                new Subject("adopt", adoptSource, EnumerableMap.adopt(adoptSource))));
        subjects.addAll(resultSubjectsOf(data));
        return subjects;
    }

    /**
     * The results of sortKeys(Comparator), mergeWith, union and combine, each built so that it
     * holds exactly {@code data}, in the order of {@code data}.
     */
    private static List<Subject> resultSubjectsOf(Map<String, Integer> data) {
        LinkedHashMap<String, Integer> reversed = new LinkedHashMap<>();
        LinkedHashMap<String, Integer> shifted = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>(data.keySet());
        Collections.reverse(keys);
        for (String key : keys) {
            reversed.put(key, data.get(key));
        }
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            shifted.put(entry.getKey(), entry.getValue() + 100);
        }
        EnumerableMap<String, Integer> sorted =
                EnumerableMap.of(reversed).sortKeys(Comparator.<String>naturalOrder());
        EnumerableMap<String, Integer> merged =
                EnumerableMap.of(shifted).mergeWith(new LinkedHashMap<>(data));
        EnumerableMap<String, Integer> united =
                EnumerableMap.of(new LinkedHashMap<>(data)).union(new LinkedHashMap<>(shifted));
        List<String> keyList = new ArrayList<>(data.keySet());
        List<Integer> valueList = new ArrayList<>(data.values());
        EnumerableMap<String, Integer> combined =
                EnumerableList.of(keyList).combine(valueList);
        List<Subject> subjects = Arrays.asList(
                new Subject("sortKeys(Comparator)", new LinkedHashMap<>(data), sorted),
                new Subject("mergeWith", new LinkedHashMap<>(data), merged),
                new Subject("union", new LinkedHashMap<>(data), united),
                new Subject("combine", new LinkedHashMap<>(data), combined));
        for (Subject subject : subjects) {
            assertResultContent(subject, data);
        }
        return subjects;
    }

    private static void assertResultContent(Subject subject, Map<String, Integer> data) {
        assertEquals(data, subject.map(), subject.kind() + " content");
        assertEquals(new ArrayList<>(data.keySet()), new ArrayList<>(subject.map().keySet()),
                subject.kind() + " key order");
        assertTrue(data.isEmpty() || data.size() >= 2, subject.kind() + " known entries");
    }

    private static void assertRejected(Subject subject, Executable change) {
        UnsupportedOperationException error =
                assertThrows(UnsupportedOperationException.class, change, subject.kind());
        assertEquals(READ_ONLY_MESSAGE, error.getMessage(), subject.kind());
    }

    private static void assertUnsupported(Subject subject, Executable change) {
        assertThrows(UnsupportedOperationException.class, change, subject.kind());
    }

    private static void assertUnchanged(Subject subject, Map<String, Integer> expected) {
        assertEquals(expected, subject.backing(), subject.kind() + " backing map");
        assertEquals(expected, subject.map(), subject.kind() + " result");
    }

    @Test
    void putOfNewKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().put("d", 4));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void putOfExistingKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().put("a", 1));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void removeOfPresentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().remove("a"));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void removeOfMissingKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().remove("z"));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void putAllOfNonEmptyMapThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject,
                    () -> subject.map().putAll(MapFixtures.<String, Integer>mapOf("d", 4)));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void putAllOfEmptyMapThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject,
                    () -> subject.map().putAll(new LinkedHashMap<String, Integer>()));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void clearOfNonEmptyMapThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().clear());
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void clearOfEmptyMapThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(new LinkedHashMap<String, Integer>())) {
            Map<String, Integer> expected = new LinkedHashMap<>();
            assertRejected(subject, () -> subject.map().clear());
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void putIfAbsentOfPresentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().putIfAbsent("a", 9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void putIfAbsentOfAbsentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().putIfAbsent("d", 4));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void removeKeyAndValueWhenMatchingThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().remove("a", 1));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void removeKeyAndValueWhenNotMatchingThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().remove("a", 9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void replaceKeyWithOldAndNewValueThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().replace("a", 1, 9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void replaceKeyWithValueThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().replace("a", 9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void replaceAllThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().replaceAll((k, v) -> v + 10));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void computeIfAbsentOfPresentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().computeIfAbsent("a", k -> 99));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void computeIfAbsentOfAbsentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().computeIfAbsent("d", k -> 99));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void computeIfPresentOfPresentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().computeIfPresent("a", (k, v) -> v + 1));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void computeIfPresentOfAbsentKeyThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().computeIfPresent("d", (k, v) -> v + 1));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void computeThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().compute("a", (k, v) -> v + 1));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void mergeThrowsReadOnlyAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertRejected(subject, () -> subject.map().merge("a", 1, Integer::sum));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void keySetRemoveThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> subject.map().keySet().remove("a"));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void keySetClearThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> subject.map().keySet().clear());
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void keySetIteratorRemoveAfterNextThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> {
                Iterator<String> keys = subject.map().keySet().iterator();
                keys.next();
                keys.remove();
            });
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void entrySetRemoveThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> subject.map().entrySet().remove(Map.entry("a", 1)));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void entrySetIteratorRemoveAfterNextThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> {
                Iterator<Map.Entry<String, Integer>> entries =
                        subject.map().entrySet().iterator();
                entries.next();
                entries.remove();
            });
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void entrySetClearThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            assertUnsupported(subject, () -> subject.map().entrySet().clear());
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void entrySetEntrySetValueThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            Map.Entry<String, Integer> entry = subject.map().entrySet().iterator().next();
            assertUnsupported(subject, () -> entry.setValue(9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void valuesAddThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            List<Integer> values = subject.map().values();
            assertUnsupported(subject, () -> values.add(9));
            assertUnchanged(subject, expected);
        }
    }

    @Test
    void valuesRemoveThrowsUnsupportedAndLeavesMapUnchanged() {
        for (Subject subject : subjectsOf(seed())) {
            Map<String, Integer> expected = seed();
            List<Integer> values = subject.map().values();
            assertUnsupported(subject, () -> values.remove(Integer.valueOf(1)));
            assertUnchanged(subject, expected);
        }
    }
}
