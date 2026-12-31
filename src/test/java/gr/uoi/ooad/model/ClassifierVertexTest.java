package gr.uoi.ooad.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import gr.uoi.ooad.model.diagram.GraphClassDiagramConverter;
import gr.uoi.ooad.model.graph.Arc;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.model.graph.VertexType;
import gr.uoi.ooad.parser.ast.ASTInterpreter;
import gr.uoi.ooad.utils.PathTemplate.SameNameSamples;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Two classes can have the same name in two packages, like the two ModifierType enums of the tool
 * itself. They must stay two different vertices.
 */
public class ClassifierVertexTest {

    @Test
    void twoClassesWithTheSameNameInDifferentFilesAreDifferentTest() {
        ClassifierVertex graphModifierType =
                enumVertex(Path.of("model", "graph", "ModifierType.java"));
        ClassifierVertex treeModifierType =
                enumVertex(Path.of("parser", "ast", "tree", "ModifierType.java"));

        assertNotEquals(graphModifierType, treeModifierType);
        assertEquals(2, new HashSet<>(List.of(graphModifierType, treeModifierType)).size());
    }

    @Test
    void anArcGoesOnlyToTheClassThatIsUsedTest() {
        ASTInterpreter interpreter = new ASTInterpreter();
        interpreter.parseProject(SameNameSamples.SRC.path);
        interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());
        ClassifierVertex usesFirstKind =
                vertexOf(interpreter, Path.of("user", "UsesFirstKind.java"));
        ClassifierVertex secondKind = vertexOf(interpreter, Path.of("second", "Kind.java"));

        // UsesFirstKind uses first.Kind, which is not in this diagram, so it has no arc to draw.
        Map<ClassifierVertex, Set<Arc<ClassifierVertex>>> diagram =
                new GraphClassDiagramConverter(Set.of(usesFirstKind, secondKind))
                        .convertGraphToClassDiagram();

        assertEquals(Set.of(), diagram.get(usesFirstKind));
    }

    private static ClassifierVertex enumVertex(Path path) {
        return new ClassifierVertex.ClassifierVertexBuilder()
                .withPath(path)
                .withName("ModifierType")
                .withVertexType(VertexType.ENUM)
                .build();
    }

    private static ClassifierVertex vertexOf(ASTInterpreter interpreter, Path file) {
        return interpreter.getSinkVertices().stream()
                .filter(it -> it.getPath().endsWith(file))
                .findFirst()
                .orElseThrow();
    }
}
