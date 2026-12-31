// --- about start ---
// desc: Guard for the package layout: allowed package edges, no cycle, ListBridge fence, folders.
// outline: packageOf(file), targetPackage(afterPrefix), isCommentLine(trimmed),
// stripLineComment(line), referencesIn(lines), edges(), hasCycle(graph), folders(base),
// subfolderNames(base), everyEdgeIsAllowed, withoutTheRootThereIsNoCycle,
// onlyRootInternalAndPathUseListBridge, everyPackageFolderHasPackageInfo,
// testFoldersMirrorMainFolders, noFolderHoldsMoreThan25JavaFiles,
// walkFindsAllSixPackagesAndEnoughFiles, knownEdgesArePresent,
// detectorReadsImportsAndQualifiedNamesButNotComments, cycleFinderFindsACycleAndAcceptsAChain
// --- about end ---
package org.aristonis.diwan.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PackageLayoutGuardTest {

    private static final Path MAIN =
            Path.of("src/main/java/org/aristonis/diwan/collection");
    private static final Path TEST =
            Path.of("src/test/java/org/aristonis/diwan/collection");
    private static final String PREFIX = "org.aristonis.diwan.collection.";
    private static final Pattern QUALIFIED =
            Pattern.compile("org\\.aristonis\\.diwan\\.collection\\.[A-Za-z0-9_.*]+");
    private static final String ROOT = "root";
    private static final int MAX_FILES_PER_FOLDER = 25;
    private static final int MIN_MAIN_FILES = 48;
    private static final Set<String> PACKAGES =
            Set.of(ROOT, "exception", "internal", "json", "list", "path");
    private static final Set<String> LIST_BRIDGE_USERS = Set.of(ROOT, "internal", "path");

    /** Allowed edges: from package to the packages it may use. */
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            ROOT, Set.of("exception", "internal", "list"),
            "exception", Set.of(ROOT),
            "list", Set.of(ROOT),
            "internal", Set.of(ROOT, "exception", "list", "json"),
            "path", Set.of(ROOT, "exception", "internal", "list"),
            "json", Set.of());

    /**
     * The root test folder mirrors the three root types (Enumerable, EnumerableList,
     * EnumerableMap) and their behaviour files; splitting it by feature would break the
     * one-to-one mirror of main and test folders. The 25-file count is a review trigger, not a
     * cap.
     */
    private static final Path MIRROR_EXEMPT_FOLDER = TEST;

    private static String packageOf(Path file) {
        Path relative = MAIN.relativize(file);
        return relative.getNameCount() == 1 ? ROOT : relative.getName(0).toString();
    }

    private static String targetPackage(String afterPrefix) {
        if (!Character.isLowerCase(afterPrefix.charAt(0))) {
            return ROOT;
        }
        int dot = afterPrefix.indexOf('.');
        return dot < 0 ? afterPrefix : afterPrefix.substring(0, dot);
    }

    private static boolean isCommentLine(String trimmed) {
        return trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*");
    }

    private static String stripLineComment(String line) {
        int slashes = line.indexOf("//");
        return slashes < 0 ? line : line.substring(0, slashes);
    }

    /** Names after the collection prefix, from import lines and qualified names in code. */
    private static List<String> referencesIn(List<String> lines) {
        List<String> found = new ArrayList<>();
        for (String target : SourceImports.imports(lines)) {
            if (target.startsWith(PREFIX)) {
                found.add(target.substring(PREFIX.length()).replace(";", ""));
            }
        }
        for (String line : lines) {
            String trimmed = line.trim();
            if (isCommentLine(trimmed) || trimmed.startsWith("import ")
                    || trimmed.startsWith("package ")) {
                continue;
            }
            Matcher matcher = QUALIFIED.matcher(stripLineComment(trimmed));
            while (matcher.find()) {
                found.add(matcher.group().substring(PREFIX.length()));
            }
        }
        return found;
    }

    /** Edge set as from-package to (to-package to the first file that uses it). */
    private static Map<String, Map<String, Path>> edges() throws IOException {
        Map<String, Map<String, Path>> edges = new TreeMap<>();
        for (Path file : SourceImports.javaFiles(MAIN)) {
            String from = packageOf(file);
            for (String reference : referencesIn(Files.readAllLines(file))) {
                String to = targetPackage(reference);
                if (!to.equals(from)) {
                    edges.computeIfAbsent(from, key -> new TreeMap<>()).putIfAbsent(to, file);
                }
            }
        }
        return edges;
    }

    private static boolean hasCycle(Map<String, Set<String>> graph) {
        Set<String> done = new HashSet<>();
        for (String start : graph.keySet()) {
            if (visit(start, graph, new HashSet<>(), done)) {
                return true;
            }
        }
        return false;
    }

    private static boolean visit(String node, Map<String, Set<String>> graph,
            Set<String> path, Set<String> done) {
        if (path.contains(node)) {
            return true;
        }
        if (!done.add(node)) {
            return false;
        }
        path.add(node);
        for (String next : graph.getOrDefault(node, Set.of())) {
            if (visit(next, graph, path, done)) {
                return true;
            }
        }
        path.remove(node);
        return false;
    }

    private static List<Path> folders(Path base) throws IOException {
        try (Stream<Path> walk = Files.walk(base)) {
            return walk.filter(Files::isDirectory).collect(Collectors.toList());
        }
    }

    private static Set<String> subfolderNames(Path base) throws IOException {
        try (Stream<Path> list = Files.list(base)) {
            return list.filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    @Test
    void everyEdgeIsAllowed() throws IOException {
        for (Map.Entry<String, Map<String, Path>> from : edges().entrySet()) {
            for (Map.Entry<String, Path> to : from.getValue().entrySet()) {
                assertTrue(ALLOWED.get(from.getKey()).contains(to.getKey()),
                        to.getValue() + " (" + from.getKey() + ") uses package " + to.getKey());
            }
        }
    }

    @Test
    void withoutTheRootThereIsNoCycle() throws IOException {
        Map<String, Set<String>> graph = new TreeMap<>();
        for (Map.Entry<String, Map<String, Path>> from : edges().entrySet()) {
            if (!from.getKey().equals(ROOT)) {
                Set<String> targets = new TreeSet<>(from.getValue().keySet());
                targets.remove(ROOT);
                graph.put(from.getKey(), targets);
            }
        }

        assertFalse(hasCycle(graph), "package cycle in " + graph);
    }

    @Test
    void onlyRootInternalAndPathUseListBridge() throws IOException {
        for (Path file : SourceImports.javaFiles(MAIN)) {
            boolean usesBridge = referencesIn(Files.readAllLines(file)).stream()
                    .anyMatch(reference -> reference.startsWith("list.ListBridge"));

            assertTrue(!usesBridge || LIST_BRIDGE_USERS.contains(packageOf(file)),
                    file + " uses ListBridge");
        }
    }

    @Test
    void everyPackageFolderHasPackageInfo() throws IOException {
        for (Path folder : folders(MAIN)) {
            assertTrue(Files.isRegularFile(folder.resolve("package-info.java")),
                    folder + " has no package-info.java");
        }
    }

    @Test
    void testFoldersMirrorMainFolders() throws IOException {
        Set<String> main = subfolderNames(MAIN);
        Set<String> test = subfolderNames(TEST);

        assertEquals(main, test);
    }

    @Test
    void noFolderHoldsMoreThan25JavaFiles() throws IOException {
        List<Path> all = new ArrayList<>(folders(MAIN));
        all.addAll(folders(TEST));
        for (Path folder : all) {
            if (folder.equals(MIRROR_EXEMPT_FOLDER)) {
                continue;
            }
            try (Stream<Path> list = Files.list(folder)) {
                long count = list.filter(path -> path.toString().endsWith(".java")).count();

                assertTrue(count <= MAX_FILES_PER_FOLDER, folder + " holds " + count + " files");
            }
        }
    }

    @Test
    void walkFindsAllSixPackagesAndEnoughFiles() throws IOException {
        List<Path> files = SourceImports.javaFiles(MAIN);
        Set<String> found = files.stream().map(PackageLayoutGuardTest::packageOf)
                .collect(Collectors.toSet());

        assertEquals(PACKAGES, found);
        assertTrue(files.size() >= MIN_MAIN_FILES, "only " + files.size() + " main files");
    }

    @Test
    void knownEdgesArePresent() throws IOException {
        Map<String, Map<String, Path>> edges = edges();

        assertTrue(edges.get(ROOT).containsKey("internal"));
        assertTrue(edges.get("internal").containsKey("list"));
        assertTrue(edges.get("path").containsKey("internal"));
    }

    @Test
    void detectorReadsImportsAndQualifiedNamesButNotComments() {
        List<String> lines = List.of(
                "package org.aristonis.diwan.collection.json;",
                "import org.aristonis.diwan.collection.list.ListBridge;",
                "import static org.aristonis.diwan.collection.internal.Helper.run;",
                "import org.aristonis.diwan.collection.EnumerableList;",
                "import java.util.List;",
                "Object o = new org.aristonis.diwan.collection.json.JsonWriter();",
                " * {@link org.aristonis.diwan.collection.path.Arr}",
                "// org.aristonis.diwan.collection.exception.X",
                "int a = 1; // org.aristonis.diwan.collection.exception.Y",
                "var e = new org.aristonis.diwan.collection.json.StrictJsonEncoder();",
                "var l = new org.aristonis.diwan.collection.EnumerableList();");

        List<String> targets = referencesIn(lines).stream()
                .map(PackageLayoutGuardTest::targetPackage).sorted()
                .collect(Collectors.toList());

        assertEquals(List.of("internal", "json", "json", "list", ROOT, ROOT), targets);
        assertEquals("json", targetPackage("json.StrictJsonEncoder"));
        assertEquals(ROOT, targetPackage("EnumerableList"));
    }

    @Test
    void cycleFinderFindsACycleAndAcceptsAChain() {
        Map<String, Set<String>> cyclic = Map.of("a", Set.of("b"), "b", Set.of("c"),
                "c", Set.of("a"));
        Map<String, Set<String>> chain = Map.of("a", Set.of("b"), "b", Set.of("c"),
                "c", Set.of());

        assertTrue(hasCycle(cyclic));
        assertFalse(hasCycle(chain));
    }
}
