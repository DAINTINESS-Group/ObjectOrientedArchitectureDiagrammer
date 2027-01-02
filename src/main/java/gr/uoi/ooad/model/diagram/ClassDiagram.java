package gr.uoi.ooad.model.diagram;

import gr.uoi.ooad.model.diagram.arrangement.geometry.DiagramGeometry;
import gr.uoi.ooad.model.graph.Arc;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.javatuples.Pair;

public class ClassDiagram {

    private final Map<ClassifierVertex, Integer> graphNodes = new HashMap<>();
    private Map<ClassifierVertex, Set<Arc<ClassifierVertex>>> diagram;
    private Collection<ClassifierVertex> sinkVertices;
    private Map<Integer, Pair<Double, Double>> diagramGeometryGraphML;
    private DiagramGeometry diagramGeometry;
    private List<String> diagnosticLines = new ArrayList<>();

    public void createNewDiagram(List<String> chosenFilesNames) {
        createGraphNodes(chosenFilesNames);
        createDiagram(graphNodes.keySet());
    }

    public void createDiagram(Set<ClassifierVertex> sinkVertices) {
        GraphClassDiagramConverter classDiagramConverter =
                new GraphClassDiagramConverter(sinkVertices);
        diagram = classDiagramConverter.convertGraphToClassDiagram();
    }

    private void createGraphNodes(List<String> chosenFileNames) {
        int nodeId = 0;
        List<ClassifierVertex> chosenNodes = getChosenNodes(chosenFileNames);
        for (ClassifierVertex classifierVertex : chosenNodes) {
            graphNodes.put(classifierVertex, nodeId++);
        }
    }

    private List<ClassifierVertex> getChosenNodes(List<String> chosenClassesNames) {
        List<ClassifierVertex> chosenClasses = new ArrayList<>();
        for (String chosenClass : chosenClassesNames) {
            // A chosen .java file comes as its path. It brings its own classes, its inner
            // classes too, even if another file has a class with the same name.
            List<ClassifierVertex> classesOfFile =
                    sinkVertices.stream()
                            .filter(it -> it.getPath() != null)
                            .filter(it -> it.getPath().toString().equals(chosenClass))
                            .toList();
            if (!classesOfFile.isEmpty()) {
                chosenClasses.addAll(classesOfFile);
                continue;
            }

            // Otherwise the class is chosen by its name, as for class files.
            for (ClassifierVertex it : sinkVertices) {
                if (it.getName().equals(chosenClass)) {
                    chosenClasses.add(it);
                    break;
                }
            }
            // The inner classes of a chosen class are chosen with it.
            for (ClassifierVertex it : sinkVertices) {
                if (it.getName().startsWith(chosenClass + "::")) {
                    chosenClasses.add(it);
                }
            }
        }

        return chosenClasses;
    }

    public void setSinkVertices(Collection<ClassifierVertex> sinkVertices) {
        this.sinkVertices = sinkVertices;
    }

    public void setDiagram(Map<ClassifierVertex, Set<Arc<ClassifierVertex>>> diagram) {
        this.diagram = diagram;
    }

    public void setGraphMLDiagramGeometry(
            Map<Integer, Pair<Double, Double>> diagramGeometryGraphML) {
        this.diagramGeometryGraphML = diagramGeometryGraphML;
    }

    public void setDiagramGeometry(DiagramGeometry diagramGeometry) {
        this.diagramGeometry = diagramGeometry;
    }

    public Map<ClassifierVertex, Set<Arc<ClassifierVertex>>> getDiagram() {
        return diagram;
    }

    public Map<ClassifierVertex, Integer> getGraphNodes() {
        return graphNodes;
    }

    public Map<Integer, Pair<Double, Double>> getGraphMLDiagramGeometry() {
        return diagramGeometryGraphML;
    }

    public DiagramGeometry getDiagramGeometry() {
        return diagramGeometry;
    }

    public List<String> getDiagnosticLines() {
        return diagnosticLines;
    }

    public void setDiagnosticLines(List<String> diagnosticLines) {
        this.diagnosticLines = diagnosticLines;
    }
}
