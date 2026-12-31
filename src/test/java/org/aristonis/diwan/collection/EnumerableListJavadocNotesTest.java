// --- about start ---
// desc: Tests that the EnumerableList Javadoc states the sole count and that zip stops like Kotlin.
// outline: sole count notes, zip Kotlin note
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class EnumerableListJavadocNotesTest {

    private static final Path SOURCE =
            Path.of("src/main/java/org/aristonis/diwan/collection/EnumerableList.java");
    private static final String COUNT_NOTE =
            "the number found before the search stopped";

    private static String source() throws IOException {
        return Files.readString(SOURCE);
    }

    private static String flatten(String javadoc) {
        return javadoc.replaceAll("\\s*\\n\\s*\\*\\s?", " ").replaceAll("\\s+", " ");
    }

    private static String docOf(String declaration) throws IOException {
        Pattern pattern = Pattern.compile(
                "/\\*\\*(?:(?!\\*/).)*?\\*/\\s*(?:@Override\\s*)?(?:default |static )?"
                        + "(?:<[^>]+>\\s*)?[\\w<>?, ]+ " + declaration, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(source());
        String found = null;
        while (matcher.find()) {
            String block = matcher.group();
            found = flatten(block.substring(block.lastIndexOf("/**")));
        }
        assertTrue(found != null, "no Javadoc found for " + declaration);
        return found;
    }

    @Test
    void soleWithoutArgumentStatesCount() throws IOException {
        assertTrue(docOf("sole\\(\\)").contains(COUNT_NOTE));
    }

    @Test
    void soleWithPredicateStatesCount() throws IOException {
        assertTrue(docOf("sole\\(Predicate<").contains(COUNT_NOTE));
    }

    @Test
    void zipSaysItStopsAtTheShorterSideLikeKotlin() throws IOException {
        String doc = docOf("zip\\(");

        assertTrue(doc.contains("stops at the shorter side"));
        assertTrue(doc.contains("like Kotlin's own"));
    }
}
