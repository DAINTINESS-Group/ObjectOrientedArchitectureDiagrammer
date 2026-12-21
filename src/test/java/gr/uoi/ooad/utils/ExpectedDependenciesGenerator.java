package gr.uoi.ooad.utils;

import gr.uoi.ooad.utils.ExpectedDependencies.Project;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.spi.ToolProvider;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes the expected files of the test projects (src/test/resources/expected) with jdeps, the
 * dependency tool of the JDK. jdeps reads the compiled classes, so it sees every class that the
 * code really uses, in whatever way it uses it.
 *
 * <p>It is not a test: run its main method by hand when a test project is added or changed, and
 * check what it wrote (git diff) before the commit.
 *
 * <ul>
 *   <li>A dependency whose target the source does not name, e.g. a chained call a.getB().run() or a
 *       lambda parameter, is written as a comment (#), because a parser without a symbol solver
 *       cannot see it.
 *   <li>jdeps does not see what the compiled classes do not keep, e.g. the type argument of a local
 *       variable (List&lt;Book&gt; books). Such dependencies can be added by hand.
 * </ul>
 */
public class ExpectedDependenciesGenerator {

    public static void main(String[] args) throws IOException {
        for (Project project : Project.values()) {
            write(project);
        }
    }

    private static void write(Project project) throws IOException {
        Path classes = compile(project);
        Set<String> classNames = classNames(classes);

        // Each dependency, and whether the source names its target.
        Map<String, Boolean> classDependencies = new TreeMap<>();
        Map<String, Boolean> packageDependencies = new TreeMap<>();
        for (String[] dependency : jdeps(classes)) {
            String source = outerClass(dependency[0]);
            String target = outerClass(dependency[1]);
            if (source.equals(target)
                    || !classNames.contains(source)
                    || !classNames.contains(target)) {
                continue;
            }

            boolean named = isNamedInSource(project, source, target);
            classDependencies.merge(source + " -> " + target, named, Boolean::logicalOr);

            String sourcePackage = packageName(source);
            String targetPackage = packageName(target);
            if (!sourcePackage.equals(targetPackage)) {
                packageDependencies.merge(
                        sourcePackage + " -> " + targetPackage, named, Boolean::logicalOr);
            }
        }

        Files.createDirectories(project.expectedPath());
        Files.write(
                project.expectedPath().resolve(ExpectedDependencies.CLASS_DEPENDENCIES),
                lines("Class", project, classDependencies));
        Files.write(
                project.expectedPath().resolve(ExpectedDependencies.PACKAGE_DEPENDENCIES),
                lines("Package", project, packageDependencies));
        System.out.printf(
                "%s: %d class and %d package dependencies%n",
                project.folder, classDependencies.size(), packageDependencies.size());
    }

    /** Compiles the project. A project whose sources do not compile is read from its bin folder. */
    private static Path compile(Project project) throws IOException {
        Path classes = Files.createTempDirectory("expected-dependencies");
        List<String> arguments = new ArrayList<>();
        arguments.addAll(List.of("-proc:none", "-nowarn", "-d", classes.toString()));
        arguments.addAll(List.of("-cp", System.getProperty("java.class.path")));
        try (Stream<Path> files = Files.walk(project.sourcePath())) {
            files.map(Path::toString).filter(it -> it.endsWith(".java")).forEach(arguments::add);
        }

        if (run("javac", new StringWriter(), arguments) == 0) {
            return classes;
        }
        System.out.println(project.folder + ": the sources do not compile, using the bin folder");
        return project.projectPath().resolve("bin");
    }

    /** The dependencies that jdeps finds between the compiled classes, as {source, target}. */
    private static List<String[]> jdeps(Path classes) {
        StringWriter output = new StringWriter();
        run("jdeps", output, List.of("-verbose:class", "-filter:none", classes.toString()));

        // A dependency is a line like "   bookstore.Gui   -> bookstore.Item   classes".
        return output.toString()
                .lines()
                .filter(line -> line.startsWith(" ") && line.contains(" -> "))
                .map(line -> line.trim().split("\\s+"))
                .map(words -> new String[] {words[0], words[2]})
                .toList();
    }

    private static int run(String tool, StringWriter output, List<String> arguments) {
        return ToolProvider.findFirst(tool)
                .orElseThrow()
                .run(
                        new PrintWriter(output, true),
                        new PrintWriter(System.err, true),
                        arguments.toArray(String[]::new));
    }

    /** The top-level classes of the compiled project, e.g. bookstore.Book. */
    private static Set<String> classNames(Path classes) throws IOException {
        try (Stream<Path> files = Files.walk(classes)) {
            return files.filter(it -> it.toString().endsWith(".class"))
                    .map(it -> classes.relativize(it).toString())
                    .map(it -> it.substring(0, it.length() - ".class".length()))
                    .map(it -> outerClass(it.replace(File.separatorChar, '.')))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    /**
     * Whether the source file of a class names the target class, outside its plain imports (a
     * static import is a use). A parser without a symbol solver knows a class only by its name.
     */
    private static boolean isNamedInSource(Project project, String source, String target)
            throws IOException {
        Path file = project.sourcePath().resolve(source.replace('.', File.separatorChar) + ".java");
        if (!Files.exists(file)) {
            return true;
        }

        String simpleName = target.substring(target.lastIndexOf('.') + 1);
        Pattern name = Pattern.compile("\\b" + Pattern.quote(simpleName) + "\\b");
        // ISO_8859_1 reads any file without errors, and Java names are plain ASCII.
        return Files.readAllLines(file, StandardCharsets.ISO_8859_1).stream()
                .map(String::trim)
                .filter(line -> !line.startsWith("import ") || line.startsWith("import static "))
                .anyMatch(line -> name.matcher(line).find());
    }

    private static List<String> lines(
            String kind, Project project, Map<String, Boolean> dependencies) {
        List<String> lines = new ArrayList<>();
        lines.add("# " + kind + " dependencies of " + project.folder + ", one per line.");
        lines.add("# Written by ExpectedDependenciesGenerator (jdeps). Lines that start with #");
        lines.add("# are not checked: the source does not name the target (e.g. a.getB().run()).");
        dependencies.forEach((line, named) -> lines.add(named ? line : "# " + line));
        return lines;
    }

    /** An inner class (Outer$Inner) counts as its outer class. */
    private static String outerClass(String className) {
        return className.split("\\$")[0];
    }

    private static String packageName(String className) {
        int lastDot = className.lastIndexOf('.');
        return lastDot < 0 ? "" : className.substring(0, lastDot);
    }
}
