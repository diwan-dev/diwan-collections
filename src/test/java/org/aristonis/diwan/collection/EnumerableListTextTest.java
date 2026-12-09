// --- about start ---
// desc: Tests implode and join.
// --- about end ---
package org.aristonis.diwan.collection;

import static java.util.Arrays.asList;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class EnumerableListTextTest {

    private record Person(int id, String name) {
    }

    private static EnumerableList<String> strings(String... items) {
        return EnumerableList.of(asList(items));
    }

    // implode(glue)

    @Test
    void implodeWithEmptyGlueJoinsElementsDirectly() {
        EnumerableList<String> list = strings("taylor", "dayle");

        assertEquals("taylordayle", list.implode(""));
    }

    @Test
    void implodeWithCommaGlueSeparatesElements() {
        EnumerableList<String> list = strings("taylor", "dayle");

        assertEquals("taylor,dayle", list.implode(","));
    }

    @Test
    void implodeOnEmptyListReturnsEmptyString() {
        EnumerableList<String> list = strings();

        assertEquals("", list.implode(","));
    }

    @Test
    void implodeOnSingleElementWritesNoGlue() {
        EnumerableList<String> list = strings("taylor");

        assertEquals("taylor", list.implode(","));
    }

    @Test
    void implodeWritesNonTextElementsWithTheirTextForm() {
        EnumerableList<Integer> list = EnumerableList.make(1, 2, 3);

        assertEquals("1-2-3", list.implode("-"));
    }

    @Test
    void implodeWritesNullElementAsNullText() {
        EnumerableList<String> list = strings("a", null, "b");

        assertEquals("a,null,b", list.implode(","));
    }

    @Test
    void implodeAcceptsAStringBuilderGlue() {
        EnumerableList<String> list = strings("a", "b");

        assertEquals("a;b", list.implode(new StringBuilder(";")));
    }

    @Test
    void implodeWithNullGlueThrowsNamingGlue() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.implode(null));

        assertEquals("glue", e.getMessage());
    }

    // implode(text, glue)

    @Test
    void implodeWithMapperJoinsMappedText() {
        EnumerableList<Person> list = EnumerableList.make(new Person(1, "taylor"), new Person(2, "dayle"));

        assertEquals("taylor-1,dayle-2", list.implode(r -> r.name() + "-" + r.id(), ","));
    }

    @Test
    void implodeWithMapperWritesNullResultAsNullText() {
        EnumerableList<Person> list = EnumerableList.make(new Person(1, "taylor"), new Person(2, "dayle"));

        assertEquals("null,dayle", list.implode(r -> r.id() == 1 ? null : r.name(), ","));
    }

    @Test
    void implodeWithMapperOnSingleElementWritesNoGlue() {
        EnumerableList<Person> list = EnumerableList.make(new Person(1, "taylor"));

        assertEquals("taylor-1", list.implode(r -> r.name() + "-" + r.id(), ","));
    }

    @Test
    void implodeWithMapperOnEmptyListReturnsEmptyString() {
        EnumerableList<Person> list = EnumerableList.of(asList());

        assertEquals("", list.implode(r -> r.name(), ","));
    }

    @Test
    void implodeWithNullMapperThrowsNamingText() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.implode(null, ","));

        assertEquals("text", e.getMessage());
    }

    @Test
    void implodeWithMapperAndNullGlueThrowsNamingGlue() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.implode(s -> s, null));

        assertEquals("glue", e.getMessage());
    }

    @Test
    void implodeWithNullMapperAndNullGlueThrowsNamingTextFirst() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.implode(null, null));

        assertEquals("text", e.getMessage());
    }

    // join(glue, finalGlue)

    @Test
    void joinOnEmptyListReturnsEmptyString() {
        EnumerableList<String> list = strings();

        assertEquals("", list.join(", ", " and "));
    }

    @Test
    void joinOnSingleElementReturnsItWithoutGlue() {
        EnumerableList<String> list = strings("a");

        assertEquals("a", list.join(", ", " and "));
    }

    @Test
    void joinOnTwoElementsUsesTheFinalGlue() {
        EnumerableList<String> list = strings("a", "b");

        assertEquals("a and b", list.join(", ", " and "));
    }

    @Test
    void joinOnThreeElementsUsesGlueThenFinalGlue() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals("a, b and c", list.join(", ", " and "));
    }

    @Test
    void joinOnFourElementsUsesTheFinalGlueOnlyBeforeTheLast() {
        EnumerableList<String> list = strings("a", "b", "c", "d");

        assertEquals("a, b, c and d", list.join(", ", " and "));
    }

    @Test
    void joinWithEmptyFinalGlueUsesItLiterallyOnThreeElements() {
        EnumerableList<String> list = strings("a", "b", "c");

        assertEquals("a, bc", list.join(", ", ""));
    }

    @Test
    void joinWithEmptyFinalGlueUsesItLiterallyOnTwoElements() {
        EnumerableList<String> list = strings("a", "b");

        assertEquals("ab", list.join(", ", ""));
    }

    @Test
    void joinWritesNullElementAsNullText() {
        EnumerableList<String> list = strings("a", null, "c");

        assertEquals("a, null and c", list.join(", ", " and "));
    }

    @Test
    void joinWithNullGlueThrowsNamingGlue() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.join(null, " and "));

        assertEquals("glue", e.getMessage());
    }

    @Test
    void joinWithNullFinalGlueThrowsNamingFinalGlue() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.join(", ", null));

        assertEquals("finalGlue", e.getMessage());
    }

    @Test
    void joinWithBothGluesNullThrowsNamingGlueFirst() {
        EnumerableList<String> list = strings("a", "b");

        NullPointerException e = assertThrows(NullPointerException.class, () -> list.join(null, null));

        assertEquals("glue", e.getMessage());
    }
}
