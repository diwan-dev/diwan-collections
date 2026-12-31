// --- about start ---
// desc: Pins the names LazyEnumerable does not have, the long and API 24 optional result types, and the absence of isEmpty and orElseThrow on search and avg results in main sources.
// outline: noFirstMemberOnAnyEnumerableType, lazyEnumerableDeclaresNoContainsOfObject, zipTakesOneOtherAndACombiner, chunkByTakesOneKeyFunction, lazyEnumerableHasNoStatisticsOrPagingNames, resultTypesAreWide, noMemberReturnsAnIntAndIntParametersBelongToKnownMethods, mainSourcesCallNoIsEmptyOrOrElseThrowOnSearchOrAvgResults
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LazyEnumerableNamesPinTest {

    private static final List<String> ABSENT_NAMES = List.of("first", "median", "mode",
            "percentage", "nth", "pad", "split", "splitIn", "shuffled", "applyWhenEmpty");

    private static final Set<String> INT_PARAMETER_METHODS = Set.of("range", "times", "take",
            "takeLast", "skip", "chunk", "sliding", "sumDecimal");

    private static final Pattern WRONG_OPTIONAL_CALL = Pattern.compile(
            "\\b(?:search|avg)\\(.{0,120}?\\)\\s*\\.(?:isEmpty|orElseThrow)\\(\\)");

    private static final Path MAIN_SOURCES = Path.of("src/main/java");

    private static List<Method> methods(Class<?> type) {
        return Arrays.stream(type.getMethods())
                .filter(method -> !method.isSynthetic() && !method.isBridge())
                .collect(Collectors.toList());
    }

    private static Method single(String name) {
        List<Method> found = methods(LazyEnumerable.class).stream()
                .filter(method -> method.getName().equals(name))
                .collect(Collectors.toList());
        assertEquals(1, found.size(), name + " must have exactly one overload");
        return found.get(0);
    }

    @Test
    void noFirstMemberOnAnyEnumerableType() {
        for (Class<?> type : List.of(LazyEnumerable.class, Enumerable.class,
                EnumerableList.class)) {
            assertTrue(methods(type).stream().noneMatch(m -> m.getName().equals("first")),
                    type.getSimpleName() + " must not have first");
        }
    }

    @Test
    void lazyEnumerableDeclaresNoContainsOfObject() {
        boolean found = methods(LazyEnumerable.class).stream()
                .anyMatch(m -> m.getName().equals("contains")
                        && m.getParameterCount() == 1
                        && m.getParameterTypes()[0] == Object.class);
        assertTrue(!found, "LazyEnumerable must not have contains(Object)");
    }

    @Test
    void zipTakesOneOtherAndACombiner() {
        Method zip = single("zip");

        assertEquals(2, zip.getParameterCount());
        assertEquals(Iterable.class, zip.getParameterTypes()[0]);
        assertEquals(BiFunction.class, zip.getParameterTypes()[1]);
        assertTrue(!zip.isVarArgs(), "zip must not be variadic");
    }

    @Test
    void zipAllTakesOneOtherAndACombiner() {
        Method zipAll = single("zipAll");

        assertEquals(2, zipAll.getParameterCount());
        assertEquals(Iterable.class, zipAll.getParameterTypes()[0]);
        assertEquals(BiFunction.class, zipAll.getParameterTypes()[1]);
        assertTrue(!zipAll.isVarArgs(), "zipAll must not be variadic");
    }

    @Test
    void chunkByTakesOneKeyFunction() {
        Method chunkBy = single("chunkBy");

        assertEquals(1, chunkBy.getParameterCount());
        assertEquals(Function.class, chunkBy.getParameterTypes()[0]);
        assertEquals(LazyEnumerable.class, chunkBy.getReturnType());
    }

    @Test
    void lazyEnumerableHasNoStatisticsOrPagingNames() {
        List<String> present = methods(LazyEnumerable.class).stream()
                .map(Method::getName)
                .filter(ABSENT_NAMES::contains)
                .distinct()
                .collect(Collectors.toList());

        assertTrue(present.isEmpty(), () -> "names that must not exist: " + present);
    }

    @Test
    void resultTypesAreWide() {
        assertEquals(OptionalLong.class, single("search").getReturnType());
        assertEquals(OptionalDouble.class, single("avg").getReturnType());
        assertEquals(long.class, single("sum").getReturnType());
        assertEquals(long.class, single("count").getReturnType());
    }

    @Test
    void noMemberReturnsAnIntAndIntParametersBelongToKnownMethods() {
        List<String> bad = new ArrayList<>();
        for (Method method : methods(LazyEnumerable.class)) {
            Class<?> returned = method.getReturnType();
            if (returned == int.class || returned == Integer.class) {
                bad.add(method.getName() + " returns " + returned.getSimpleName());
            }
            boolean hasInt = Arrays.asList(method.getParameterTypes()).contains(int.class);
            if (hasInt && !INT_PARAMETER_METHODS.contains(method.getName())) {
                bad.add(method.getName() + " takes an int");
            }
        }

        assertTrue(bad.isEmpty(), () -> "int counters found: " + bad);
    }

    @Test
    void mainSourcesCallNoIsEmptyOrOrElseThrowOnSearchOrAvgResults() throws IOException {
        List<String> hits = new ArrayList<>();
        try (Stream<Path> files = Files.walk(MAIN_SOURCES)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java"))
                    .collect(Collectors.toList())) {
                collectHits(file, hits);
            }
        }

        assertTrue(hits.isEmpty(), () -> "unsupported optional calls: " + hits);
    }

    private static void collectHits(Path file, List<String> hits) {
        try {
            List<String> lines = Files.readAllLines(file);
            for (int i = 0; i < lines.size(); i++) {
                if (WRONG_OPTIONAL_CALL.matcher(lines.get(i)).find()) {
                    hits.add(file.getFileName() + ":" + (i + 1));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
