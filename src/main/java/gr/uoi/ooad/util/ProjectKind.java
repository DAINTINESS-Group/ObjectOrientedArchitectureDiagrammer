package gr.uoi.ooad.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

public enum ProjectKind {
    SOURCE_FILE,
    CLASS_FILE;

    public static ProjectKind of(Path folder) {
        try (Stream<Path> paths = Files.walk(folder)) {
            if (paths.anyMatch(p -> p.toString().endsWith(".java"))) {
                return SOURCE_FILE;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return CLASS_FILE;
    }
}
