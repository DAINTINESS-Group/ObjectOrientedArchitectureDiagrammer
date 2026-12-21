package gr.uoi.ooad.parser.ast;

import static org.junit.jupiter.api.Assertions.assertTrue;

import gr.uoi.ooad.utils.ExpectedDependencies;
import gr.uoi.ooad.utils.ExpectedDependencies.Project;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Checks that the parser finds every dependency that is written in the expected files of each test
 * project (src/test/resources/expected). It does not fail when the parser finds more.
 */
class ExpectedDependenciesTest {

    @ParameterizedTest
    @EnumSource(Project.class)
    void everyExpectedClassDependencyIsFoundTest(Project project) {
        Set<String> found = ExpectedDependencies.parse(project).classDependencies();

        assertAllFound(project, ExpectedDependencies.CLASS_DEPENDENCIES, found);
    }

    @ParameterizedTest
    @EnumSource(Project.class)
    void everyExpectedPackageDependencyIsFoundTest(Project project) {
        Set<String> found = ExpectedDependencies.parse(project).packageDependencies();

        assertAllFound(project, ExpectedDependencies.PACKAGE_DEPENDENCIES, found);
    }

    private static void assertAllFound(Project project, String fileName, Set<String> found) {
        List<String> expected =
                ExpectedDependencies.readExpected(project.expectedPath().resolve(fileName));
        List<String> missing = expected.stream().filter(line -> !found.contains(line)).toList();

        assertTrue(
                missing.isEmpty(),
                project.folder
                        + "/"
                        + fileName
                        + ": the parser does not find\n"
                        + String.join("\n", missing));
    }
}
