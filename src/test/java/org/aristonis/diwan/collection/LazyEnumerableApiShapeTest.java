// --- about start ---
// desc: Tests the shape of LazyEnumerable: only iterator and the twenty steps are abstract, and
//   every default method of Enumerable has a pass-aware override.
// outline: abstractMembersAreTheIteratorAndTheTwentySteps, everyEnumerableDefaultIsOverridden,
//   lazyEnumerableDeclaresBothGroupByOverloads,
//   whereMembersOnLazyEnumerableAreDefaultAndNotAbstract,
//   whereMembersOnLazyEnumerableKeepTheirOverloadCounts
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class LazyEnumerableApiShapeTest {

    private static final Set<String> EXPECTED_ABSTRACT = new TreeSet<>(List.of("iterator",
            "filter", "reject", "map", "flatMap", "tapEach", "concat", "take", "takeLast",
            "skip",
            "takeWhile", "takeUntil", "skipWhile", "skipUntil", "keepOpen", "zip", "zipAll",
            "chunk", "sliding", "chunkWhile", "chunkBy"));

    private static final int WHERE_MEMBER_COUNT = 10;

    private static final Map<String, Long> WHERE_OVERLOADS = Map.of(
            "where", 1L, "whereNull", 1L, "whereNotNull", 2L, "whereIn", 1L, "whereNotIn", 1L,
            "whereBetween", 1L, "whereNotBetween", 1L, "whereInstanceOf", 2L);

    private static boolean isReal(Method method) {
        return !method.isSynthetic() && !method.isBridge();
    }

    @Test
    void abstractMembersAreTheIteratorAndTheTwentySteps() {
        Set<String> abstractNames = Arrays.stream(LazyEnumerable.class.getMethods())
                .filter(LazyEnumerableApiShapeTest::isReal)
                .filter(method -> Modifier.isAbstract(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(EXPECTED_ABSTRACT, abstractNames,
                "the abstract members of LazyEnumerable changed");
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

    @Test
    void lazyEnumerableDeclaresBothGroupByOverloads() {
        List<List<Class<?>>> overloads = Arrays.stream(LazyEnumerable.class.getDeclaredMethods())
                .filter(LazyEnumerableApiShapeTest::isReal)
                .filter(method -> method.getName().equals("groupBy"))
                .map(method -> List.of(method.getParameterTypes()))
                .collect(Collectors.toList());

        assertTrue(overloads.contains(List.of(Function.class)),
                "groupBy(Function) is not declared");
        assertTrue(overloads.contains(List.of(Function.class, Function.class)),
                "groupBy(Function, Function) is not declared");
    }

    @Test
    void whereMembersOnLazyEnumerableAreDefaultAndNotAbstract() {
        List<Method> members = whereMembers();

        assertEquals(WHERE_MEMBER_COUNT, members.size(), "where members on LazyEnumerable");
        for (Method method : members) {
            assertTrue(method.isDefault(), method + " is not a default method");
            assertFalse(Modifier.isAbstract(method.getModifiers()), method + " is abstract");
        }
    }

    @Test
    void whereMembersOnLazyEnumerableKeepTheirOverloadCounts() {
        Map<String, Long> counts = whereMembers().stream()
                .collect(Collectors.groupingBy(Method::getName, Collectors.counting()));

        assertEquals(WHERE_OVERLOADS, counts);
    }

    private static List<Method> whereMembers() {
        return Arrays.stream(LazyEnumerable.class.getDeclaredMethods())
                .filter(LazyEnumerableApiShapeTest::isReal)
                .filter(method -> WHERE_OVERLOADS.containsKey(method.getName()))
                .collect(Collectors.toList());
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
