package gr.uoi.ooad.parser.ast;

import gr.uoi.ooad.model.graph.ArcType;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.model.graph.PackageVertex;
import gr.uoi.ooad.model.graph.VertexType;
import gr.uoi.ooad.parser.Interpreter;
import gr.uoi.ooad.parser.ast.tree.LeafNode;
import gr.uoi.ooad.parser.ast.tree.ModifierType;
import gr.uoi.ooad.parser.ast.tree.NodeType;
import gr.uoi.ooad.parser.ast.tree.PackageNode;
import gr.uoi.ooad.parser.ast.tree.Relationship;
import gr.uoi.ooad.parser.ast.tree.RelationshipType;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ASTInterpreter implements Interpreter {

    private final ASTParser parser = new ASTParser();

    private final Map<PackageNode, PackageVertex> packageNodeVertexMap = new HashMap<>();
    private final Map<LeafNode, ClassifierVertex> leafNodeSinkVertexMap = new HashMap<>();
    private Map<PackageNode, Set<Relationship<PackageNode>>> packageNodeRelationships;
    private Map<LeafNode, Set<Relationship<LeafNode>>> leafNodeRelationships;
    private Map<Path, PackageNode> packageNodes;
    private Path sourcePackagePath;

    public Path getSourcePackagePath() {
        return sourcePackagePath;
    }

    public boolean hasSourcePackagePath(Path sourcePackagePath) {
        return this.sourcePackagePath.equals(sourcePackagePath);
    }

    @Override
    public void parseProject(Path sourcePackagePath) {
        this.sourcePackagePath = sourcePackagePath;
        packageNodes = parser.parsePackage(sourcePackagePath);
        leafNodeRelationships = parser.createRelationships(packageNodes);
        packageNodeRelationships = parser.identifyPackageNodeRelationships(leafNodeRelationships);
    }

    @Override
    public void convertToGraph(
            Collection<ClassifierVertex> vertices, Collection<PackageVertex> packageVertices) {
        packageNodes = PackageNodeCleaner.removeNonPackageNodes(packageNodes);
        populateVertexMaps(packageNodes);
        addVertexArcs(packageNodes);
    }

    public List<ClassifierVertex> getSinkVertices() {
        return leafNodeSinkVertexMap.values().stream().toList();
    }

    public List<PackageVertex> getVertices() {
        return packageNodeVertexMap.values().stream().toList();
    }

    private void populateVertexMaps(Map<Path, PackageNode> packageNodes) {
        Map<LeafNode, String> uniqueNames = getUniqueNames(packageNodes.values());
        for (PackageNode packageNode : packageNodes.values()) {
            PackageVertex vertex =
                    packageNodeVertexMap.computeIfAbsent(
                            packageNode,
                            k ->
                                    new PackageVertex.PackageVertexBuilder()
                                            .withPath(k.getPath())
                                            .withVertexType(
                                                    TypeConverter.convertVertexType(
                                                            k.getNodeType()))
                                            .withName(getName(k))
                                            .build());

            for (LeafNode leafNode : packageNode.getLeafNodes().values()) {
                ClassifierVertex classifierVertex =
                        leafNodeSinkVertexMap.computeIfAbsent(
                                leafNode, it -> createSinkVertex(it, uniqueNames.get(it)));
                vertex.addSinkVertex(classifierVertex);
            }
        }

        for (PackageNode packageNode : packageNodes.values()) {
            Path path = Paths.get("");
            packageNodeVertexMap
                    .get(packageNode)
                    .setParentNode(
                            packageNodeVertexMap.getOrDefault(
                                    packageNode.getParentNode(),
                                    new PackageVertex.PackageVertexBuilder()
                                            .withPath(path)
                                            .withName(path.getFileName().toString())
                                            .build()));

            for (PackageNode subNode : packageNode.getSubNodes().values()) {
                packageNodeVertexMap
                        .get(packageNode)
                        .addNeighborVertex(packageNodeVertexMap.get(subNode));
            }
        }
    }

    private void addVertexArcs(Map<Path, PackageNode> packageNodes) {
        for (PackageNode packageNode : packageNodes.values()) {
            if (packageNodeRelationships.containsKey(packageNode)) {
                PackageVertex vertex = packageNodeVertexMap.get(packageNode);
                for (Relationship<PackageNode> relationship :
                        packageNodeRelationships.get(packageNode)) {
                    vertex.addArc(
                            vertex,
                            packageNodeVertexMap.get(relationship.endingNode()),
                            TypeConverter.convertRelationshipType(relationship.relationshipType()));
                }
            }
            addSinkVertexArcs(packageNode);
        }
    }

    private void addSinkVertexArcs(PackageNode packageNode) {
        for (LeafNode leafNode : packageNode.getLeafNodes().values()) {
            if (!leafNodeRelationships.containsKey(leafNode)) continue;

            ClassifierVertex classifierVertex = leafNodeSinkVertexMap.get(leafNode);
            for (Relationship<LeafNode> relationship : leafNodeRelationships.get(leafNode)) {
                classifierVertex.addArc(
                        classifierVertex,
                        leafNodeSinkVertexMap.get(relationship.endingNode()),
                        TypeConverter.convertRelationshipType(relationship.relationshipType()));
            }
        }
    }

    /**
     * The diagrams know a class by its name, so every class needs a name of its own. Two classes
     * with the same name get their full names, e.g. first.Kind and second.Kind. If these are the
     * same too, they get the folders of their files, as the packages of the package diagram.
     */
    private static Map<LeafNode, String> getUniqueNames(Collection<PackageNode> packageNodes) {
        Map<String, List<LeafNode>> leafNodesByName =
                packageNodes.stream()
                        .flatMap(it -> it.getLeafNodes().values().stream())
                        .collect(Collectors.groupingBy(LeafNode::nodeName));

        Map<LeafNode, String> uniqueNames = new HashMap<>();
        for (List<LeafNode> sameName : leafNodesByName.values()) {
            for (LeafNode leafNode : sameName) {
                uniqueNames.put(leafNode, getUniqueName(leafNode, sameName));
            }
        }
        return uniqueNames;
    }

    private static String getUniqueName(LeafNode leafNode, List<LeafNode> sameName) {
        if (sameName.size() == 1) {
            return leafNode.nodeName();
        }
        if (haveDifferentFullNames(sameName)) {
            return leafNode.fullName();
        }
        return leafNode.parentNode().getNodeName() + "." + leafNode.nodeName();
    }

    private static boolean haveDifferentFullNames(List<LeafNode> leafNodes) {
        Set<String> fullNames = new HashSet<>();
        for (LeafNode leafNode : leafNodes) {
            // add returns false when the set has this full name already.
            if (leafNode.packageName().isEmpty() || !fullNames.add(leafNode.fullName())) {
                return false;
            }
        }
        return true;
    }

    private static ClassifierVertex createSinkVertex(LeafNode leafNode, String name) {
        ClassifierVertex classifierVertex =
                new ClassifierVertex.ClassifierVertexBuilder()
                        .withPath(leafNode.path())
                        .withName(name)
                        .withVertexType(TypeConverter.convertVertexType(leafNode.nodeType()))
                        .build();

        for (LeafNode.Field field : leafNode.fields()) {
            classifierVertex.addField(
                    field.name(),
                    field.fieldType(),
                    TypeConverter.convertModifierType(field.modifierType()));
        }

        for (LeafNode.Method method : leafNode.methods()) {
            classifierVertex.addMethod(
                    method.name(),
                    method.returnType(),
                    TypeConverter.convertModifierType(method.modifierType()),
                    method.parameters().values());
        }

        return classifierVertex;
    }

    public Map<Path, PackageNode> getPackageNodes() {
        return packageNodes;
    }

    public Map<PackageNode, Set<Relationship<PackageNode>>> getPackageNodeRelationships() {
        return packageNodeRelationships;
    }

    public Map<LeafNode, Set<Relationship<LeafNode>>> getLeafNodeRelationships() {
        return leafNodeRelationships;
    }

    /**
     * Utility class to convert {@link NodeType}s, {@link RelationshipType}s and {@link
     * ModifierType}s.
     */
    private static class TypeConverter {

        private static VertexType convertVertexType(NodeType nodeType) {
            return switch (nodeType) {
                case CLASS -> VertexType.CLASS;
                case INTERFACE -> VertexType.INTERFACE;
                case ENUM -> VertexType.ENUM;
                case PACKAGE -> VertexType.PACKAGE;
            };
        }

        private static ArcType convertRelationshipType(RelationshipType relationshipType) {
            return switch (relationshipType) {
                case DEPENDENCY -> ArcType.DEPENDENCY;
                case ASSOCIATION -> ArcType.ASSOCIATION;
                case AGGREGATION -> ArcType.AGGREGATION;
                case IMPLEMENTATION -> ArcType.IMPLEMENTATION;
                case EXTENSION -> ArcType.EXTENSION;
                case NESTING -> ArcType.NESTING;
            };
        }

        private static gr.uoi.ooad.model.graph.ModifierType convertModifierType(
                ModifierType modifierType) {
            return switch (modifierType) {
                case PRIVATE -> gr.uoi.ooad.model.graph.ModifierType.PRIVATE;
                case PUBLIC -> gr.uoi.ooad.model.graph.ModifierType.PUBLIC;
                case PROTECTED -> gr.uoi.ooad.model.graph.ModifierType.PROTECTED;
                case PACKAGE_PRIVATE -> gr.uoi.ooad.model.graph.ModifierType.PACKAGE_PRIVATE;
            };
        }
    }

    private static String getName(PackageNode k) {
        return k.getParentNode().getNodeName().isEmpty()
                ? k.getPath().getFileName().toString()
                : String.join(
                        ".", k.getParentNode().getNodeName(), k.getPath().getFileName().toString());
    }
}
