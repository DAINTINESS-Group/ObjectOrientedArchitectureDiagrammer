package gr.uoi.ooad.utils;

import gr.uoi.ooad.model.graph.Arc;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.model.graph.PackageVertex;
import gr.uoi.ooad.parser.ast.ASTInterpreter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The dependencies that the test projects must have, written in src/test/resources/expected, and
 * the dependencies that the AST parser finds in them, in the same form: one "source -> target" per
 * line.
 *
 * <p>A class is written with its package (bookstore.Book) and an inner class counts as its outer
 * class. A package is written with its Java name (bookstore). In the expected files, a line that
 * starts with # is a comment and is not checked.
 */
public final class ExpectedDependencies {

    public static final String CLASS_DEPENDENCIES = "class-dependencies.txt";
    public static final String PACKAGE_DEPENDENCIES = "package-dependencies.txt";

    private static final Path RESOURCES = Path.of("src", "test", "resources");

    /** The test projects, each with the folder where its packages start. */
    public enum Project {
        BICYCLE_RACE("BicycleRaceV01", "src"),
        BOOKSTORE_ADVANCED("BookstoreAdvancedV01", "src"),
        COLLECTION_SAMPLES("CollectionSamples", ""),
        DEPENDENCY_SAMPLES("DependencySamples", ""),
        INNER_INHERITANCE_SAMPLES("InnerInheritanceSamples", ""),
        LATEX_EDITOR("LatexEditor", "src"),
        PARSER_TESTING("ParserTesting", ""),
        RECORD_SAMPLES("RecordSamples", ""),
        RESTAURANT_WEEKLY_EVALUATION("RestaurantWeeklyEvaluationV03", "src/main/java"),
        SAME_NAME_SAMPLES("SameNameSamples", ""),
        TIMELINE_TO_PHASES("TimelineToPhasesV01", "src");

        public final String folder;
        private final String sourceFolder;

        Project(String folder, String sourceFolder) {
            this.folder = folder;
            this.sourceFolder = sourceFolder;
        }

        /** The folder of the project in src/test/resources. */
        public Path projectPath() {
            return RESOURCES.resolve(folder).toAbsolutePath().normalize();
        }

        /** The folder where the packages of the project start. */
        public Path sourcePath() {
            return projectPath().resolve(sourceFolder).normalize();
        }

        /** The folder with the expected files of the project. */
        public Path expectedPath() {
            return RESOURCES.resolve("expected").resolve(folder).toAbsolutePath().normalize();
        }
    }

    /** The class and package dependencies that the AST parser finds in a project. */
    public record Found(Set<String> classDependencies, Set<String> packageDependencies) {}

    public static Found parse(Project project) {
        Path sourcePath = project.sourcePath();
        ASTInterpreter interpreter = new ASTInterpreter();
        interpreter.parseProject(sourcePath);
        interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());

        String sourceFolderName = sourcePath.getFileName().toString();
        Map<ClassifierVertex, String> packageOf = new HashMap<>();
        Set<String> packageDependencies = new TreeSet<>();
        for (PackageVertex packageVertex : interpreter.getVertices()) {
            for (ClassifierVertex classifierVertex : packageVertex.getSinkVertices()) {
                packageOf.put(classifierVertex, javaName(packageVertex, sourceFolderName));
            }

            for (Arc<PackageVertex> arc : packageVertex.getArcs()) {
                packageDependencies.add(
                        javaName(arc.sourceVertex(), sourceFolderName)
                                + " -> "
                                + javaName(arc.targetVertex(), sourceFolderName));
            }
        }

        Set<String> classDependencies = new TreeSet<>();
        for (ClassifierVertex classifierVertex : interpreter.getSinkVertices()) {
            for (Arc<ClassifierVertex> arc : classifierVertex.getArcs()) {
                String source = className(arc.sourceVertex(), packageOf);
                String target = className(arc.targetVertex(), packageOf);
                if (!source.equals(target)) {
                    classDependencies.add(source + " -> " + target);
                }
            }
        }
        return new Found(classDependencies, packageDependencies);
    }

    /** The lines of an expected file, without the comments and the empty lines. */
    public static List<String> readExpected(Path file) {
        try {
            return Files.readAllLines(file).stream()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * The parser names a package after its folders, starting from the source folder
     * (src.bookstore), so we remove the name of the source folder to get the Java name.
     */
    private static String javaName(PackageVertex packageVertex, String sourceFolderName) {
        String name = packageVertex.getName();
        if (name.equals(sourceFolderName)) {
            return "";
        }

        if (name.startsWith(sourceFolderName + ".")) {
            return name.substring(sourceFolderName.length() + 1);
        }
        return name;
    }

    /** An inner class (Outer::Inner) counts as its outer class. */
    private static String className(
            ClassifierVertex classifierVertex, Map<ClassifierVertex, String> packageOf) {
        String outerClass = classifierVertex.getName().split("::")[0];
        // Two classes with the same name have longer names (first.Kind). The package comes
        // from packageOf, so only the last part of the name is kept.
        String className = outerClass.substring(outerClass.lastIndexOf('.') + 1);
        String packageName = packageOf.getOrDefault(classifierVertex, "");
        return packageName.isEmpty() ? className : packageName + "." + className;
    }

    /** Utility class. Do not instantiate. */
    private ExpectedDependencies() {}
}
