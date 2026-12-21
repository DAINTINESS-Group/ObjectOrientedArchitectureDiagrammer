package gr.uoi.ooad.parser.ast;

import static gr.uoi.ooad.parser.ast.tree.ModifierType.PACKAGE_PRIVATE;
import static gr.uoi.ooad.parser.ast.tree.NodeType.ENUM;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.ImportDeclaration;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.ClassExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.MethodReferenceExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithSimpleName;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import gr.uoi.ooad.parser.ASTUtil;
import gr.uoi.ooad.parser.ast.tree.LeafNode;
import gr.uoi.ooad.parser.ast.tree.LeafNodeBuilder;
import gr.uoi.ooad.parser.ast.tree.ModifierType;
import gr.uoi.ooad.parser.ast.tree.NodeType;
import gr.uoi.ooad.parser.ast.tree.PackageNode;
import java.io.FileNotFoundException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * This class is responsible for the creation of the AST of a Java source file using {@link
 * JavaParser}. Using the different visitors, it parses the file's inheritance declarations,
 * constructor, methods parameters, return types, field & local variable declarations as well as the
 * instantiated objects that aren't assigned to a variable.
 */
public class FileVisitor {
    private static final Logger logger = LogManager.getLogger(FileVisitor.class);

    private final InheritanceVisitor inheritanceVisitor = new InheritanceVisitor();
    private final ConstructorVisitor constructorVisitor = new ConstructorVisitor();
    private final FieldVisitor fieldNameVisitor = new FieldVisitor();
    private final MethodVisitor methodNameVisitor = new MethodVisitor();
    private final EnumVisitor enumVisitor = new EnumVisitor();
    private final MemberVisitor memberVisitor = new MemberVisitor();
    private final VariableVisitor variableVisitor = new VariableVisitor();
    private final ObjectCreationVisitor objectCreationVisitor = new ObjectCreationVisitor();
    private final ImportVisitor importVisitor = new ImportVisitor();
    private final UsedTypeVisitor usedTypeVisitor = new UsedTypeVisitor();
    private final LeafNodeBuilder leafNodeBuilder;
    private final Map<String, String> variablesMap;
    private final List<String> objectTypes;
    private final List<LeafNode.Method> methods;
    private final List<LeafNode.Field> fields;
    private final List<LeafNode> innerClasses;
    private final Path path;
    private final PackageNode parentNode;
    private final List<ClassOrInterfaceDeclaration> innerClassDeclarations;
    private final List<String> imports;
    private final List<String> createdObjects;
    private final List<String> usedTypes;
    private final List<String> unassignedObjects;
    private final List<String> implementedInterfaces;
    private final List<String> enums;
    private final List<String> records;
    private NodeType nodeType;
    private boolean isClassOrInterface;
    private String baseClass;
    private String nodeName;
    private String packageName;

    /**
     * The FileVisitor's default constructor.
     *
     * @param parentNode the LeafNode representing the Java source file that we are visiting.
     */
    public FileVisitor(PackageNode parentNode, Path path) {
        this.path = path;
        this.parentNode = parentNode;
        innerClassDeclarations = new ArrayList<>();
        leafNodeBuilder = new LeafNodeBuilder(parentNode, path);
        createdObjects = new ArrayList<>();
        usedTypes = new ArrayList<>();
        unassignedObjects = new ArrayList<>();
        imports = new ArrayList<>();
        implementedInterfaces = new ArrayList<>();
        objectTypes = new ArrayList<>();
        methods = new ArrayList<>();
        fields = new ArrayList<>();
        enums = new ArrayList<>();
        records = new ArrayList<>();
        variablesMap = new HashMap<>();
        innerClasses = new ArrayList<>();
        baseClass = "";
        nodeName = "";
        nodeType = null;
        packageName = "";
    }

    /** This method is responsible for the creation of the AST. */
    public LeafNode createAST() {
        try {
            StaticJavaParser.getParserConfiguration()
                    .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17);
            CompilationUnit compilationUnit = StaticJavaParser.parse(path.toFile());

            if (compilationUnit.getPackageDeclaration().isPresent()) {
                packageName = compilationUnit.getPackageDeclaration().get().getNameAsString();
            }

            isClassOrInterface = false;
            compilationUnit.accept(inheritanceVisitor, null);

            if (!isClassOrInterface) {
                compilationUnit.accept(enumVisitor, null);
            } else {
                compilationUnit.accept(importVisitor, null);
                compilationUnit.accept(memberVisitor, null);
                compilationUnit.accept(constructorVisitor, null);
                compilationUnit.accept(fieldNameVisitor, null);
                compilationUnit.accept(variableVisitor, null);
                compilationUnit.accept(methodNameVisitor, null);
                compilationUnit.accept(objectCreationVisitor, null);
                compilationUnit.accept(usedTypeVisitor, null);
                unassignedObjects.addAll(populateCreatedObjects());
            }
            for (ClassOrInterfaceDeclaration innerClassDeclaration : innerClassDeclarations) {
                innerClasses.add(createInnerClass(innerClassDeclaration));
            }
        } catch (FileNotFoundException e) {
            logger.debug("File with path: {} not found", path);
            throw new RuntimeException(e);
        }

        return leafNodeBuilder
                .setNodeType(nodeType)
                .setBaseClass(baseClass)
                .setFields(fields)
                .setCreatedObjects(unassignedObjects)
                .setUsedTypes(usedTypes)
                .setMethods(methods)
                .setNodeName(nodeName)
                .setPackageName(packageName)
                .setVariables(variablesMap)
                .setImports(imports)
                .setRecords(records)
                .setInnerClasses(innerClasses)
                .setImplementedInterface(implementedInterfaces)
                .setInnerEnums(enums)
                .build();
    }

    private LeafNode createInnerClass(ClassOrInterfaceDeclaration innerClassDeclaration) {
        String innerBaseClass = "";
        if (!innerClassDeclaration.getExtendedTypes().isEmpty()) {
            innerBaseClass = innerClassDeclaration.getExtendedTypes().get(0).getNameAsString();
        }

        List<String> innerImplementedInterfaces = new ArrayList<>();
        for (ClassOrInterfaceType c : innerClassDeclaration.getImplementedTypes()) {
            innerImplementedInterfaces.add(c.getNameAsString());
        }

        List<LeafNode.Field> innerFields = new ArrayList<>();
        for (FieldDeclaration fieldDeclaration : innerClassDeclaration.getFields()) {
            innerFields.addAll(createFields(fieldDeclaration));
        }

        List<LeafNode.Method> innerMethods = new ArrayList<>();
        for (ConstructorDeclaration constructorDeclaration :
                innerClassDeclaration.getConstructors()) {
            innerMethods.add(createConstructor(constructorDeclaration));
        }

        for (MethodDeclaration methodDeclaration : innerClassDeclaration.getMethods()) {
            innerMethods.add(createMethod(methodDeclaration));
        }

        return new LeafNodeBuilder(parentNode, path)
                .setNodeName(nodeName + "::" + innerClassDeclaration.getNameAsString())
                .setPackageName(packageName)
                .setNodeType(
                        innerClassDeclaration.isInterface() ? NodeType.INTERFACE : NodeType.CLASS)
                .setBaseClass(innerBaseClass)
                .setImplementedInterface(innerImplementedInterfaces)
                .setFields(innerFields)
                .setMethods(innerMethods)
                .setImports(imports)
                .build();
    }

    private List<LeafNode.Field> createFields(FieldDeclaration fieldDeclaration) {

        List<LeafNode.Field> createdFields = new ArrayList<>();
        for (VariableDeclarator variable : fieldDeclaration.getVariables()) {

            List<Modifier> visibilityModifiers =
                    ASTUtil.filterVisibilityModifiers(fieldDeclaration.getModifiers());

            ModifierType modifierType =
                    visibilityModifiers.isEmpty()
                            ? PACKAGE_PRIVATE
                            : ModifierType.get(fieldDeclaration.getModifiers().get(0).toString());

            createdFields.add(
                    new LeafNode.Field(
                            variable.getNameAsString(),
                            getType(variable.getTypeAsString()),
                            modifierType));
        }
        return createdFields;
    }

    private LeafNode.Method createConstructor(ConstructorDeclaration constructorDeclaration) {

        ModifierType modifierType =
                constructorDeclaration.getModifiers().isEmpty()
                        ? PACKAGE_PRIVATE
                        : ModifierType.get(constructorDeclaration.getModifiers().get(0).toString());

        Map<String, String> parameters =
                constructorDeclaration.getParameters().stream()
                        .collect(
                                Collectors.toMap(
                                        NodeWithSimpleName::getNameAsString,
                                        parameter -> getType(parameter.getTypeAsString())));

        return new LeafNode.Method(
                constructorDeclaration.getNameAsString(), "Constructor", modifierType, parameters);
    }

    private LeafNode.Method createMethod(MethodDeclaration methodDeclaration) {
        List<Modifier> visibilityModifiers =
                ASTUtil.filterVisibilityModifiers(methodDeclaration.getModifiers());

        ModifierType modifierType =
                visibilityModifiers.isEmpty()
                        ? PACKAGE_PRIVATE
                        : ModifierType.get(methodDeclaration.getModifiers().get(0).toString());

        Map<String, String> parameters =
                methodDeclaration.getParameters().stream()
                        .collect(
                                Collectors.toMap(
                                        NodeWithSimpleName::getNameAsString,
                                        parameter -> getType(parameter.getTypeAsString())));
        return new LeafNode.Method(
                methodDeclaration.getNameAsString(),
                getType(methodDeclaration.getTypeAsString()),
                modifierType,
                parameters);
    }

    private class InheritanceVisitor extends VoidVisitorAdapter<Void> {

        @Override
        public void visit(ClassOrInterfaceDeclaration classOrInterfaceDeclaration, Void arg) {
            super.visit(classOrInterfaceDeclaration, arg);
            isClassOrInterface = true;

            // Inner Class case.
            if (!path.endsWith(classOrInterfaceDeclaration.getNameAsString() + ".java")) {
                innerClassDeclarations.add(classOrInterfaceDeclaration);
                return;
            }

            nodeName = classOrInterfaceDeclaration.getNameAsString();
            nodeType =
                    classOrInterfaceDeclaration.isInterface() ? NodeType.INTERFACE : NodeType.CLASS;

            if (!classOrInterfaceDeclaration.getExtendedTypes().isEmpty()) {
                baseClass = classOrInterfaceDeclaration.getExtendedTypes().get(0).getNameAsString();
            }

            List<String> implementedTypes =
                    classOrInterfaceDeclaration.getImplementedTypes().stream()
                            .map(NodeWithSimpleName::getNameAsString)
                            .collect(Collectors.toCollection(ArrayList::new));
            implementedInterfaces.addAll(implementedTypes);
        }

        @Override
        public void visit(RecordDeclaration recordDeclaration, Void arg) {
            super.visit(recordDeclaration, arg);

            // Nested record case
            if (!path.endsWith(recordDeclaration.getNameAsString() + ".java")) {
                return;
            }

            isClassOrInterface = true;
            nodeName = recordDeclaration.getNameAsString();
            nodeType = NodeType.CLASS;

            List<String> implementedTypes =
                    recordDeclaration.getImplementedTypes().stream()
                            .map(NodeWithSimpleName::getNameAsString)
                            .collect(Collectors.toCollection(ArrayList::new));
            implementedInterfaces.addAll(implementedTypes);
        }
    }

    private class OuterClassVisitor extends VoidVisitorAdapter<Void> {

        @Override
        public void visit(ClassOrInterfaceDeclaration classOrInterfaceDeclaration, Void arg) {
            // the members of an inner class are not members of the outer class.
            if (!path.endsWith(classOrInterfaceDeclaration.getNameAsString() + ".java")) {
                return;
            }

            super.visit(classOrInterfaceDeclaration, arg);
        }
    }

    private class ConstructorVisitor extends OuterClassVisitor {

        @Override
        public void visit(ConstructorDeclaration constructorDeclaration, Void arg) {
            super.visit(constructorDeclaration, arg);

            methods.add(createConstructor(constructorDeclaration));
        }
    }

    private class FieldVisitor extends OuterClassVisitor {

        @Override
        public void visit(FieldDeclaration fieldDeclaration, Void arg) {
            super.visit(fieldDeclaration, arg);

            fields.addAll(createFields(fieldDeclaration));
        }

        @Override
        public void visit(RecordDeclaration recordDeclaration, Void arg) {
            super.visit(recordDeclaration, arg);

            // Nested record case
            if (!path.endsWith(recordDeclaration.getNameAsString() + ".java")) {
                return;
            }

            for (Parameter parameter : recordDeclaration.getParameters()) {
                fields.add(
                        new LeafNode.Field(
                                parameter.getNameAsString(),
                                getType(parameter.getTypeAsString()),
                                ModifierType.PRIVATE));
            }
        }
    }

    private class VariableVisitor extends OuterClassVisitor {

        @Override
        public void visit(VariableDeclarationExpr variableDeclarationExpr, Void arg) {
            super.visit(variableDeclarationExpr, null);

            // A local variable uses its type, whatever its value is, e.g.
            // Target target = Factory.make(); or for (Target target : targets).
            variableDeclarationExpr
                    .getVariables()
                    .forEach(it -> usedTypes.add(getType(it.getTypeAsString())));

            Pattern pattern =
                    Pattern.compile(
                            "[A-Za-z0-9]+ [A-Za-z0-9]+ = new ([A-Za-z0-9]+)\\([A-Za-z0-9]*[,"
                                    + " A-Za-z0-9*]*\\)");
            Matcher matcher = pattern.matcher(variableDeclarationExpr.toString());
            if (!matcher.find()) return;

            objectTypes.add(matcher.group(1));
            variableDeclarationExpr
                    .getVariables()
                    .forEach(
                            it ->
                                    variablesMap.put(
                                            it.getNameAsString(), getType(it.getTypeAsString())));
        }
    }

    private class MethodVisitor extends OuterClassVisitor {

        @Override
        public void visit(MethodDeclaration methodDeclaration, Void arg) {
            super.visit(methodDeclaration, arg);

            methods.add(createMethod(methodDeclaration));
        }
    }

    private class ObjectCreationVisitor extends OuterClassVisitor {

        @Override
        public void visit(ObjectCreationExpr objectCreationExpr, Void arg) {
            super.visit(objectCreationExpr, arg);

            createdObjects.add(
                    getType(objectCreationExpr.asObjectCreationExpr().getType().asString()));
        }
    }

    private class EnumVisitor extends VoidVisitorAdapter<Void> {

        @Override
        public void visit(EnumDeclaration enumDeclaration, Void arg) {
            super.visit(enumDeclaration, arg);

            nodeName = enumDeclaration.getNameAsString();
            nodeType = ENUM;
        }
    }

    private class MemberVisitor extends OuterClassVisitor {

        @Override
        public void visit(EnumDeclaration enumDeclaration, Void arg) {
            super.visit(enumDeclaration, arg);

            enums.add(enumDeclaration.getNameAsString());
        }

        @Override
        public void visit(RecordDeclaration n, Void arg) {
            super.visit(n, arg);

            records.add(n.getNameAsString());
        }
    }

    private class ImportVisitor extends VoidVisitorAdapter<Void> {

        @Override
        public void visit(ImportDeclaration importDeclaration, Void arg) {
            super.visit(importDeclaration, arg);

            String name = importDeclaration.getNameAsString();
            if (importDeclaration.isStatic()) {
                // "import static helper.Util.help;" and "import static helper.Util.*;"
                // both use the class helper.Util.
                String className =
                        importDeclaration.isAsterisk()
                                ? name
                                : name.substring(0, name.lastIndexOf('.'));
                imports.add(className);
                usedTypes.add(className.substring(className.lastIndexOf('.') + 1));
                return;
            }
            // For "import target.*;" the name is only "target", so we put the ".*" back,
            // otherwise isImported never matches the classes of that package.
            imports.add(importDeclaration.isAsterisk() ? name + ".*" : name);
        }
    }

    /**
     * Finds the classes that a class uses without a field, parameter or variable of their type:
     * static methods and fields (Util.help(), Color.RED), method references (Util::help),
     * instanceof, casts and class literals (Target.class).
     */
    private class UsedTypeVisitor extends OuterClassVisitor {

        @Override
        public void visit(MethodCallExpr methodCallExpr, Void arg) {
            super.visit(methodCallExpr, arg);

            methodCallExpr.getScope().ifPresent(FileVisitor.this::addClassName);
        }

        @Override
        public void visit(FieldAccessExpr fieldAccessExpr, Void arg) {
            super.visit(fieldAccessExpr, arg);

            addClassName(fieldAccessExpr.getScope());
        }

        @Override
        public void visit(MethodReferenceExpr methodReferenceExpr, Void arg) {
            super.visit(methodReferenceExpr, arg);

            addClassName(methodReferenceExpr.getScope());
        }

        @Override
        public void visit(InstanceOfExpr instanceOfExpr, Void arg) {
            super.visit(instanceOfExpr, arg);

            usedTypes.add(getType(instanceOfExpr.getType().asString()));
        }

        @Override
        public void visit(CastExpr castExpr, Void arg) {
            super.visit(castExpr, arg);

            usedTypes.add(getType(castExpr.getType().asString()));
        }

        @Override
        public void visit(ClassExpr classExpr, Void arg) {
            super.visit(classExpr, arg);

            usedTypes.add(getType(classExpr.getType().asString()));
        }
    }

    /**
     * Without a symbol solver, "Util" in Util.help() is only a name, like the name of a variable.
     * By the Java naming conventions, a name that starts with a capital letter is a class.
     */
    private void addClassName(Expression scope) {
        String name = "";
        if (scope.isNameExpr()) {
            name = scope.asNameExpr().getNameAsString();
        } else if (scope.isTypeExpr()) {
            name = scope.asTypeExpr().getType().asString();
        }

        if (!name.isEmpty() && Character.isUpperCase(name.charAt(0))) {
            usedTypes.add(getType(name));
        }
    }

    private List<String> populateCreatedObjects() {
        List<String> notAssignedCreatedObjects =
                filterAssignedCreatedObjects(
                        fields.stream()
                                .map(LeafNode.Field::fieldType)
                                .collect(Collectors.toCollection(ArrayList::new)),
                        createdObjects);

        notAssignedCreatedObjects =
                filterAssignedCreatedObjects(
                        new ArrayList<>(variablesMap.values()), notAssignedCreatedObjects);

        notAssignedCreatedObjects =
                filterAssignedCreatedObjects(objectTypes, notAssignedCreatedObjects);
        return notAssignedCreatedObjects;
    }

    private List<String> filterAssignedCreatedObjects(
            List<String> assignedObjects, List<String> createdObjects) {
        List<String> newList = new ArrayList<>();
        Collections.sort(assignedObjects);
        Collections.sort(createdObjects);
        int i = 0;
        int j = 0;

        main:
        while (i < createdObjects.size()) {
            while (j < assignedObjects.size()) {
                if (createdObjects.get(i).equals(assignedObjects.get(j))) {
                    j++;
                } else {
                    newList.add(createdObjects.get(i));
                }
                i++;
                if (i == createdObjects.size()) {
                    break main;
                }
            }
            newList.add(createdObjects.get(i));
            i++;
        }
        return newList;
    }

    private static String getType(String type) {
        return type.replaceAll("<", "[").replaceAll(">", "]");
    }
}
