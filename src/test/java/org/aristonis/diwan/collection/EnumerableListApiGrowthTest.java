// --- about start ---
// desc: Tests the declared overloads and default members of EnumerableList.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class EnumerableListApiGrowthTest {

    private static final List<String> NEW_NAMES = Arrays.asList(
            "sortBy", "sortUsing", "unique", "duplicates", "diff",
            "intersection", "partition", "pluck", "implode", "join",
            "filter", "reject", "map", "flatMap", "each", "eachWhile", "tap", "pipe",
            "applyWhen", "applyUnless", "concat", "reverse", "zip", "pad");

    private static final List<String> EXCLUDED_NAMES = Arrays.asList(
            "sortByDesc", "sortDesc", "uniqueStrict", "duplicatesStrict",
            "intersect", "diffUsing", "diffAssoc", "intersectUsing",
            "when", "unless", "reversed");

    private static List<Method> declaredNamed(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.getName().equals(name))
                .collect(Collectors.toList());
    }

    private static List<String> publicMethodNames(Class<?> type) {
        return Arrays.stream(type.getMethods())
                .map(Method::getName)
                .collect(Collectors.toList());
    }

    // Members on EnumerableList

    @Test
    void sortByHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "sortBy").size());
    }

    @Test
    void sortByOverloadsAreDefaultMethods() {
        for (Method method : declaredNamed(EnumerableList.class, "sortBy")) {
            assertTrue(method.isDefault(), method + " is not a default method");
        }
    }

    @Test
    void uniqueHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "unique").size());
    }

    @Test
    void duplicatesHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "duplicates").size());
    }

    @Test
    void implodeHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "implode").size());
    }

    @Test
    void applyWhenHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "applyWhen").size());
    }

    @Test
    void applyUnlessHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "applyUnless").size());
    }

    @Test
    void singleOverloadNewMembersAreDeclaredOnEnumerableList() {
        for (String name : Arrays.asList(
                "sortUsing", "diff", "intersection", "partition", "pluck", "join",
                "filter", "reject", "map", "flatMap", "each", "eachWhile", "tap", "pipe",
                "concat", "reverse", "zip", "pad")) {
            assertEquals(1, declaredNamed(EnumerableList.class, name).size(), name + " overload count");
        }
    }

    @Test
    void everyNewNameHasAtLeastOneDeclaredMemberOnEnumerableList() {
        for (String name : NEW_NAMES) {
            assertFalse(declaredNamed(EnumerableList.class, name).isEmpty(),
                    name + " is not declared");
        }
    }

    @Test
    void everyNewMemberOnEnumerableListIsDefaultAndNotStatic() {
        for (String name : NEW_NAMES) {
            for (Method method : declaredNamed(EnumerableList.class, name)) {
                assertTrue(method.isDefault(), method + " is not a default method");
                assertFalse(Modifier.isStatic(method.getModifiers()), method + " is static");
                assertFalse(Modifier.isAbstract(method.getModifiers()), method + " is abstract");
            }
        }
    }

    @Test
    void excludedNamesAreNotDeclaredOnEnumerableList() {
        for (String name : EXCLUDED_NAMES) {
            assertTrue(declaredNamed(EnumerableList.class, name).isEmpty(), name + " is declared");
        }
    }

    @Test
    void excludedNamesAreNotPublicOnEnumerableList() {
        List<String> publicNames = publicMethodNames(EnumerableList.class);

        for (String name : EXCLUDED_NAMES) {
            assertFalse(publicNames.contains(name), name + " is public");
        }
    }

    @Test
    void sortIsNotDeclaredOnEnumerableListItself() {
        assertTrue(declaredNamed(EnumerableList.class, "sort").isEmpty());
    }

    // Enumerable

    @Test
    void enumerableDeclaresNoneOfTheNewNames() {
        for (String name : NEW_NAMES) {
            assertTrue(declaredNamed(Enumerable.class, name).isEmpty(), name + " is declared on Enumerable");
        }
    }

    // Subclass hooks

    private static void assertSingleProtectedInstanceMember(
            Class<?> type, String name, Class<?> parameterType) {
        List<Method> methods = declaredNamed(type, name);
        assertEquals(1, methods.size(), name + " overload count on " + type.getSimpleName());
        Method method = methods.get(0);
        assertTrue(Modifier.isProtected(method.getModifiers()), name + " is not protected");
        assertFalse(Modifier.isFinal(method.getModifiers()), name + " is final");
        assertFalse(Modifier.isStatic(method.getModifiers()), name + " is static");
        assertEquals(1, method.getParameterCount(), name + " parameter count");
        assertEquals(parameterType, method.getParameterTypes()[0], name + " parameter type");
    }

    @Test
    void abstractListDeclaresProtectedNewListTakingAList() {
        assertSingleProtectedInstanceMember(AbstractEnumerableList.class, "newList", List.class);
    }

    @Test
    void abstractListDeclaresProtectedSamenessTakingAnObject() {
        assertSingleProtectedInstanceMember(AbstractEnumerableList.class, "sameness", Object.class);
    }

    @Test
    void enumerableListDeclaresNoNewListHook() {
        assertTrue(declaredNamed(EnumerableList.class, "newList").isEmpty(),
                "newList is declared on EnumerableList");
    }

    @Test
    void enumerableListDeclaresNoSamenessHook() {
        assertTrue(declaredNamed(EnumerableList.class, "sameness").isEmpty(),
                "sameness is declared on EnumerableList");
    }
}
