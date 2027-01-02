package gr.uoi.ooad.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import gr.uoi.ooad.manager.ClassDiagramManager;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.utils.PathTemplate.DependencySamples;
import gr.uoi.ooad.utils.PathTemplate.SameNameSamples;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * The project tree sends each chosen .java file as its path. The diagram must draw the classes of
 * that file, even when another file has a class with the same name.
 */
public class ClassDiagramTest {

    @Test
    void aChosenFileBringsOnlyItsOwnClassTest() {
        Path secondKind = SameNameSamples.SRC.path.resolve("second").resolve("Kind.java");

        Set<ClassifierVertex> chosenClasses = choose(SameNameSamples.SRC.path, secondKind);

        assertEquals(Set.of(secondKind), pathsOf(chosenClasses));
    }

    @Test
    void twoChosenFilesWithTheSameClassNameBringBothClassesTest() {
        Path firstKind = SameNameSamples.SRC.path.resolve("first").resolve("Kind.java");
        Path secondKind = SameNameSamples.SRC.path.resolve("second").resolve("Kind.java");

        Set<ClassifierVertex> chosenClasses =
                choose(SameNameSamples.SRC.path, firstKind, secondKind);

        assertEquals(2, chosenClasses.size());
        assertEquals(Set.of(firstKind, secondKind), pathsOf(chosenClasses));
    }

    @Test
    void aChosenFileBringsItsInnerClassesTooTest() {
        Path shape = DependencySamples.SRC.path.resolve("target").resolve("Shape.java");

        Set<ClassifierVertex> chosenClasses = choose(DependencySamples.SRC.path, shape);

        assertEquals(Set.of("Shape", "Shape::Circle"), namesOf(chosenClasses));
    }

    // Does what the GUI does: parses the project, then sends the chosen files as their paths.
    private static Set<ClassifierVertex> choose(Path project, Path... chosenFiles) {
        ClassDiagramManager classDiagramManager = new ClassDiagramManager();
        classDiagramManager.createSourceProject(project);
        classDiagramManager.convertTreeToDiagram(
                Arrays.stream(chosenFiles).map(Path::toString).toList());

        return classDiagramManager.getClassDiagram().getGraphNodes().keySet();
    }

    private static Set<Path> pathsOf(Set<ClassifierVertex> classes) {
        return classes.stream().map(ClassifierVertex::getPath).collect(Collectors.toSet());
    }

    private static Set<String> namesOf(Set<ClassifierVertex> classes) {
        return classes.stream().map(ClassifierVertex::getName).collect(Collectors.toSet());
    }
}
