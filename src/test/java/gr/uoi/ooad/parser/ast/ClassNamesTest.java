package gr.uoi.ooad.parser.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.utils.PathTemplate.SameNameSamples;
import gr.uoi.ooad.utils.PathTemplate.SamePackageSamples;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The diagrams know a class by its name, so every class needs a name of its own. A class keeps its
 * short name, unless another class of the project has the same one.
 */
public class ClassNamesTest {

    @Test
    void twoClassesWithTheSameNameGetTheirFullNamesTest() {
        assertEquals(
                List.of("UsesFirstKind", "UsesSecondKind", "first.Kind", "second.Kind"),
                sortedNamesOf(SameNameSamples.SRC.path));
    }

    // Two versions of the same class, in the same package, in two folders.
    @Test
    void twoClassesWithTheSameFullNameGetTheirFoldersTest() {
        assertEquals(
                List.of(
                        "SamePackageSamples.v1.shapes.Circle",
                        "SamePackageSamples.v2.shapes.Circle"),
                sortedNamesOf(SamePackageSamples.SRC.path));
    }

    private static List<String> sortedNamesOf(Path project) {
        ASTInterpreter interpreter = new ASTInterpreter();
        interpreter.parseProject(project);
        interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());

        return interpreter.getSinkVertices().stream()
                .map(ClassifierVertex::getName)
                .sorted()
                .toList();
    }
}
