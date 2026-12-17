// --- about start ---
// desc: Tests that the collection sources import no Diwan package other than contracts.
// outline: sources(), isForeignImport(line)
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class CollectionPackageBoundaryTest {

    private static final Path COLLECTION_SOURCES = Path.of("src/main/java/org/aristonis/diwan/collection");
    private static final String OWN_PACKAGE = "org.aristonis.diwan.collection";
    private static final String CONTRACTS_PACKAGE = "org.aristonis.diwan.contracts";
    private static final String DIWAN_PREFIX = "org.aristonis.diwan.";

    private static List<Path> sources() throws IOException {
        return SourceImports.javaFiles(COLLECTION_SOURCES);
    }

    private static boolean isForeignImport(String line) {
        List<String> targets = SourceImports.imports(List.of(line));
        if (targets.isEmpty()) {
            return false;
        }
        String target = targets.get(0);
        boolean isDiwan = target.startsWith(DIWAN_PREFIX);
        boolean isOwn = target.equals(OWN_PACKAGE) || target.startsWith(OWN_PACKAGE + ".");
        boolean isContracts = target.equals(CONTRACTS_PACKAGE)
                || target.startsWith(CONTRACTS_PACKAGE + ".");
        return isDiwan && !isOwn && !isContracts;
    }

    @Test
    void sourceFolderExistsAndHoldsJavaFiles() throws IOException {
        assertTrue(Files.isDirectory(COLLECTION_SOURCES));
        assertFalse(sources().isEmpty());
    }

    @Test
    void noFileImportsTheDatabasePackage() throws IOException {
        for (Path file : sources()) {
            boolean hasImport = Files.readAllLines(file).stream()
                    .anyMatch(line -> line.trim().startsWith("import org.aristonis.diwan.database"));

            assertFalse(hasImport, file.getFileName() + " imports the database package");
        }
    }

    @Test
    void noFileUsesAFullyQualifiedDatabaseReference() throws IOException {
        for (Path file : sources()) {
            String content = Files.readString(file);

            assertFalse(content.contains("org.aristonis.diwan.database."),
                    file.getFileName() + " references the database package");
        }
    }

    @Test
    void noFileImportsAnyOtherDiwanPackage() throws IOException {
        for (Path file : sources()) {
            for (String line : Files.readAllLines(file)) {
                assertFalse(isForeignImport(line), file.getFileName() + " imports " + line.trim());
            }
        }
    }

    @Test
    void contractsImportIsAcceptedByForeignImportCheck() {
        String line = "import org.aristonis.diwan.contracts.error.DiwanException;";

        boolean isForeign = isForeignImport(line);

        assertFalse(isForeign);
    }

    @Test
    void databaseRowImportIsRejectedByForeignImportCheck() {
        String line = "import org.aristonis.diwan.database.Row;";

        boolean isForeign = isForeignImport(line);

        assertTrue(isForeign);
    }
}
