// --- about start ---
// desc: Tests the declared overloads and default members of EnumerableList.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;
import org.junit.jupiter.api.Test;

class EnumerableListApiGrowthTest {

    private static final List<String> WHERE_NAMES = Arrays.asList(
            "where", "whereNull", "whereNotNull", "whereIn", "whereNotIn",
            "whereBetween", "whereNotBetween", "whereInstanceOf");

    private static final List<String> NEW_NAMES = Stream.concat(
            Stream.of("sum", "sumDouble", "sumDecimal", "avg", "median", "min", "max", "mode",
                    "percentage", "percentageDecimal", "reduce", "every", "combine", "crossJoin",
                    "shuffled", "applyWhenEmpty", "chunkBy", "zipAll", "takeLast"),
            WHERE_NAMES.stream()).collect(Collectors.toUnmodifiableList());

    private static final List<String> SLICING_NAMES = Arrays.asList(
            "take", "skip", "slice", "nth", "forPage", "takeUntil", "takeWhile",
            "skipUntil", "skipWhile", "chunk", "chunkWhile", "split", "splitIn", "sliding");

    private static final List<String> SHIPPED_NAMES = Arrays.asList(
            "sortedBy", "sortUsing", "unique", "duplicates", "diff",
            "intersection", "partition", "pluck", "implode", "join",
            "filter", "reject", "map", "flatMap", "each", "eachWhile", "tap", "pipe",
            "applyWhen", "applyUnless", "concat", "reverse", "zip", "pad",
            "stream", "count", "findFirst", "findLast", "lastWhere", "firstOrFail",
            "sole", "containsWhere", "doesntContainWhere", "isNotEmpty", "search",
            "take", "skip", "slice", "nth", "forPage", "takeUntil", "takeWhile",
            "skipUntil", "skipWhile", "chunk", "chunkWhile", "split", "splitIn", "sliding");

    private static final List<String> TWO_OVERLOAD_NAMES = Arrays.asList(
            "sumDecimal", "mode", "percentageDecimal", "whereNotNull", "whereInstanceOf",
            "shuffled", "applyWhenEmpty");

    private static final List<String> SLICING_TWO_OVERLOAD_NAMES = Arrays.asList(
            "slice", "nth", "sliding");

    private static final int NEW_DECLARATION_COUNT = 34;

    private static final List<String> KEYED_NAMES = Arrays.asList(
            "flip", "mapWithKeys", "keyBy", "groupBy", "countBy");

    private static final List<String> KEYED_NAMES_NEW_TO_ENUMERABLE = Arrays.asList(
            "flip", "mapWithKeys", "keyBy", "countBy");

    private static final List<String> JSON_NAMES = Arrays.asList("toJson", "toPrettyJson");

    private static final int KEYED_DECLARATION_COUNT = 6;

    private static final List<String> EXCLUDED_NAMES = Arrays.asList(
            "sortByDesc", "sortDesc", "uniqueStrict", "duplicatesStrict",
            "intersect", "diffUsing", "diffAssoc", "intersectUsing",
            "when", "unless", "reversed", "sortBy",
            "average", "avgDecimal", "sumOrFail", "avgOrFail", "minOrFail", "maxOrFail",
            "minUsing", "maxUsing", "reduceWithKeys", "reduceSpread", "reduceInto",
            "sumInt", "summarize", "some", "whereStrict", "whereInStrict", "whereNotInStrict");

    private static final Set<String> STATIC_FACTORY_NAMES = new TreeSet<>(Arrays.asList(
            "of", "empty", "make", "times", "range", "adopt", "wrap"));

    private static final String ADOPTED_CLASS_NAME =
            "org.aristonis.diwan.collection.list.AdoptedEnumerableList";

    private static final String COPIED_CLASS_NAME =
            "org.aristonis.diwan.collection.list.CopiedEnumerableList";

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

    private static Set<String> defaultInstanceMethodNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods())
                .filter(Method::isDefault)
                .filter(method -> !Modifier.isStatic(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    // Members on EnumerableList

    @Test
    void sortedByHasTwoDeclaredOverloadsOnEnumerableList() {
        assertEquals(2, declaredNamed(EnumerableList.class, "sortedBy").size());
    }

    @Test
    void sortedByOverloadsAreDefaultMethods() {
        for (Method method : declaredNamed(EnumerableList.class, "sortedBy")) {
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
                "concat", "reverse", "zip", "zipAll", "pad")) {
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
        List<String> jdkListNames = publicMethodNames(List.class);

        for (String name : EXCLUDED_NAMES) {
            // JDK List methods vary by JDK version, so a name the running JDK defines is skipped.
            if (jdkListNames.contains(name)) {
                continue;
            }
            assertFalse(publicNames.contains(name), name + " is public");
        }
    }

    @Test
    void newMembersHaveTheDeclaredOverloadCountPerName() {
        for (String name : NEW_NAMES) {
            int expected = TWO_OVERLOAD_NAMES.contains(name) ? 2 : 1;
            assertEquals(expected, declaredNamed(EnumerableList.class, name).size(),
                    name + " overload count");
        }
    }

    @Test
    void newNamesDeclareEveryOverloadInTotal() {
        int total = 0;
        for (String name : NEW_NAMES) {
            total += declaredNamed(EnumerableList.class, name).size();
        }

        assertEquals(NEW_DECLARATION_COUNT, total);
    }

    @Test
    void slicingNamesKeepTheirOverloadCounts() {
        for (String name : SLICING_NAMES) {
            int expected = SLICING_TWO_OVERLOAD_NAMES.contains(name) ? 2 : 1;
            assertEquals(expected, declaredNamed(EnumerableList.class, name).size(),
                    name + " overload count");
        }
    }

    @Test
    void slicingMembersAreDeclaredDefaultAndNotStatic() {
        for (String name : SLICING_NAMES) {
            assertFalse(declaredNamed(EnumerableList.class, name).isEmpty(),
                    name + " is not declared");
            for (Method method : declaredNamed(EnumerableList.class, name)) {
                assertTrue(method.isDefault(), method + " is not a default method");
                assertFalse(Modifier.isStatic(method.getModifiers()), method + " is static");
            }
        }
    }

    @Test
    void newNamesAreNotMethodNamesOfJavaUtilList() {
        List<String> listNames = publicMethodNames(List.class);

        for (String name : NEW_NAMES) {
            assertFalse(listNames.contains(name), name + " is a java.util.List method");
        }
    }

    private static Method declaredWith(String name, Class<?>... parameterTypes) {
        List<Method> matches = declaredNamed(EnumerableList.class, name).stream()
                .filter(method -> Arrays.equals(method.getParameterTypes(), parameterTypes))
                .collect(Collectors.toList());
        assertEquals(1, matches.size(),
                name + Arrays.toString(parameterTypes) + " declaration count");
        return matches.get(0);
    }

    private static void assertSignature(
            Class<?> returnType, String name, Class<?>... parameterTypes) {
        assertEquals(returnType, declaredWith(name, parameterTypes).getReturnType(),
                name + Arrays.toString(parameterTypes) + " return type");
    }

    @Test
    void sumTakesAToLongFunctionAndReturnsLong() {
        assertSignature(long.class, "sum", ToLongFunction.class);
    }

    @Test
    void sumHasNoZeroArgumentOverload() {
        assertEquals(1, declaredNamed(EnumerableList.class, "sum").size());
        assertTrue(declaredNamed(EnumerableList.class, "sum").stream()
                .noneMatch(method -> method.getParameterCount() == 0));
    }

    @Test
    void sumDoubleTakesAToDoubleFunctionAndReturnsDouble() {
        assertSignature(double.class, "sumDouble", ToDoubleFunction.class);
    }

    @Test
    void sumDecimalDeclaresScaleAndScaleWithRoundingOverloads() {
        assertSignature(BigDecimal.class, "sumDecimal", Function.class, int.class);
        assertSignature(BigDecimal.class, "sumDecimal",
                Function.class, int.class, RoundingMode.class);
    }

    @Test
    void avgTakesAToDoubleFunctionAndReturnsOptionalDouble() {
        assertSignature(OptionalDouble.class, "avg", ToDoubleFunction.class);
    }

    @Test
    void medianTakesAToDoubleFunctionAndReturnsOptionalDouble() {
        assertSignature(OptionalDouble.class, "median", ToDoubleFunction.class);
    }

    @Test
    void minTakesAFunctionAndReturnsOptional() {
        assertSignature(Optional.class, "min", Function.class);
    }

    @Test
    void maxTakesAFunctionAndReturnsOptional() {
        assertSignature(Optional.class, "max", Function.class);
    }

    @Test
    void modeDeclaresNoArgumentAndFunctionOverloadsReturningAList() {
        assertSignature(EnumerableList.class, "mode");
        assertSignature(EnumerableList.class, "mode", Function.class);
    }

    @Test
    void percentageTakesAPredicateAndScaleAndReturnsOptionalDouble() {
        assertSignature(OptionalDouble.class, "percentage", Predicate.class, int.class);
    }

    @Test
    void percentageDecimalDeclaresScaleAndScaleWithRoundingOverloads() {
        assertSignature(Optional.class, "percentageDecimal", Predicate.class, int.class);
        assertSignature(Optional.class, "percentageDecimal",
                Predicate.class, int.class, RoundingMode.class);
    }

    @Test
    void reduceTakesAnInitialValueAndABiFunctionAndReturnsObject() {
        assertSignature(Object.class, "reduce", Object.class, BiFunction.class);
    }

    @Test
    void reduceHasNoOneArgumentOverload() {
        assertTrue(declaredNamed(EnumerableList.class, "reduce").stream()
                .noneMatch(method -> method.getParameterCount() == 1));
    }

    @Test
    void everyTakesAPredicateAndReturnsBoolean() {
        assertSignature(boolean.class, "every", Predicate.class);
    }

    @Test
    void combineTakesAListAndReturnsEnumerableMap() {
        assertSignature(EnumerableMap.class, "combine", List.class);
    }

    @Test
    void crossJoinTakesAListOfListsAndReturnsEnumerableList() {
        assertSignature(EnumerableList.class, "crossJoin", List.class);
    }

    @Test
    void chunkByTakesAFunctionAndReturnsAListOfLists() {
        assertSignature(EnumerableList.class, "chunkBy", Function.class);
    }

    @Test
    void shuffledAndApplyWhenEmptyHaveTheirOverloadSignatures() {
        assertSignature(EnumerableList.class, "shuffled");
        assertSignature(EnumerableList.class, "shuffled", Random.class);
        assertSignature(EnumerableList.class, "applyWhenEmpty", UnaryOperator.class);
        assertSignature(EnumerableList.class, "applyWhenEmpty",
                UnaryOperator.class, UnaryOperator.class);
    }

    @Test
    void slidingHasNoZeroParameterOverload() {
        for (Method method : declaredNamed(EnumerableList.class, "sliding")) {
            assertTrue(method.getParameterCount() > 0, method + " takes no arguments");
        }
    }

    @Test
    void declaredDefaultMembersAreExactlyTheShippedNamesPlusNewNames() {
        Set<String> declared = defaultInstanceMethodNames(EnumerableList.class);
        assertFalse(declared.isEmpty(), "no default members are declared");

        Set<String> removedShipped = SHIPPED_NAMES.stream()
                .filter(name -> !declared.contains(name))
                .collect(Collectors.toCollection(TreeSet::new));
        assertTrue(removedShipped.isEmpty(), "shipped names not declared: " + removedShipped);

        Set<String> added = declared.stream()
                .filter(name -> !SHIPPED_NAMES.contains(name))
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> expectedAdded = new TreeSet<>(NEW_NAMES);
        expectedAdded.addAll(KEYED_NAMES);
        expectedAdded.addAll(JSON_NAMES);
        assertEquals(expectedAdded, added);
    }

    @Test
    void sortIsNotDeclaredOnEnumerableListItself() {
        assertTrue(declaredNamed(EnumerableList.class, "sort").isEmpty());
    }

    @Test
    void keyedNamesDeclareTheDeclaredOverloadCountPerName() {
        for (String name : KEYED_NAMES) {
            int expected = name.equals("countBy") ? 2 : 1;
            assertEquals(expected, declaredNamed(EnumerableList.class, name).size(),
                    name + " overload count");
        }
    }

    @Test
    void keyedNamesDeclareSixMembersInTotal() {
        int total = 0;
        for (String name : KEYED_NAMES) {
            total += declaredNamed(EnumerableList.class, name).size();
        }

        assertEquals(KEYED_DECLARATION_COUNT, total);
    }

    @Test
    void keyedMembersAreDefaultAndNotStatic() {
        for (String name : KEYED_NAMES) {
            for (Method method : declaredNamed(EnumerableList.class, name)) {
                assertTrue(method.isDefault(), method + " is not a default method");
                assertFalse(Modifier.isStatic(method.getModifiers()), method + " is static");
                assertFalse(Modifier.isAbstract(method.getModifiers()), method + " is abstract");
            }
        }
    }

    @Test
    void keyedNamesAreNotMethodNamesOfJavaUtilList() {
        List<String> listNames = publicMethodNames(List.class);

        for (String name : KEYED_NAMES) {
            assertFalse(listNames.contains(name), name + " is a java.util.List method");
        }
    }

    @Test
    void flipTakesNoArgumentsAndReturnsEnumerableMap() {
        assertSignature(EnumerableMap.class, "flip");
    }

    @Test
    void mapWithKeysTakesAFunctionAndReturnsEnumerableMap() {
        assertSignature(EnumerableMap.class, "mapWithKeys", Function.class);
    }

    @Test
    void keyByTakesAFunctionAndReturnsEnumerableMap() {
        assertSignature(EnumerableMap.class, "keyBy", Function.class);
    }

    @Test
    void groupByTakesAFunctionAndReturnsEnumerableMap() {
        assertSignature(EnumerableMap.class, "groupBy", Function.class);
    }

    @Test
    void enumerableListDeclaresNoGroupByWithAKeyAndValueFunction() {
        Class<?>[] keyAndValue = {Function.class, Function.class};

        assertTrue(declaredNamed(EnumerableList.class, "groupBy").stream()
                .noneMatch(method -> Arrays.equals(method.getParameterTypes(), keyAndValue)),
                "groupBy(Function, Function) is declared on EnumerableList");
    }

    @Test
    void countByDeclaresNoArgumentAndFunctionOverloadsReturningEnumerableMap() {
        assertSignature(EnumerableMap.class, "countBy");
        assertSignature(EnumerableMap.class, "countBy", Function.class);
    }

    // Static factories

    @Test
    void publicStaticMethodsOnEnumerableListAreExactlyTheFactories() {
        Set<String> publicStatic = Arrays.stream(EnumerableList.class.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> Modifier.isStatic(method.getModifiers()))
                .filter(method -> !method.isSynthetic())
                .map(Method::getName)
                .collect(Collectors.toCollection(TreeSet::new));

        assertEquals(STATIC_FACTORY_NAMES, publicStatic);
    }

    @Test
    void adoptIsDeclaredOnceOnEnumerableList() {
        assertEquals(1, declaredNamed(EnumerableList.class, "adopt").size());
    }

    @Test
    void adoptIsPublicAndStatic() {
        Method adopt = declaredWith("adopt", List.class);

        assertTrue(Modifier.isPublic(adopt.getModifiers()), "adopt is not public");
        assertTrue(Modifier.isStatic(adopt.getModifiers()), "adopt is not static");
    }

    @Test
    void adoptReturnsEnumerableList() {
        assertSignature(EnumerableList.class, "adopt", List.class);
    }

    @Test
    void wrapIsDeclaredOnceAsPublicStaticGenericFactoryReturningEnumerableList() {
        assertEquals(1, declaredNamed(EnumerableList.class, "wrap").size());

        Method wrap = declaredWith("wrap", Object.class);

        assertTrue(Modifier.isPublic(wrap.getModifiers()), "wrap is not public");
        assertTrue(Modifier.isStatic(wrap.getModifiers()), "wrap is not static");
        assertEquals(1, wrap.getTypeParameters().length, "wrap type parameter count");
        assertEquals(EnumerableList.class, wrap.getReturnType(), "wrap return type");
    }

    // Enumerable

    @Test
    void enumerableDeclaresNoneOfTheNewNames() {
        for (String name : NEW_NAMES) {
            assertTrue(declaredNamed(Enumerable.class, name).isEmpty(), name + " is declared on Enumerable");
        }
    }

    @Test
    void enumerableMapDeclaresNoneOfShuffledApplyWhenEmptyAndChunkBy() {
        for (String name : Arrays.asList("shuffled", "applyWhenEmpty", "chunkBy")) {
            assertTrue(declaredNamed(EnumerableMap.class, name).isEmpty(),
                    name + " is declared on EnumerableMap");
        }
    }

    @Test
    void enumerableDeclaresNoneOfTheNewKeyedNames() {
        for (String name : KEYED_NAMES_NEW_TO_ENUMERABLE) {
            assertTrue(declaredNamed(Enumerable.class, name).isEmpty(),
                    name + " is declared on Enumerable");
        }
    }

    @Test
    void enumerableMapDeclaresNoneOfTheWhereNames() {
        for (String name : WHERE_NAMES) {
            assertTrue(declaredNamed(EnumerableMap.class, name).isEmpty(),
                    name + " is declared on EnumerableMap");
        }
    }

    @Test
    void enumerableGroupByReturnsEnumerableMap() throws NoSuchMethodException {
        Method groupBy = Enumerable.class.getDeclaredMethod("groupBy", Function.class);

        assertEquals(EnumerableMap.class, groupBy.getReturnType());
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

    // Non-public classes

    @Test
    void adoptedEnumerableListClassIsNotPublic() throws ClassNotFoundException {
        Class<?> type = Class.forName(ADOPTED_CLASS_NAME);

        assertFalse(Modifier.isPublic(type.getModifiers()), "AdoptedEnumerableList is public");
    }

    @Test
    void copiedEnumerableListClassIsNotPublic() throws ClassNotFoundException {
        Class<?> type = Class.forName(COPIED_CLASS_NAME);

        assertFalse(Modifier.isPublic(type.getModifiers()), "CopiedEnumerableList is public");
    }
}
