// --- about start ---
// desc: Tests the public surface of Arr (twenty static members), the non-public path helper
//   classes and the wrap member of EnumerableList.
// outline: Arr shape, Arr members, helper classes, EnumerableList.wrap, path package types
// --- about end ---
package org.aristonis.diwan.collection.path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.junit.jupiter.api.Test;

class ArrApiTest {

    private static final String PACKAGE_PREFIX = "org.aristonis.diwan.collection.path.";

    private static final Path SOURCES =
            Path.of("src/main/java/org/aristonis/diwan/collection/path");

    private static final Pattern PUBLIC_TYPE = Pattern.compile(
            "^public\\s+(final\\s+|abstract\\s+)?(class|interface|enum)\\s+(\\w+)");

    private static final int ARR_METHOD_COUNT = 20;

    private static final List<String> HELPER_NAMES = Arrays.asList(
            "PathWalk", "PathWriting", "PathFlattening", "PathRemoval",
            "TreeCopying");

    private static List<Method> declaredMethods(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .collect(Collectors.toList());
    }

    private static List<Method> declaredNamed(String name) {
        return declaredMethods(Arr.class).stream()
                .filter(method -> method.getName().equals(name))
                .collect(Collectors.toList());
    }

    private static Method declared(String name, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        return Arr.class.getDeclaredMethod(name, parameterTypes);
    }

    private static void assertSignature(Method method, Class<?> returnType,
            Class<?>... parameterTypes) {
        assertEquals(returnType, method.getReturnType(), method + " return type");
        assertArrayEquals(parameterTypes, method.getParameterTypes(), method + " parameters");
        assertTrue(Modifier.isPublic(method.getModifiers()), method + " is public");
        assertTrue(Modifier.isStatic(method.getModifiers()), method + " is static");
    }

    private static Set<String> publicTopLevelTypes() throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.list(SOURCES)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java"))
                    .collect(Collectors.toList())) {
                for (String line : Files.readAllLines(file)) {
                    java.util.regex.Matcher matcher = PUBLIC_TYPE.matcher(line);
                    if (matcher.find()) {
                        names.add(matcher.group(3));
                    }
                }
            }
        }
        return names;
    }

    // The type

    @Test
    void arrIsPublic() {
        assertTrue(Modifier.isPublic(Arr.class.getModifiers()));
    }

    @Test
    void arrIsFinal() {
        assertTrue(Modifier.isFinal(Arr.class.getModifiers()));
    }

    @Test
    void arrIsAClassNotAnInterfaceOrEnum() {
        assertFalse(Arr.class.isInterface());
        assertFalse(Arr.class.isEnum());
    }

    @Test
    void arrHasOnePrivateConstructorWithoutParameters() {
        Constructor<?>[] constructors = Arr.class.getDeclaredConstructors();

        assertEquals(1, constructors.length);
        assertTrue(Modifier.isPrivate(constructors[0].getModifiers()));
        assertEquals(0, constructors[0].getParameterCount());
    }

    // Members

    @Test
    void arrDeclaresExactlyTwentyMethodsAndAllArePublicStatic() {
        List<Method> methods = declaredMethods(Arr.class);

        assertEquals(ARR_METHOD_COUNT, methods.size());
        for (Method method : methods) {
            assertTrue(Modifier.isPublic(method.getModifiers()), method + " is public");
            assertTrue(Modifier.isStatic(method.getModifiers()), method + " is static");
        }
    }

    @Test
    void arrMethodNamesAreTheDesignedSet() {
        Set<String> names = declaredMethods(Arr.class).stream()
                .map(Method::getName).collect(Collectors.toCollection(TreeSet::new));

        assertEquals(new TreeSet<>(Arrays.asList("get", "getAs", "has", "set", "forget", "dot",
                "undot", "dataGet", "dataSet", "dataForget", "dataFill", "deepCopy",
                "deepUnmodifiable")), names);
    }

    @Test
    void hasDataAndWholeTreeMembersEachHaveTwoOverloads() {
        for (String name : Arrays.asList("has", "dataGet", "dataSet", "dataForget",
                "dataFill", "deepCopy", "deepUnmodifiable")) {
            assertEquals(2, declaredNamed(name).size(), name);
        }
    }

    @Test
    void everyOtherNamedMethodIsDeclaredOnce() {
        for (String name : Arrays.asList("get", "getAs", "set", "forget", "dot", "undot")) {
            assertEquals(1, declaredNamed(name).size(), name);
        }
    }

    @Test
    void getHasTheDesignedSignature() throws NoSuchMethodException {
        assertSignature(declared("get", Map.class, String.class, Object.class), Object.class,
                Map.class, String.class, Object.class);
    }

    @Test
    void getAsHasTheDesignedSignature() throws NoSuchMethodException {
        assertSignature(declared("getAs", Map.class, String.class, Class.class), Optional.class,
                Map.class, String.class, Class.class);
    }

    @Test
    void getAsGenericReturnTypeIsOptionalOfT() throws NoSuchMethodException {
        Method method = declared("getAs", Map.class, String.class, Class.class);

        assertEquals("java.util.Optional<T>", method.getGenericReturnType().getTypeName());
        assertEquals(1, method.getTypeParameters().length);
    }

    @Test
    void getAsTypeParameterIsTheClassArgument() throws NoSuchMethodException {
        Method method = declared("getAs", Map.class, String.class, Class.class);

        assertEquals("java.lang.Class<T>", method.getGenericParameterTypes()[2].getTypeName());
    }

    @Test
    void hasHasPathAndIterableOverloads() throws NoSuchMethodException {
        assertSignature(declared("has", Map.class, String.class), boolean.class,
                Map.class, String.class);
        assertSignature(declared("has", Map.class, Iterable.class), boolean.class,
                Map.class, Iterable.class);
    }

    @Test
    void hasIterableParameterIsAnIterableOfString() throws NoSuchMethodException {
        Method method = declared("has", Map.class, Iterable.class);

        assertEquals("java.lang.Iterable<java.lang.String>",
                method.getGenericParameterTypes()[1].getTypeName());
    }

    @Test
    void setAndForgetReturnAnEnumerableMap() throws NoSuchMethodException {
        assertSignature(declared("set", Map.class, String.class, Object.class),
                EnumerableMap.class, Map.class, String.class, Object.class);
        assertSignature(declared("forget", Map.class, String.class), EnumerableMap.class,
                Map.class, String.class);
    }

    @Test
    void dotAndUndotReturnAnEnumerableMapOfStringToObject() throws NoSuchMethodException {
        Method dot = declared("dot", Map.class);
        Method undot = declared("undot", Map.class);

        assertSignature(dot, EnumerableMap.class, Map.class);
        assertSignature(undot, EnumerableMap.class, Map.class);
        assertEquals("org.aristonis.diwan.collection.EnumerableMap<java.lang.String, "
                + "java.lang.Object>", dot.getGenericReturnType().getTypeName());
        assertEquals("org.aristonis.diwan.collection.EnumerableMap<java.lang.String, "
                + "java.lang.Object>", undot.getGenericReturnType().getTypeName());
    }

    @Test
    void dataGetHasPathAndSegmentOverloads() throws NoSuchMethodException {
        assertSignature(declared("dataGet", Object.class, String.class, Object.class),
                Object.class, Object.class, String.class, Object.class);
        assertSignature(declared("dataGet", Object.class, List.class, Object.class),
                Object.class, Object.class, List.class, Object.class);
    }

    @Test
    void dataSetHasPathAndSegmentOverloads() throws NoSuchMethodException {
        assertSignature(declared("dataSet", Object.class, String.class, Object.class),
                Object.class, Object.class, String.class, Object.class);
        assertSignature(declared("dataSet", Object.class, List.class, Object.class),
                Object.class, Object.class, List.class, Object.class);
    }

    @Test
    void dataForgetHasPathAndSegmentOverloads() throws NoSuchMethodException {
        assertSignature(declared("dataForget", Object.class, String.class), Object.class,
                Object.class, String.class);
        assertSignature(declared("dataForget", Object.class, List.class), Object.class,
                Object.class, List.class);
    }

    @Test
    void dataFillHasPathAndSegmentOverloads() throws NoSuchMethodException {
        assertSignature(declared("dataFill", Object.class, String.class, Object.class),
                Object.class, Object.class, String.class, Object.class);
        assertSignature(declared("dataFill", Object.class, List.class, Object.class),
                Object.class, Object.class, List.class, Object.class);
    }

    @Test
    void newSegmentOverloadsTakeAListOfString() throws NoSuchMethodException {
        Method dataForget = declared("dataForget", Object.class, List.class);
        Method dataFill = declared("dataFill", Object.class, List.class, Object.class);

        assertEquals("java.util.List<java.lang.String>",
                dataForget.getGenericParameterTypes()[1].getTypeName());
        assertEquals("java.util.List<java.lang.String>",
                dataFill.getGenericParameterTypes()[1].getTypeName());
    }

    @Test
    void segmentOverloadsTakeAListOfString() throws NoSuchMethodException {
        Method dataGet = declared("dataGet", Object.class, List.class, Object.class);
        Method dataSet = declared("dataSet", Object.class, List.class, Object.class);

        assertEquals("java.util.List<java.lang.String>",
                dataGet.getGenericParameterTypes()[1].getTypeName());
        assertEquals("java.util.List<java.lang.String>",
                dataSet.getGenericParameterTypes()[1].getTypeName());
    }

    @Test
    void deepCopyHasMapAndListOverloads() throws NoSuchMethodException {
        assertSignature(declared("deepCopy", Map.class), Map.class, Map.class);
        assertSignature(declared("deepCopy", List.class), List.class, List.class);
    }

    @Test
    void deepUnmodifiableHasMapAndListOverloads() throws NoSuchMethodException {
        assertSignature(declared("deepUnmodifiable", Map.class), EnumerableMap.class, Map.class);
        assertSignature(declared("deepUnmodifiable", List.class), EnumerableList.class,
                List.class);
    }

    @Test
    void arrDeclaresNoPublicOrProtectedFieldConstructorOrNestedType() {
        for (java.lang.reflect.Field field : Arr.class.getDeclaredFields()) {
            assertFalse(isExposed(field.getModifiers()), field + " is exposed");
        }
        for (Constructor<?> constructor : Arr.class.getDeclaredConstructors()) {
            assertFalse(isExposed(constructor.getModifiers()), constructor + " is exposed");
        }
        for (Class<?> nested : Arr.class.getDeclaredClasses()) {
            assertFalse(isExposed(nested.getModifiers()), nested + " is exposed");
        }
        assertEquals(0, Arr.class.getClasses().length);
        assertEquals(0, Arr.class.getFields().length);
    }

    private static boolean isExposed(int modifiers) {
        return Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers);
    }

    // Helper classes

    @Test
    void helperClassesAreFinalAndNotPublic() throws ClassNotFoundException {
        for (String name : HELPER_NAMES) {
            Class<?> type = Class.forName(PACKAGE_PREFIX + name);

            assertTrue(Modifier.isFinal(type.getModifiers()), name + " is final");
            assertFalse(Modifier.isPublic(type.getModifiers()), name + " is not public");
        }
    }

    @Test
    void helperClassesHaveOnePrivateConstructor() throws ClassNotFoundException {
        for (String name : HELPER_NAMES) {
            Constructor<?>[] constructors = Class.forName(PACKAGE_PREFIX + name)
                    .getDeclaredConstructors();

            assertEquals(1, constructors.length, name);
            assertTrue(Modifier.isPrivate(constructors[0].getModifiers()), name);
        }
    }

    // EnumerableList.wrap

    @Test
    void enumerableListDeclaresOneStaticWrapWithOneParameter() {
        List<Method> found = Arrays.stream(EnumerableList.class.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> method.getName().equals("wrap"))
                .collect(Collectors.toList());

        assertEquals(1, found.size());
        Method wrap = found.get(0);
        assertTrue(Modifier.isStatic(wrap.getModifiers()));
        assertTrue(Modifier.isPublic(wrap.getModifiers()));
        assertEquals(1, wrap.getParameterCount());
        assertEquals(EnumerableList.class, wrap.getReturnType());
    }

    @Test
    void wrapIsGenericInTheValueType() throws NoSuchMethodException {
        Method wrap = EnumerableList.class.getDeclaredMethod("wrap", Object.class);

        assertEquals(1, wrap.getTypeParameters().length);
        assertEquals("org.aristonis.diwan.collection.EnumerableList<T>",
                wrap.getGenericReturnType().getTypeName());
        assertEquals("T", wrap.getGenericParameterTypes()[0].getTypeName());
    }

    @Test
    void enumerableListStaticMembersAreTheShippedSetPlusWrap() {
        Set<String> names = Arrays.stream(EnumerableList.class.getDeclaredMethods())
                .filter(method -> !method.isSynthetic())
                .filter(method -> Modifier.isStatic(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(new TreeSet<>(Arrays.asList("of", "adopt", "empty", "make", "times",
                "range", "wrap")), names);
    }

    // Package types

    @Test
    void pathPackagePublicTypesAreOnlyArr() throws IOException {
        assertEquals(new TreeSet<>(List.of("Arr")), publicTopLevelTypes());
    }
}
