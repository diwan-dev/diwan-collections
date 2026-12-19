// --- about start ---
// desc: Tests the shape of LazyEnumerable: only iterator and the thirteen steps are abstract, and every default method of Enumerable has a pass-aware override.
// outline: abstractMembersAreTheIteratorAndTheThirteenSteps, everyEnumerableDefaultIsOverridden
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class LazyEnumerableApiShapeTest {

    private static final Set<String> EXPECTED_ABSTRACT = new TreeSet<>(List.of("iterator",
            "filter", "reject", "map", "flatMap", "tapEach", "concat", "take", "skip",
            "takeWhile", "takeUntil", "skipWhile", "skipUntil", "keepOpen"));

    private static boolean isReal(Method method) {
        return !method.isSynthetic() && !method.isBridge();
    }

    @Test
    void abstractMembersAreTheIteratorAndTheThirteenSteps() {
        Set<String> abstractNames = Arrays.stream(LazyEnumerable.class.getMethods())
                .filter(LazyEnumerableApiShapeTest::isReal)
                .filter(method -> Modifier.isAbstract(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(EXPECTED_ABSTRACT, abstractNames,
                "before LazyEnumerable is released, add a new abstract step to EXPECTED_ABSTRACT;"
                        + " after its first release, a new member must be a default method");
    }

    @Test
    void everyEnumerableDefaultIsOverridden() {
        List<String> missing = new ArrayList<>();
        for (Method method : Enumerable.class.getDeclaredMethods()) {
            if (isReal(method) && method.isDefault() && !isOverridden(method)) {
                missing.add(method.getName());
            }
        }

        assertTrue(missing.isEmpty(),
                () -> "add a pass-aware override to LazyEnumerable for " + missing);
    }

    private static boolean isOverridden(Method method) {
        try {
            LazyEnumerable.class.getDeclaredMethod(method.getName(), method.getParameterTypes());
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
