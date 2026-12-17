// --- about start ---
// desc: Public test helper that lists Java source files under a folder and reads their import
//   targets.
// outline: javaFiles(root), imports(lines)
// --- about end ---
package org.aristonis.diwan.collection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class SourceImports {

    private static final String IMPORT_PREFIX = "import ";
    private static final String IMPORT_HEAD = "^import\\s+(static\\s+)?";

    private SourceImports() {
    }

    public static List<Path> javaFiles(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(path -> path.toString().endsWith(".java"))
                    .collect(Collectors.toList());
        }
    }

    public static List<String> imports(List<String> lines) {
        return lines.stream()
                .map(String::trim)
                .filter(line -> line.startsWith(IMPORT_PREFIX))
                .map(line -> line.replaceFirst(IMPORT_HEAD, ""))
                .collect(Collectors.toList());
    }
}
