// --- about start ---
// desc: Pins the exact public method names of Enumerable and the absent lazy step names.
// outline: EnumerableApiPinTest
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class EnumerableApiPinTest {

    private static final Set<String> EXPECTED_NAMES = Set.of(
            "stream", "toList", "toSet", "toMap", "groupBy", "count", "isEmpty", "findFirst",
            "lazy");

    private static final List<String> STEP_NAMES = List.of(
            "filter", "reject", "map", "flatMap", "tapEach", "concat", "take", "skip",
            "takeWhile", "takeUntil", "skipWhile", "skipUntil", "keepOpen", "eager",
            "zip", "chunk", "sliding", "chunkWhile", "firstOrFail", "sole", "containsWhere",
            "every", "search", "sum", "sumDouble", "sumDecimal", "avg", "min", "max", "reduce",
            "implode", "join");

    private static Set<String> publicNames(Class<?> type) {
        Set<String> names = new TreeSet<>();
        for (Method method : type.getMethods()) {
            Class<?> owner = method.getDeclaringClass();
            if (owner == Object.class || owner == Iterable.class
                    || method.isSynthetic() || method.isBridge()) {
                continue;
            }
            names.add(method.getName());
        }
        return names;
    }

    @Test
    void enumerableDeclaresExactlyTheKnownPublicNames() {
        assertEquals(new TreeSet<>(EXPECTED_NAMES), publicNames(Enumerable.class));
    }

    @Test
    void enumerableDeclaresNoLazyStepOrLazyTerminalName() {
        Set<String> names = publicNames(Enumerable.class);
        for (String step : STEP_NAMES) {
            assertFalse(names.contains(step), step);
        }
    }

    @Test
    void enumerableListDeclaresNeitherEagerNorKeepOpenNorTapEach() {
        boolean declared = Arrays.stream(EnumerableList.class.getDeclaredMethods())
                .map(Method::getName)
                .anyMatch(name -> name.equals("eager") || name.equals("keepOpen")
                        || name.equals("tapEach"));

        assertFalse(declared);
        Set<String> names = publicNames(EnumerableList.class);
        assertTrue(Collections.disjoint(names, List.of("eager", "keepOpen", "tapEach")));
    }
}
