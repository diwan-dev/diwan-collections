// --- about start ---
// desc: Tests that the collection sources import no Diwan package other than contracts.
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class CollectionPackageBoundaryTest {

    private static final Path COLLECTION_SOURCES = Path.of("src/main/java/org/aristonis/diwan/collection");
    private static final String OWN_PACKAGE = "org.aristonis.diwan.collection";
    private static final String CONTRACTS_PACKAGE = "org.aristonis.diwan.contracts";
    private static final String DIWAN_PREFIX = "org.aristonis.diwan.";
    private static final String IMPORT_PREFIX = "import ";

    private static List<Path> sources() throws IOException {
        try (Stream<Path> walk = Files.walk(COLLECTION_SOURCES)) {
            return walk.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList());
        }
    }

    private static boolean isForeignImport(String line) {
        String trimmed = line.trim();
        if (!trimmed.startsWith(IMPORT_PREFIX)) {
            return false;
        }
        String target = trimmed.replaceFirst("^import\\s+(static\\s+)?", "");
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
