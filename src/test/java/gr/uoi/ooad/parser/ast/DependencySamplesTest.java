package gr.uoi.ooad.parser.ast;

import static gr.uoi.ooad.utils.assertions.UMLModelAssertions.given;

import gr.uoi.ooad.utils.PathTemplate.DependencySamples;
import java.util.Collections;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Each class of the DependencySamples project uses the classes of another package in one way only,
 * so that each test checks one way in which a class can depend on another.
 */
class DependencySamplesTest {

    private static ASTInterpreter interpreter;

    @BeforeAll
    static void parseDependencySamples() {
        interpreter = new ASTInterpreter();
        interpreter.parseProject(DependencySamples.SRC.path);
        interpreter.convertToGraph(Collections.emptyList(), Collections.emptyList());
    }

    @Test
    void fieldIsAnAssociationTest() {
        given(interpreter).assertThatClass("UsesField").hasAssociationTo("Target");
    }

    @Test
    void localVariableCreatedWithNewIsADependencyTest() {
        given(interpreter).assertThatClass("UsesLocalWithNew").hasDependencyTo("Target");
    }

    @Test
    void fieldOfAWildcardImportIsAnAssociationTest() {
        given(interpreter).assertThatClass("UsesWildcardImport").hasAssociationTo("Target");
    }

    @Test
    void staticMethodCallIsADependencyTest() {
        given(interpreter).assertThatClass("UsesStaticCall").hasDependencyTo("Util");
    }

    @Test
    void staticImportIsADependencyTest() {
        given(interpreter).assertThatClass("UsesStaticImport").hasDependencyTo("Util");
    }

    @Test
    void methodReferenceIsADependencyTest() {
        given(interpreter).assertThatClass("UsesMethodReference").hasDependencyTo("Util");
    }

    @Test
    void enumConstantIsADependencyTest() {
        given(interpreter).assertThatClass("UsesEnumConstant").hasDependencyTo("Color");
    }

    @Test
    void instanceofIsADependencyTest() {
        given(interpreter).assertThatClass("UsesInstanceof").hasDependencyTo("Target");
    }

    @Test
    void castIsADependencyTest() {
        given(interpreter).assertThatClass("UsesCast").hasDependencyTo("Target");
    }

    @Test
    void classLiteralIsADependencyTest() {
        given(interpreter).assertThatClass("UsesClassLiteral").hasDependencyTo("Target");
    }

    @Test
    void localVariableFromAMethodCallIsADependencyTest() {
        given(interpreter).assertThatClass("UsesLocalFromCall").hasDependencyTo("Target");
    }

    @Test
    void forEachVariableIsADependencyTest() {
        given(interpreter).assertThatClass("UsesForEachVariable").hasDependencyTo("Target");
    }

    @Test
    void packageUsedOnlyThroughStaticCallsIsADependencyTest() {
        given(interpreter)
                .assertThatPackage("DependencySamples.uses")
                .hasDependencyTo("DependencySamples.helper");
    }

    @Test
    void instanceOfInnerClassWrittenAsOuterDotInnerIsAssociationTest() {
        given(interpreter)
                .assertThatClass("UsesInnerClassInstanceof")
                .hasDependencyTo("Shape::Circle");
    }

    @Test
    void fieldOfAnInnerClassWrittenAsOuterDotInnerIsAnAssociation() {
        given(interpreter).assertThatClass("UsesInnerClassField").hasAssociationTo("Shape::Circle");
    }
}
