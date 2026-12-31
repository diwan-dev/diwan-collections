// --- about start ---
// desc: Tests that a second call on one lazy view re-reads the source: a one-shot source fails on the first pull of the second call and nothing is replayed; a closeable source closes once per pass.
// outline: Case table, steps and terminals over a one-shot source, steps and terminals over a close-counting source, zip with a one-shot other, table has one row per declaration
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.aristonis.diwan.collection.LazyFixtures.CloseCountingSource;
import org.aristonis.diwan.collection.LazyFixtures.OneShotSource;
import org.junit.jupiter.api.Test;

class LazyEnumerableSecondCallTest {

    private static final List<Integer> ITEMS = List.of(1, 2, 3, 4);
    private static final List<String> LETTERS = List.of("a", "b", "c", "d");
    private static final Set<String> TERMINAL_NAMES = Set.of("firstOrFail", "sole",
            "containsWhere", "every", "search", "sum", "sumDouble", "sumDecimal", "avg", "min",
            "max", "reduce", "implode", "join");
    private static final int DECLARED_TERMINALS = 19;

    /** One member under test: a name for messages, the call, and its expected result. */
    private record Case(String name, Function<LazyEnumerable<Integer>, Object> call,
            Object expected) {
    }

    private static final List<Case> STEPS = List.of(
            new Case("zip", v -> v.zip(LETTERS, (n, s) -> n + s).toList(),
                    List.of("1a", "2b", "3c", "4d")),
            new Case("zipAll", v -> v.zipAll(LETTERS, (n, s) -> n + s).toList(),
                    List.of("1a", "2b", "3c", "4d")),
            new Case("chunk", v -> v.chunk(3).toList(),
                    List.of(List.of(1, 2, 3), List.of(4))),
            new Case("sliding(size)", v -> v.sliding(2).toList(),
                    List.of(List.of(1, 2), List.of(2, 3), List.of(3, 4))),
            new Case("sliding(size, step)", v -> v.sliding(2, 2).toList(),
                    List.of(List.of(1, 2), List.of(3, 4))),
            new Case("chunkWhile", v -> v.chunkWhile((x, run) -> x != 3).toList(),
                    List.of(List.of(1, 2), List.of(3, 4))),
            new Case("chunkBy", v -> v.chunkBy(x -> x <= 2).toList(),
                    List.of(List.of(1, 2), List.of(3, 4))));

    private static final List<Case> TERMINALS = List.of(
            new Case("findFirst(test)", v -> v.findFirst(x -> x > 2), Optional.of(3)),
            new Case("firstOrFail()", v -> v.firstOrFail(), 1),
            new Case("firstOrFail(test)", v -> v.firstOrFail(x -> x > 2), 3),
            new Case("sole()", v -> v.filter(x -> x == 3).sole(), 3),
            new Case("sole(test)", v -> v.sole(x -> x == 4), 4),
            new Case("containsWhere", v -> v.containsWhere(x -> x > 3), true),
            new Case("every", v -> v.every(x -> x > 0), true),
            new Case("search", v -> v.search(x -> x == 3), OptionalLong.of(2)),
            new Case("sum", v -> v.sum(x -> x), 10L),
            new Case("sumDouble", v -> v.sumDouble(x -> x), 10.0),
            new Case("sumDecimal(value, scale)",
                    v -> v.sumDecimal(x -> BigDecimal.valueOf(x * 25L, 2), 2),
                    new BigDecimal("2.50")),
            new Case("sumDecimal(value, scale, mode)",
                    v -> v.sumDecimal(x -> BigDecimal.valueOf(x * 25L, 2), 0,
                            RoundingMode.HALF_UP),
                    new BigDecimal("3")),
            new Case("avg", v -> v.avg(x -> x), OptionalDouble.of(2.5)),
            new Case("min", v -> v.min(x -> x), Optional.of(1)),
            new Case("max", v -> v.max(x -> x), Optional.of(4)),
            new Case("reduce", v -> v.reduce(0, (sum, x) -> sum + x), 10),
            new Case("implode(glue)", v -> v.implode("-"), "1-2-3-4"),
            new Case("implode(text, glue)", v -> v.implode(x -> "n" + x, ","),
                    "n1,n2,n3,n4"),
            new Case("join", v -> v.join(", ", " and "), "1, 2, 3 and 4"));

    private static List<Case> allCases() {
        List<Case> all = new ArrayList<>(STEPS);
        all.addAll(TERMINALS);
        return all;
    }

    @Test
    void secondCallOnOneShotSourceThrowsOnFirstPullAndReplaysNothing() {
        for (Case c : allCases()) {
            OneShotSource<Integer> source = new OneShotSource<>(ITEMS);
            AtomicInteger pulled = new AtomicInteger();
            LazyEnumerable<Integer> view =
                    LazyEnumerable.from(source).tapEach(x -> pulled.incrementAndGet());

            Object first = c.call().apply(view);
            int pulledAfterFirst = pulled.get();
            IllegalStateException failure = assertThrows(IllegalStateException.class,
                    () -> c.call().apply(view), c.name());

            assertEquals(c.expected(), first, c.name() + " first call");
            assertEquals("one-shot source was already read", failure.getMessage(), c.name());
            assertEquals(pulledAfterFirst, pulled.get(), c.name() + " replayed items");
        }
    }

    @Test
    void secondCallOnCloseCountingSourceClosesOncePerPassAndGivesEqualResults() {
        for (Case c : allCases()) {
            CloseCountingSource<Integer> source = new CloseCountingSource<>(ITEMS);
            LazyEnumerable<Integer> view = LazyEnumerable.from(source);

            Object first = c.call().apply(view);
            assertEquals(1, source.closeCount(), c.name() + " closes after the first pass");
            Object second = c.call().apply(view);

            assertEquals(c.expected(), first, c.name() + " first call");
            assertEquals(c.expected(), second, c.name() + " second call");
            assertEquals(2, source.closeCount(), c.name() + " closes in total");
        }
    }

    @Test
    void zipOtherThatIsOneShotWorksOncePerViewAndFailsOnTheSecondPass() {
        OneShotSource<String> other = new OneShotSource<>(LETTERS);
        LazyEnumerable<String> view = LazyEnumerable.from(ITEMS).zip(other, (n, s) -> n + s);

        List<String> first = view.toList();
        IllegalStateException failure =
                assertThrows(IllegalStateException.class, view::toList);

        assertEquals(List.of("1a", "2b", "3c", "4d"), first);
        assertEquals("one-shot source was already read", failure.getMessage());
    }

    @Test
    void tableHasOneRowPerNewStepAndTerminalDeclaration() {
        int declared = 0;
        for (Method method : LazyEnumerable.class.getDeclaredMethods()) {
            boolean isFindFirstWithTest =
                    method.getName().equals("findFirst") && method.getParameterCount() == 1;
            if (isFindFirstWithTest || TERMINAL_NAMES.contains(method.getName())) {
                declared++;
            }
        }

        assertEquals(DECLARED_TERMINALS, declared, "terminal declarations in LazyEnumerable");
        assertEquals(DECLARED_TERMINALS, TERMINALS.size(), "terminal rows in the table");
        assertEquals(7, STEPS.size(), "step rows in the table");
    }
}
