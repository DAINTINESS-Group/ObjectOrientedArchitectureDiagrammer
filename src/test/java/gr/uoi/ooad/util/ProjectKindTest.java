package gr.uoi.ooad.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

public class ProjectKindTest {

    @Test
    void projectWithJavaAndClassFileIsSourceFileTest() {
        Path project = Path.of("src/test/resources/BicycleRaceV01");

        ProjectKind type = ProjectKind.of(project);
        assertEquals(ProjectKind.SOURCE_FILE, type);
    }

    @Test
    void projectWithOnlyClassFileIsClassFileTest() {
        Path project = Path.of("src/test/resources/BicycleRaceV01/bin");

        ProjectKind type = ProjectKind.of(project);
        assertEquals(ProjectKind.CLASS_FILE, type);
    }

    @Test
    void projectWithJavaAndJarFileIsSourceFileTest() {
        Path project = Path.of("src/test/resources/RestaurantWeeklyEvaluationV03");

        ProjectKind type = ProjectKind.of(project);
        assertEquals(ProjectKind.SOURCE_FILE, type);
    }
}
