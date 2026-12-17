// --- about start ---
// desc: Tests that collection.json imports only the JDK and contracts and never names collection.
// outline: violations(lines), bodyReferences(lines), noJsonFileImportsOutsideJdkAndContracts,
// noJsonFileNamesACollectionType, qualifiedUseAndLinkAreReported,
// importOfACollectionTypeIsReported, staticImportOfACollectionTypeIsReported,
// jdkContractsAndJsonImportsPass
// --- about end ---
package org.aristonis.diwan.collection.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.aristonis.diwan.collection.SourceImports;
import org.junit.jupiter.api.Test;

class JsonPackageBoundaryTest {

    private static final Path JSON_SOURCES =
            Path.of("src/main/java/org/aristonis/diwan/collection/json");
    private static final String JSON_PACKAGE = "org.aristonis.diwan.collection.json";
    private static final String CONTRACTS_PACKAGE = "org.aristonis.diwan.contracts";
    private static final String COLLECTION_PREFIX = "org.aristonis.diwan.collection.";

    private static boolean isInside(String target, String packageName) {
        return target.equals(packageName) || target.startsWith(packageName + ".");
    }

    private static List<String> violations(List<String> lines) {
        return SourceImports.imports(lines).stream()
                .filter(target -> !target.startsWith("java."))
                .filter(target -> !isInside(target, CONTRACTS_PACKAGE))
                .filter(target -> !isInside(target, JSON_PACKAGE))
                .collect(Collectors.toList());
    }

    private static List<String> bodyReferences(List<String> lines) {
        return lines.stream()
                .filter(line -> line.contains(COLLECTION_PREFIX))
                .filter(line -> !line.contains(JSON_PACKAGE))
                .collect(Collectors.toList());
    }

    @Test
    void sourceFolderExistsAndHoldsJavaFiles() throws IOException {
        assertTrue(Files.isDirectory(JSON_SOURCES));
        assertFalse(SourceImports.javaFiles(JSON_SOURCES).isEmpty());
    }

    @Test
    void noJsonFileImportsOutsideJdkAndContracts() throws IOException {
        for (Path file : SourceImports.javaFiles(JSON_SOURCES)) {
            List<String> found = violations(Files.readAllLines(file));

            assertTrue(found.isEmpty(), file.getFileName() + " imports " + found);
        }
    }

    @Test
    void noJsonFileNamesACollectionType() throws IOException {
        for (Path file : SourceImports.javaFiles(JSON_SOURCES)) {
            List<String> found = bodyReferences(Files.readAllLines(file));

            assertTrue(found.isEmpty(), file.getFileName() + " names " + found);
        }
    }

    @Test
    void qualifiedUseAndLinkAreReported() {
        List<String> lines = List.of("package org.aristonis.diwan.collection.json;",
                "Object o = new org.aristonis.diwan.collection.EnumerableList<>();",
                " * {@link org.aristonis.diwan.collection.EnumerableList}",
                "import org.aristonis.diwan.collection.json.X;");

        List<String> found = bodyReferences(lines);

        assertEquals(List.of(lines.get(1), lines.get(2)), found);
    }

    @Test
    void importOfACollectionTypeIsReported() {
        List<String> lines = List.of("package x;",
                "import org.aristonis.diwan.collection.EnumerableList;");

        List<String> found = violations(lines);

        assertEquals(List.of("org.aristonis.diwan.collection.EnumerableList;"), found);
    }

    @Test
    void staticImportOfACollectionTypeIsReported() {
        List<String> lines = List.of(
                "import static org.aristonis.diwan.collection.Collections.of;");

        List<String> found = violations(lines);

        assertEquals(1, found.size());
    }

    @Test
    void jdkContractsAndJsonImportsPass() {
        List<String> lines = List.of("import java.util.List;",
                "import org.aristonis.diwan.contracts.support.Jsonable;",
                "import org.aristonis.diwan.collection.json.JsonWriter;");

        List<String> found = violations(lines);

        assertTrue(found.isEmpty());
    }
}
