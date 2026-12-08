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
    private static final String INTERNAL_PACKAGE = "org.aristonis.diwan.collection.internal";
    private static final String DATABASE_MODULE = "org.aristonis.diwan.database";
    private static final String ELOQUENT_MODULE = "org.aristonis.diwan.database.eloquent";
    private static final String DESCRIPTOR_FILE = "module-info.class";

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
    void internalPackageIsExportedOnlyToTheDatabaseModules() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Optional<ModuleDescriptor.Exports> internal = descriptor.exports().stream()
                .filter(exports -> exports.source().equals(INTERNAL_PACKAGE))
                .findFirst();

        // Assert
        assertTrue(internal.isPresent());
        assertTrue(internal.get().isQualified());
        assertEquals(Set.of(DATABASE_MODULE, ELOQUENT_MODULE), internal.get().targets());
    }

    @Test
    void onlyTheTwoPackagesAreExported() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Set<String> exported = descriptor.exports().stream()
                .map(ModuleDescriptor.Exports::source)
                .collect(Collectors.toSet());

        // Assert
        assertEquals(2, descriptor.exports().size());
        assertEquals(Set.of(COLLECTION_PACKAGE, INTERNAL_PACKAGE), exported);
    }

    @Test
    void moduleRequiresOnlyJavaBase() throws Exception {
        // Arrange
        ModuleDescriptor descriptor = readOwnDescriptor();

        // Act
        Set<String> required = descriptor.requires().stream()
                .map(ModuleDescriptor.Requires::name)
                .collect(Collectors.toSet());

        // Assert
        assertEquals(Set.of("java.base"), required);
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
