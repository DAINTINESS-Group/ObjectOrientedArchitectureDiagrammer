package gr.uoi.ooad.manager;

import gr.uoi.ooad.diagnostics.ParserDiagnostics;
import gr.uoi.ooad.model.diagram.ClassDiagram;
import gr.uoi.ooad.model.diagram.PackageDiagram;
import gr.uoi.ooad.model.graph.ClassifierVertex;
import gr.uoi.ooad.model.graph.PackageVertex;
import gr.uoi.ooad.parser.ast.ASTInterpreter;
import gr.uoi.ooad.parser.classfile.ClassFileInterpreter;
import gr.uoi.ooad.util.ProjectKind;
import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import proguard.io.ClassPathEntry;

public class Project {
    private final Path path;
    private ProjectKind interpreterType;

    public Project(Path path) {
        this.path = path;
    }

    /** Initializes the type of the interpreter based on the type of the input. */
    public void initialize() {
        File file = path.toFile();
        // Are we parsing from a directory?
        if (file.isDirectory()) {
            interpreterType = ProjectKind.of(path);
        } else {
            // If this is not a directory, then the entry must be one of the supported types.
            if (!isEntrySupported(file)) throw new IllegalStateException();
            interpreterType = ProjectKind.CLASS_FILE;
        }
    }

    public Collection<ClassifierVertex> createClassGraph(ClassDiagram classDiagram) {
        // Can happen if the given directory does not have any source
        // or class files or the project has not been initialized.
        if (interpreterType == null) throw new IllegalStateException();

        return switch (interpreterType) {
            case CLASS_FILE -> {
                ClassFileInterpreter interpreter = new ClassFileInterpreter();
                interpreter.parseProject(path);

                Set<ClassifierVertex> sinkVertices = new LinkedHashSet<>();
                Set<PackageVertex> packageVertices = new LinkedHashSet<>();
                interpreter.convertToGraph(sinkVertices, packageVertices);
                classDiagram.setSinkVertices(sinkVertices);

                yield sinkVertices;
            }
            case SOURCE_FILE -> {
                ASTInterpreter interpreter = new ASTInterpreter();
                interpreter.parseProject(path);

                interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());
                Collection<ClassifierVertex> sinkVertices = interpreter.getSinkVertices();
                classDiagram.setSinkVertices(sinkVertices);
                classDiagram.setDiagnosticLines(ParserDiagnostics.allLines(interpreter));

                yield sinkVertices;
            }
        };
    }

    public Collection<PackageVertex> createPackageGraph(PackageDiagram packageDiagram) {
        return switch (interpreterType) {
            case CLASS_FILE -> {
                ClassFileInterpreter interpreter = new ClassFileInterpreter();
                interpreter.parseProject(path);

                Set<ClassifierVertex> sinkVertices = new LinkedHashSet<>();
                Set<PackageVertex> packageVertices = new LinkedHashSet<>();
                interpreter.convertToGraph(sinkVertices, packageVertices);
                packageDiagram.setVertices(packageVertices);

                yield packageVertices;
            }
            case SOURCE_FILE -> {
                ASTInterpreter interpreter = new ASTInterpreter();
                interpreter.parseProject(path);

                interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());
                Collection<PackageVertex> vertices = interpreter.getVertices();
                packageDiagram.setVertices(vertices);

                yield vertices;
            }
        };
    }

    private static boolean isEntrySupported(File file) {
        ClassPathEntry entry = new ClassPathEntry(file, false);
        return entry.isJar()
                || entry.isAar()
                || entry.isApk()
                || entry.isDex()
                || entry.isZip()
                || entry.isAab()
                || entry.isEar()
                || entry.isJmod()
                || entry.isWar();
    }
}
