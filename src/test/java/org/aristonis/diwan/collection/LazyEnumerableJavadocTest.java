// --- about start ---
// desc: Tests that the Javadoc of LazyEnumerable states the threading, closing and read rules.
// outline: classDoc, docOf(member), stepsStateTheirReadRule, takeAndSkipWarnOfTheFullRead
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
            "tapEach", "concat", "take", "skip", "takeWhile", "takeUntil", "skipWhile",
            "skipUntil");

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
        assertTrue(doc.contains("fourteen abstract members"));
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
    void takeAndSkipWarnOfTheFullReadForNegativeCounts() throws IOException {
        for (String member : List.of("take", "skip")) {
            String doc = docOf(member);

            assertTrue(doc.contains("negative count reads the whole source"), member);
            assertTrue(doc.contains("endless source never returns"), member);
        }
    }
}
