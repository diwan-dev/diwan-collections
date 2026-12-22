// --- about start ---
// desc: Tests the public surface of EnumerableMap and the internal map classes.
// outline: type contract; declared public names and count of 21; sortKeys with three overloads;
//   signatures of factories, flip, sortKeys, mergeWith, union and keying methods; internal
//   classes; change methods final and public.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;
import org.aristonis.diwan.contracts.support.Jsonable;
import org.junit.jupiter.api.Test;

class EnumerableMapApiTest {

    private static final String INTERNAL_PACKAGE = "org.aristonis.diwan.collection.internal";

    private static final String PACKAGE_PREFIX = INTERNAL_PACKAGE + ".";

    private static final List<String> CHANGE_NAMES = Arrays.asList(
            "put", "remove", "putAll", "clear", "putIfAbsent", "replace", "replaceAll",
            "computeIfAbsent", "computeIfPresent", "compute", "merge");

    private static final int CHANGE_METHOD_COUNT = 13;

    private static List<Method> declaredNamed(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> method.getName().equals(name))
                .collect(Collectors.toList());
    }

    private static Method onlyDeclared(String name) {
        List<Method> found = declaredNamed(EnumerableMap.class, name);
        assertEquals(1, found.size(), name + " declared once");
        return found.get(0);
    }

    private static Method declaredWith(String name, Class<?>... parameterTypes) {
        return declaredNamed(EnumerableMap.class, name).stream()
                .filter(method -> Arrays.equals(method.getParameterTypes(), parameterTypes))
                .findFirst()
                .orElseThrow(() -> new AssertionError(name + " with the given parameters"));
    }

    private static Set<String> publicDeclaredNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Class<?> load(String simpleName) throws ClassNotFoundException {
        return Class.forName(PACKAGE_PREFIX + simpleName);
    }

    private static void assertSignature(Method method, Class<?> returnType,
            Class<?>... parameterTypes) {
        assertEquals(returnType, method.getReturnType(), method + " return type");
        assertArrayEquals(parameterTypes, method.getParameterTypes(), method + " parameters");
    }

    // The public type

    @Test
    void enumerableMapIsPublic() {
        assertTrue(Modifier.isPublic(EnumerableMap.class.getModifiers()));
    }

    @Test
    void enumerableMapIsAnInterface() {
        assertTrue(EnumerableMap.class.isInterface());
    }

    @Test
    void enumerableMapHasMapAndJsonableAsDirectSuperInterfaces() {
        assertEquals(
                Arrays.asList(Map.class, Jsonable.class),
                Arrays.asList(EnumerableMap.class.getInterfaces()));
    }

    @Test
    void enumerableMapIsNotIterable() {
        assertFalse(Iterable.class.isAssignableFrom(EnumerableMap.class));
    }

    @Test
    void enumerableMapIsNotEnumerable() {
        assertFalse(Enumerable.class.isAssignableFrom(EnumerableMap.class));
    }

    // Declared members

    @Test
    void declaredPublicMethodsAreExactlyTheDesignedSet() {
        Set<String> expected = new TreeSet<>(Arrays.asList(
                "of", "adopt", "empty", "values", "flip", "sortKeys", "mergeWith", "union",
                "only", "except", "filter", "mapWithKeys", "keyBy", "groupBy", "countBy", "toJson",
                "toPrettyJson"));

        assertEquals(expected, publicDeclaredNames(EnumerableMap.class));
    }

    @Test
    void declaredPublicMethodCountIsTwentyOneWithThreeOfSortKeysToJsonAndToPrettyJson() {
        long count = Arrays.stream(EnumerableMap.class.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .count();

        assertEquals(21, count);
    }

    @Test
    void sortKeysHasThreeDeclaredOverloads() {
        assertEquals(3, declaredNamed(EnumerableMap.class, "sortKeys").size());
    }

    @Test
    void everyOtherNamedMemberIsDeclaredOnce() {
        for (String name : Arrays.asList("of", "adopt", "empty", "values", "flip", "only",
                "except", "filter", "mapWithKeys", "keyBy", "groupBy", "countBy")) {
            assertEquals(1, declaredNamed(EnumerableMap.class, name).size(), name);
        }
    }

    @Test
    void countByHasNoZeroArgumentForm() {
        List<Method> overloads = declaredNamed(EnumerableMap.class, "countBy");

        assertEquals(1, overloads.size());
        assertEquals(1, overloads.get(0).getParameterCount());
    }

    @Test
    void factoriesAreStatic() {
        for (String name : Arrays.asList("of", "adopt", "empty")) {
            assertTrue(Modifier.isStatic(onlyDeclared(name).getModifiers()), name);
        }
    }

    @Test
    void everyInstanceMemberExceptValuesIsADefaultMethod() {
        for (Method method : EnumerableMap.class.getDeclaredMethods()) {
            if (method.isSynthetic() || Modifier.isStatic(method.getModifiers())
                    || method.getName().equals("values")) {
                continue;
            }
            assertTrue(method.isDefault(), method + " is not a default method");
        }
    }

    @Test
    void valuesIsAbstractAndReturnsEnumerableList() {
        Method values = onlyDeclared("values");

        assertFalse(values.isDefault());
        assertTrue(Modifier.isAbstract(values.getModifiers()));
        assertSignature(values, EnumerableList.class);
    }

    // Signatures

    @Test
    void flipTakesNothingAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("flip"), EnumerableMap.class);
    }

    @Test
    void sortKeysOverloadsAreNoArgumentSortDirectionAndComparator() {
        List<Method> overloads = declaredNamed(EnumerableMap.class, "sortKeys");
        Set<List<Class<?>>> shapes = overloads.stream()
                .map(method -> Arrays.<Class<?>>asList(method.getParameterTypes()))
                .collect(Collectors.toSet());

        Set<List<Class<?>>> expected = new java.util.HashSet<>();
        expected.add(Arrays.<Class<?>>asList());
        expected.add(Arrays.<Class<?>>asList(SortDirection.class));
        expected.add(Arrays.<Class<?>>asList(Comparator.class));
        assertEquals(expected, shapes);
        for (Method method : overloads) {
            assertEquals(EnumerableMap.class, method.getReturnType());
        }
    }

    @Test
    void sortKeysWithComparatorReturnsEnumerableMap() {
        assertSignature(declaredWith("sortKeys", Comparator.class), EnumerableMap.class,
                Comparator.class);
    }

    @Test
    void mergeWithTakesAMapAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("mergeWith"), EnumerableMap.class, Map.class);
    }

    @Test
    void unionTakesAMapAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("union"), EnumerableMap.class, Map.class);
    }

    @Test
    void onlyTakesAnIterableAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("only"), EnumerableMap.class, Iterable.class);
    }

    @Test
    void exceptTakesAnIterableAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("except"), EnumerableMap.class, Iterable.class);
    }

    @Test
    void filterTakesABiPredicateAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("filter"), EnumerableMap.class, BiPredicate.class);
    }

    @Test
    void mapWithKeysTakesABiFunctionAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("mapWithKeys"), EnumerableMap.class, BiFunction.class);
    }

    @Test
    void keyByTakesABiFunctionAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("keyBy"), EnumerableMap.class, BiFunction.class);
    }

    @Test
    void groupByTakesABiFunctionAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("groupBy"), EnumerableMap.class, BiFunction.class);
    }

    @Test
    void countByTakesABiFunctionAndReturnsEnumerableMap() {
        assertSignature(onlyDeclared("countBy"), EnumerableMap.class, BiFunction.class);
    }

    // Internal classes

    @Test
    void readOnlyEnumerableMapLivesInTheInternalPackage() throws ClassNotFoundException {
        assertEquals(INTERNAL_PACKAGE, load("ReadOnlyEnumerableMap").getPackageName());
    }

    @Test
    void copiedEnumerableMapLivesInTheInternalPackage() throws ClassNotFoundException {
        assertEquals(INTERNAL_PACKAGE, load("CopiedEnumerableMap").getPackageName());
    }

    @Test
    void adoptedEnumerableMapLivesInTheInternalPackage() throws ClassNotFoundException {
        assertEquals(INTERNAL_PACKAGE, load("AdoptedEnumerableMap").getPackageName());
    }

    @Test
    void mapKeyingLivesInTheInternalPackage() throws ClassNotFoundException {
        assertEquals(INTERNAL_PACKAGE, load("MapKeying").getPackageName());
    }

    @Test
    void listKeyingLivesInTheInternalPackage() throws ClassNotFoundException {
        assertEquals(INTERNAL_PACKAGE, load("ListKeying").getPackageName());
    }

    @Test
    void readOnlyEnumerableMapIsAbstract() throws ClassNotFoundException {
        assertTrue(Modifier.isAbstract(load("ReadOnlyEnumerableMap").getModifiers()));
    }

    @Test
    void copiedEnumerableMapIsFinal() throws ClassNotFoundException {
        assertTrue(Modifier.isFinal(load("CopiedEnumerableMap").getModifiers()));
    }

    @Test
    void adoptedEnumerableMapIsFinal() throws ClassNotFoundException {
        assertTrue(Modifier.isFinal(load("AdoptedEnumerableMap").getModifiers()));
    }

    @Test
    void readOnlyEnumerableMapDeclaresTheChangeMethodsAsFinalPublic()
            throws ClassNotFoundException {
        Class<?> type = load("ReadOnlyEnumerableMap");

        List<Method> changes = Arrays.stream(type.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> CHANGE_NAMES.contains(method.getName()))
                .collect(Collectors.toList());

        assertEquals(CHANGE_METHOD_COUNT, changes.size());
        for (Method method : changes) {
            assertTrue(Modifier.isPublic(method.getModifiers()), method + " is not public");
            assertTrue(Modifier.isFinal(method.getModifiers()), method + " is not final");
        }
    }

    @Test
    void noMapClassImplementsSerializable() throws ClassNotFoundException {
        for (String name : Arrays.asList("ReadOnlyEnumerableMap", "CopiedEnumerableMap",
                "AdoptedEnumerableMap", "CoveredEnumerableMap")) {
            assertFalse(Serializable.class.isAssignableFrom(load(name)), name);
        }
    }
}
