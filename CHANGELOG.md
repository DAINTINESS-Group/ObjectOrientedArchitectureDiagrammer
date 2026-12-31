# Changelog

## v0.3 (2026) - Aristeidis Dragatis, Diploma Thesis, Univ. Ioannina

Fixes and extensions of the AST parser, its outputs and its diagnostics. Every change was made test-first: a failing test was committed first, and then the change that makes it pass. All changes are merged into `dev`.

### Parser

- **Arcs in an isolated package.** The classes of a package without dependencies to other packages got no arcs at all, not even `extends` or `implements`. `ASTInterpreter.addVertexArcs` skipped such a package before it added the arcs of its classes. ([#50](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/50))
- **Files that are not valid Java.** One invalid file stopped the parsing of the whole project, so no diagram was created. Such a file is now skipped with a warning, and the rest of the project is parsed. ([#52](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/52))
- **Inner classes.** An inner class now has its own vertex, named `Outer::Inner`, with its own `extends`, `implements`, fields, methods and constructors. Before, all of them were counted to the outer class, which could then appear to extend two classes. A new `NESTING` relationship connects an outer class to its inner classes, and choosing a class in the project tree also chooses its inner classes. ([#53](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/53))
- **Records.** A project with a `record` in its own file crashed with a `NullPointerException`. A record is now parsed as a class, with the interfaces it implements, and its components become private fields, as the Java compiler makes them. ([#55](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/55))
- **Package declarations.** Each class now knows the package that its file declares (`LeafNode.packageName`) and its full name, `package.Class` (`LeafNode.fullName`). `ASTParser.createClassPackages` maps the full name of every class to its package. The key is the full name, because the same class name can exist in two packages. ([#58](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/58))
- **Lost dependencies.** A class depended on another only through a field, a parameter, a return type or an object it creates with `new`. It now also depends on the classes it uses through static methods and constants (`Util.help()`, `Color.RED`, static imports), method references, `instanceof`, casts, class literals (`Target.class`) and local variables, whatever their value (`FileVisitor.UsedTypeVisitor`, `LeafNode.usedTypes`). A wildcard import (`import commons.*;`) no longer hides the classes of its package. In the package diagram of the tool itself, 57 of its 59 package dependencies (as `jdeps` counts them) are now found instead of 48, among them `model.diagram.exportation -> model.diagram.plantuml`. ([#63](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/63))
- **Classes with the same name.** Two classes with the same name in two packages and the same fields and methods were one vertex, e.g. the two `ModifierType` enums of the tool itself, so a class diagram could draw an arrow to the wrong one. `ClassifierVertex.equals` and `hashCode` now also compare the path of the file. ([#64](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/64))
- **Inner classes written as `Outer.Inner`.** A class that names an inner class of another class as `Outer.Inner`, e.g. `object instanceof Shape.Circle` or a field `Shape.Circle circle`, had no arc to it. Such a type now matches the vertex `Outer::Inner`, and the import of the outer class is enough. ([#64](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/64))

### Outputs

- **Nesting.** The `NESTING` relationship is drawn as a line with a circled plus (⊕) at the outer class, in PlantUML ([#53](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/53)) and in the GUI ([#54](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/54)). In GraphML it has an empty circle, because yEd has no ⊕. `ShadowCleaner` keeps the nesting line when the two classes also have another relationship. ([#54](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/54))

### GUI 
- **Package names without the source folders.** The project tree and the package diagram showed the whole folder path of each package, e.g. `src.main.java.gr.uoi.ooad.parser`. When a project is opened, the folder of each class is now compared with the package that its file declares, and what comes before the package is a source folder (`PackagePrefix.suggest`, `ASTParser.suggestPrefixes`). A window lists these folders, the most common first, all checked, and the checked ones are hidden from the names (`PackagePrefix.display`), e.g. `gr.uoi.ooad.parser`. Only the shown text changes: the names that choose the classes and identify the packages stay the same. ([#61](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/61))

- **Projects with both source and class files.** The package diagram was empty for projects with both `.java` and `.class`/`.jar` files, e.g. `BicycleRaceV01`. The project tree and `Project` now decide the kind of the project in one place, `ProjectKind.of`: a folder with at least one `.java` file is a source project. ([#62](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/62))

### Logging

- **The log4j configuration.** The tool loaded the `log4j2.xml` of the ProGuard jar instead of its own, so no `info` message was shown, and warnings had no time or level. The configuration of the project is now at the root of the resources, so it is found first. ([#56](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/56))
- **The AST log.** When a class diagram is created, the log shows the relationships of its classes, one per line, in a form that can be searched with `grep`. A line is `FOUND` when the parser created the arc, `EXTERNAL` when the parent is outside the project, `MISSED` when the parent is in the project but there is no arc (a parser bug), and `SKIPPED` for a file that is not valid Java. For example, in `BookstoreAdvancedV01` with `Book`, `Item` and `Gui` chosen:
  ```
  INFO DIAGRAM Book, Gui, Item
  INFO FOUND extension Book -> Item
  INFO EXTERNAL extension Gui -> Application
  ```
  The `main` of `ParserDiagnostics` prints the lines of a whole project. ([#57](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/57))

### Tests

- **Regression tests.** Tests for typical cases in the `BookstoreAdvancedV01`, `LatexEditor` and `ParserTesting` projects, and in a new fixture, `CollectionSamples`, with the assertions API. The API was extended with:
    - negative checks: `doesNotExtendClass`, `doesNotImplementInterface`, `hasNoDependencyTo` (for classes and packages) and `hasNoAssociationTo`;
    - `hasAggregationTo` and `hasNoAggregationTo`;
    - `assertThatClassifier`, which finds a class, an interface or an enum;
    - clearer messages when a class, an interface or a package is not in the model;
    - a first rule over the whole model, `everyClassExtendsAtMostOneClass`.

  Known limits of the parser are kept as `@Disabled` tests, ready for the day they are fixed. ([#51](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/51))
- **Expected dependencies.** Each test project has the list of the class and package dependencies that the parser must find, in `src/test/resources/expected/<project>/`, one `source -> target` per line. `ExpectedDependenciesGenerator` writes these lists with `jdeps` from the compiled classes; it is run by hand, and its output is checked by hand before a commit. `ExpectedDependenciesTest` fails with the list of the dependencies that the parser does not find. A new fixture, `DependencySamples`, has one class for each way a class can use another. ([#63](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/63))
- Every fix above came with its own tests. 

### Code style

- **Spotless.** The whole code was formatted once with Spotless (google-java-format, AOSP style), so the `Spotless` step of the CI passes. `./mvnw spotless:apply` formats the code before a commit. ([#60](https://github.com/DAINTINESS-Group/ObjectOrientedArchitectureDiagrammer/pull/60))

### Known limitations

- **Parser**
    - An inner class that extends another inner class of the same outer class gets no arc. The AST log reports it as `MISSED`.
    - There is no composition, and aggregation is found only for some collections, and sometimes for types that only look like collections.
    - A dependency is not found when the source does not name the class, e.g. through a chained call `a.getB().run()` or a lambda parameter, because the parser has no symbol solver. Such dependencies are comments in the expected files. In `Util.help()`, `Util` is taken for a class because it starts with a capital letter.
- **Packages**
  - The map of `createClassPackages` is not used by the app yet.
  - The same package in two source folders, e.g. in `src/main/java` and `src/test/java`, gets the same short name twice when both are in one package diagram.
  - The `target` folder of Maven is shown in the project tree, with copies of the source folders.
- **Outputs**
    - yEd has no ⊕, so GraphML shows an empty circle.
    - In the GUI, the diamond of an aggregation is never drawn.