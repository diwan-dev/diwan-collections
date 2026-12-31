// --- about start ---
// desc: Tests that the Javadoc of LazyEnumerable states the threading, closing and read rules.
// outline: classDoc, docOf(member), stepsStateTheirReadRule, zipStatesTheKotlinDifference, countStatesEndlessSource, terminals stop-and-close, endless warning, search position, sole count, OptionalLong members, fold terminals read-to-end, Kotlin shared names, null key skipped, coded errors, takeAndSkipWarnOfTheFullRead
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class LazyEnumerableJavadocTest {

    private static final Path SOURCE =
            Path.of("src/main/java/org/aristonis/diwan/collection/LazyEnumerable.java");
    private static final String READ_RULE = "Read rule:";
    private static final List<String> STEPS = List.of("filter", "reject", "map", "flatMap",
            "tapEach", "concat", "take", "takeLast", "skip", "takeWhile", "takeUntil", "skipWhile",
            "skipUntil", "zip", "zipAll", "chunk", "sliding", "chunkWhile", "chunkBy",
            "where", "whereNull",
            "whereNotNull", "whereIn", "whereNotIn", "whereBetween", "whereNotBetween",
            "whereInstanceOf");
    private static final List<String> TERMINALS = List.of("findFirst", "firstOrFail", "sole",
            "containsWhere", "every", "search");
    private static final List<String> FOLDS = List.of("sum", "sumDouble", "sumDecimal", "avg",
            "min", "max", "reduce", "implode", "join");

    private static String source() throws IOException {
        return Files.readString(SOURCE);
    }

    private static String classDoc() throws IOException {
        String text = source();
        int end = text.indexOf("public interface LazyEnumerable");
        return flatten(text.substring(text.lastIndexOf("/**", end), end));
    }

    private static String flatten(String javadoc) {
        return javadoc.replaceAll("\\s*\\n\\s*\\*\\s?", " ").replaceAll("\\s+", " ");
    }

    private static String docOf(String member) throws IOException {
        Pattern declaration = Pattern.compile(
                "/\\*\\*(?:(?!\\*/).)*?\\*/\\s*(?:@Override\\s*)?(?:default |static )?"
                        + "(?:<[^>]+>\\s*)?[\\w<>?, ]+ " + member + "\\(", Pattern.DOTALL);
        Matcher matcher = declaration.matcher(source());
        String found = null;
        while (matcher.find()) {
            String block = matcher.group();
            found = flatten(block.substring(block.lastIndexOf("/**")));
        }
        assertTrue(found != null, "no Javadoc found for " + member);
        return found;
    }

    @Test
    void classDocStatesNotThreadSafe() throws IOException {
        assertTrue(classDoc().contains("not thread safe"));
    }

    @Test
    void classDocStatesReIterationAndClosingRules() throws IOException {
        String doc = classDoc();

        assertTrue(doc.contains("as re-iterable as its source"));
        assertTrue(doc.contains("closes it once"));
        assertTrue(doc.contains("keepOpen()"));
        assertTrue(doc.contains("Only the source of the chain itself is closed"));
        assertTrue(doc.contains("reaches the caller after the close"));
        assertTrue(doc.contains("live view"));
        assertTrue(doc.contains("Catch-and-continue is not supported"));
    }

    @Test
    void classDocStatesStreamNegativeCountsAndCallLevels() throws IOException {
        String doc = classDoc();

        assertTrue(doc.contains("is not closed does not close the source"));
        assertTrue(doc.contains("reads the whole source before"));
        assertTrue(doc.contains("adds one call level"));
        assertTrue(doc.contains("twenty-one abstract members"));
    }

    @Test
    void zipStatesTheKotlinMatchAndTheCloseableWarning() throws IOException {
        String doc = docOf("zip");

        assertTrue(doc.contains("Kotlin"));
        assertTrue(doc.contains("stops at the shorter"));
        assertTrue(doc.contains("do not zip two passes of one closeable source"));
    }

    @Test
    void zipAllStatesThatTheShorterSidePadsWithNull() throws IOException {
        assertTrue(docOf("zipAll").contains("pads with null"));
    }

    @Test
    void countStatesThatAnEndlessSourceNeverEnds() throws IOException {
        assertTrue(docOf("count").contains("never ends"));
    }

    @Test
    void everyStepKeepOpenAndEagerStatesItsReadRule() throws IOException {
        for (String member : STEPS) {
            assertTrue(docOf(member).contains(READ_RULE), member + " has no read rule");
        }
        assertTrue(docOf("keepOpen").contains(READ_RULE));
        assertTrue(docOf("eager").contains(READ_RULE));
    }

    @Test
    void everyEarlyStopTerminalStatesWhenItStopsAndClosesTheSource() throws IOException {
        for (String member : TERMINALS) {
            String doc = docOf(member);

            assertTrue(doc.contains("closes the source once"), member);
            assertTrue(doc.contains("stops at the") || doc.contains("pulls at most one"), member);
        }
    }

    @Test
    void everyFoldTerminalStatesTheReadToTheEndTheCloseAndTheEndlessWarning()
            throws IOException {
        for (String member : FOLDS) {
            String doc = docOf(member);

            assertTrue(doc.contains("reads the view to the end in one pass"), member);
            assertTrue(doc.contains("closes the source once"), member);
            assertTrue(doc.contains("endless source never returns"), member);
            assertTrue(doc.contains("the rest is read first and the failure surfaces"), member);
        }
    }

    @Test
    void sumMinMaxAndReduceStateTheSharedKotlinName() throws IOException {
        for (String member : List.of("sum", "min", "max", "reduce")) {
            assertTrue(docOf(member).contains("Kotlin"), member);
        }
        assertTrue(docOf("reduce").contains("Kotlin's {@code fold}"));
    }

    @Test
    void minAndMaxStateThatANullKeyIsSkipped() throws IOException {
        for (String member : List.of("min", "max")) {
            assertTrue(docOf(member).contains("A {@code null} key is skipped"), member);
        }
    }

    @Test
    void sumAndSumDecimalStateTheirCodedErrors() throws IOException {
        assertTrue(docOf("sum").contains("SUM_OVERFLOW"));
        assertTrue(docOf("sumDecimal").contains("NULL_CALLBACK_RESULT"));
        assertTrue(docOf("sumDecimal").contains("SCALE_TOO_SMALL"));
    }

    @Test
    void terminalsThatNeedTheEndWarnOfAnEndlessSource() throws IOException {
        for (String member : List.of("findFirst", "containsWhere", "every", "search")) {
            assertTrue(docOf(member).contains("endless source never returns"), member);
        }
    }

    @Test
    void searchStatesThePositionInTheViewAndAnOptionalLong() throws IOException {
        String doc = docOf("search");

        assertTrue(doc.contains("position in the view"));
        assertTrue(doc.contains("OptionalLong"));
    }

    @Test
    void soleStatesTheCountIsTheNumberFoundBeforeTheSearchStopped() throws IOException {
        assertTrue(docOf("sole").contains("the number found before the search stopped"));
    }

    @Test
    void javadocAndCodeUseOnlyTheApi24MembersOfOptionalLong() throws IOException {
        String text = source();

        assertTrue(!text.contains("orElseThrow()"));
        assertTrue(!Pattern.compile("[sS]earch\\([^;]*\\)\\.isEmpty\\(\\)").matcher(text).find());
        assertTrue(docOf("search").contains("getAsLong()"));
    }

    @Test
    void takeLastWarnsOfTheFullRead() throws IOException {
        String doc = docOf("takeLast");

        assertTrue(doc.contains("reads the whole source"));
        assertTrue(doc.contains("endless source never returns"));
    }
}
