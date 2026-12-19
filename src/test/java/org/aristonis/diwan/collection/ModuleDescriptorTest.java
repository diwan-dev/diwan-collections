// --- about start ---
// desc: Tests the module descriptor: exports, hidden internal package, required modules.
// outline: descriptorNamesTheCollectionModule, collectionPackageIsExportedUnqualified,
// collectionExportsExactlyFivePackagesToEveryone, internalPackageIsNotExported,
// noExportedPackageSitsUnderInternal, moduleRequiresExactlyJavaBaseAndContracts,
// contractsRequirementIsTransitive
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.lang.module.ModuleDescriptor;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Optional;
import java.util.Set;
import java.util.jar.JarFile;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;

class ModuleDescriptorTest {

    private static final String MODULE_NAME = "org.aristonis.diwan.collection";
    private static final String COLLECTION_PACKAGE = "org.aristonis.diwan.collection";
    private static final String EXCEPTION_PACKAGE = "org.aristonis.diwan.collection.exception";
    private static final String JSON_PACKAGE = "org.aristonis.diwan.collection.json";
    private static final String LIST_PACKAGE = "org.aristonis.diwan.collection.list";
    private static final String PATH_PACKAGE = "org.aristonis.diwan.collection.path";
    private static final String DESCRIPTOR_FILE = "module-info.class";
    private static final String JAVA_BASE_MODULE = "java.base";
    private static final String CONTRACTS_MODULE = "org.aristonis.diwan.contracts";
    private static final String INTERNAL_SEGMENT = ".internal";

    @Test
    void descriptorNamesTheCollectionModule() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        String name = descriptor.name();

        // Assert
        assertEquals(MODULE_NAME, name);
    }

    @Test
    void collectionPackageIsExportedUnqualified() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Optional<ModuleDescriptor.Exports> collection = descriptor.exports().stream()
                .filter(exports -> exports.source().equals(COLLECTION_PACKAGE))
                .findFirst();

        // Assert
        assertTrue(collection.isPresent());
        assertFalse(collection.get().isQualified());
    }

    @Test
    void collectionExportsExactlyFivePackagesToEveryone() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Set<ModuleDescriptor.Exports> exports = descriptor.exports();
        Set<String> sources = exports.stream()
                .map(ModuleDescriptor.Exports::source)
                .collect(Collectors.toSet());

        // Assert
        assertEquals(5, exports.size());
        assertEquals(Set.of(COLLECTION_PACKAGE, EXCEPTION_PACKAGE, JSON_PACKAGE, LIST_PACKAGE,
                PATH_PACKAGE), sources);
        assertTrue(exports.stream().noneMatch(ModuleDescriptor.Exports::isQualified));
    }

    @Test
    void internalPackageIsNotExported() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        boolean exportsInternal = descriptor.exports().stream()
                .anyMatch(exports -> exports.source().endsWith(".internal"));

        // Assert
        assertFalse(exportsInternal);
    }

    @Test
    void noExportedPackageSitsUnderInternal() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        boolean exportsUnderInternal = descriptor.exports().stream()
                .anyMatch(exports -> exports.source().contains(INTERNAL_SEGMENT));

        // Assert
        assertFalse(exportsUnderInternal);
    }

    @Test
    void moduleRequiresExactlyJavaBaseAndContracts() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Set<String> required = descriptor.requires().stream()
                .map(ModuleDescriptor.Requires::name)
                .collect(Collectors.toSet());

        // Assert
        assertEquals(Set.of(JAVA_BASE_MODULE, CONTRACTS_MODULE), required);
    }

    @Test
    void contractsRequirementIsTransitive() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Optional<ModuleDescriptor.Requires> contracts = descriptor.requires().stream()
                .filter(requires -> requires.name().equals(CONTRACTS_MODULE))
                .findFirst();

        // Assert
        assertTrue(contracts.isPresent());
        assertTrue(contracts.get().modifiers()
                .contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE));
    }

    private static ModuleDescriptor readOwnDescriptor() throws IOException, URISyntaxException {
        Path location = codeSourceLocation();
        if (Files.isDirectory(location)) {
            return readFromDirectory(location);
        }
        return readFromJar(location);
    }

    private static Path codeSourceLocation() throws URISyntaxException {
        CodeSource codeSource = Enumerable.class.getProtectionDomain().getCodeSource();
        if (codeSource == null) {
            throw new IllegalStateException("No code source for " + Enumerable.class.getName());
        }
        return Path.of(codeSource.getLocation().toURI());
    }

    private static ModuleDescriptor readFromDirectory(Path directory) throws IOException {
        try (InputStream in = Files.newInputStream(directory.resolve(DESCRIPTOR_FILE))) {
            return ModuleDescriptor.read(in);
        }
    }

    private static ModuleDescriptor readFromJar(Path jarPath) throws IOException {
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            ZipEntry entry = jar.getEntry(DESCRIPTOR_FILE);
            if (entry == null) {
                throw new IllegalStateException(DESCRIPTOR_FILE + " missing from " + jarPath);
            }
            try (InputStream in = jar.getInputStream(entry)) {
                return ModuleDescriptor.read(in);
            }
        }
    }
}
