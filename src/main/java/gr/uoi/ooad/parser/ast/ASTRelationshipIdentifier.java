package gr.uoi.ooad.parser.ast;

import gr.uoi.ooad.parser.ast.tree.LeafNode;
import gr.uoi.ooad.parser.ast.tree.PackageNode;
import gr.uoi.ooad.parser.ast.tree.Relationship;
import gr.uoi.ooad.parser.ast.tree.RelationshipType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class ASTRelationshipIdentifier {
    private final Map<LeafNode, Set<Relationship<LeafNode>>> leafNodeRelationships =
            new HashMap<>();
    private final List<LeafNode> leafNodes = new ArrayList<>();

    public Map<LeafNode, Set<Relationship<LeafNode>>> createLeafNodesRelationships(
            Map<Path, PackageNode> packageNodes) {
        packageNodes
                .values()
                .forEach(packageNode -> leafNodes.addAll(packageNode.getLeafNodes().values()));
        for (int i = 0; i < leafNodes.size(); i++) {
            for (int j = i + 1; j < leafNodes.size(); j++) {
                checkRelationship(i, j);
                checkRelationship(j, i);
            }
        }
        return leafNodeRelationships;
    }

    public Map<PackageNode, Set<Relationship<PackageNode>>> identifyPackageNodeRelationships(
            Map<LeafNode, Set<Relationship<LeafNode>>> leafNodeRelationships) {
        Map<PackageNode, Set<Relationship<PackageNode>>> packageNodeRelationships = new HashMap<>();
        ArrayList<Relationship<LeafNode>> relationships =
                leafNodeRelationships.values().stream()
                        .flatMap(Set::stream)
                        .collect(Collectors.toCollection(ArrayList::new));

        for (Relationship<LeafNode> relationship : relationships) {
            if (relationship
                    .startingNode()
                    .parentNode()
                    .equals(relationship.endingNode().parentNode())) {
                continue;
            }
            packageNodeRelationships
                    .computeIfAbsent(
                            relationship.startingNode().parentNode(),
                            packageNode -> new HashSet<>())
                    .add(
                            new Relationship<>(
                                    relationship.startingNode().parentNode(),
                                    relationship.endingNode().parentNode(),
                                    RelationshipType.DEPENDENCY));
        }
        return packageNodeRelationships;
    }

    private void createRelationship(int i, int j, RelationshipType relationshipType) {
        leafNodeRelationships
                .computeIfAbsent(leafNodes.get(i), leafNode -> new HashSet<>())
                .add(new Relationship<>(leafNodes.get(i), leafNodes.get(j), relationshipType));
    }

    private void checkRelationship(int i, int j) {
        List<String> imports = leafNodes.get(i).imports();

        if (!isImported(j, imports) && !isSubNode(i, j)) {
            return;
        }
        if (isDependency(i, j)) {
            createRelationship(i, j, RelationshipType.DEPENDENCY);
        }
        if (isAggregation(i, j)) {
            createRelationship(i, j, RelationshipType.AGGREGATION);
        } else if (isAssociation(i, j)) {
            createRelationship(i, j, RelationshipType.ASSOCIATION);
        }

        if (isExtension(i, j)) {
            createRelationship(i, j, RelationshipType.EXTENSION);
        }
        if (isImplementation(i, j)) {
            createRelationship(i, j, RelationshipType.IMPLEMENTATION);
        }
        if (isNesting(i, j)) {
            createRelationship(i, j, RelationshipType.NESTING);
        }
    }

    private boolean isAssociation(int i, int j) {
        return doesRelationshipExist(
                leafNodes.get(i).fields().stream()
                        .map(LeafNode.Field::fieldType)
                        .collect(Collectors.toCollection(ArrayList::new)),
                leafNodes.get(j).nodeName());
    }

    private boolean isAggregation(int i, int j) {
        return isRelationshipAggregation(
                leafNodes.get(i).fields().stream()
                        .map(LeafNode.Field::fieldType)
                        .collect(Collectors.toCollection(ArrayList::new)),
                leafNodes.get(j).nodeName());
    }

    private boolean isDependency(int i, int j) {
        if (doesRelationshipExist(
                        leafNodes.get(i).getMethodParameterTypes(), leafNodes.get(j).nodeName())
                || doesRelationshipExist(
                        leafNodes.get(i).getMethodReturnTypes(), leafNodes.get(j).nodeName())
                || doesRelationshipExist(
                        new ArrayList<>(leafNodes.get(i).variables().values()),
                        leafNodes.get(j).nodeName())
                || doesRelationshipExist(
                        leafNodes.get(i).usedTypes(), leafNodes.get(j).nodeName())) {
            return true;
        }
        return doesRelationshipExist(
                leafNodes.get(i).createdObjects(), leafNodes.get(j).nodeName());
    }

    private boolean isExtension(int i, int j) {
        if (leafNodes.get(i).baseClass().isEmpty()) {
            return false;
        }
        return leafNodes.get(i).baseClass().equals(leafNodes.get(j).nodeName());
    }

    private boolean isImplementation(int i, int j) {
        if (leafNodes.get(i).implementedInterfaces().isEmpty()) {
            return false;
        }

        for (String implementedInterface : leafNodes.get(i).implementedInterfaces()) {
            if (implementedInterface.equals(leafNodes.get(j).nodeName())) {
                return true;
            }
        }
        return false;
    }

    private boolean isNesting(int i, int j) {
        if (leafNodes.get(i).innerClasses().isEmpty()) {
            return false;
        }

        for (LeafNode nestedClass : leafNodes.get(i).innerClasses()) {
            if (nestedClass.nodeName().equals(leafNodes.get(j).nodeName())) {
                return true;
            }
        }
        return false;
    }

    private boolean doesRelationshipExist(List<String> leafNodesTypes, String leafNodesName) {
        for (String leafNodesType : leafNodesTypes) {
            if (doesFieldBelongToClass(leafNodesType, leafNodesName)) {
                return true;
            }
        }
        return false;
    }

    private boolean isRelationshipAggregation(List<String> leafNodesTypes, String leafNodesName) {
        for (String leafNodeType : leafNodesTypes) {
            if (isFieldOfTypeCollection(leafNodeType, leafNodesName)
                    && doesFieldBelongToClass(leafNodeType, leafNodesName)) {
                return true;
            }
        }
        return false;
    }

    private boolean doesFieldBelongToClass(String leafNodesType, String leafNodesName) {
        String[] types = leafNodesType.replace("[", ",").replace("]", ",").split(",");
        for (String type : types) {
            // An inner class that the source writes as Outer.Inner is named Outer::Inner
            if (leafNodesName.equals(type) || leafNodesName.equals(type.replace(".", "::"))) {
                return true;
            }
        }
        return false;
    }

    private boolean isFieldOfTypeCollection(String s, String leafNodesName) {
        return s.contains(leafNodesName + "[")
                || s.startsWith("List")
                || s.startsWith("ArrayList")
                || s.startsWith("Map")
                || s.startsWith("HashMap")
                || s.startsWith("ArrayDeque")
                || s.startsWith("Deque")
                || s.startsWith("LinkedList")
                || s.startsWith("LinkedHashMap")
                || s.startsWith("PriorityQueue")
                || s.startsWith("Queue");
    }

    private boolean isImported(int j, List<String> imports) {
        String packageName = leafNodes.get(j).parentNode().getNodeName();
        // An inner class (Outer::Inner) is imported with its outer class.
        String className = leafNodes.get(j).nodeName().split("::")[0];
        return imports.stream()
                .anyMatch(
                        imprt ->
                                (packageName + "." + className).endsWith(imprt)
                                        || (packageName + ".*").endsWith(imprt));
    }

    private boolean isSubNode(int i, int j) {
        PackageNode node = leafNodes.get(j).parentNode();
        while (true) {
            if (node.equals(leafNodes.get(i).parentNode())) {
                return true;
            }

            if (node.getPath().toString().isEmpty()) {
                return false;
            }
            node = node.getParentNode();
        }
    }
}
