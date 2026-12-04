package gr.uoi.ooad.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

public class PackagePrefixTest {
    @Test
    void prefixIsRemovedFromTheNameTest() {
        assertEquals(
                "gr.uoi.ooad.parser.ast",
                PackagePrefix.strip("src.main.java.gr.uoi.ooad.parser.ast", "src.main.java"));
    }

    @Test
    void nameWithoutThePrefixStaysTheSameTest() {
        assertEquals("lib.tools", PackagePrefix.strip("lib.tools", "src.main.java"));
    }

    @Test
    void prefixMustMatchWholeFoldersTest() {
        assertEquals("srcfoo.bar", PackagePrefix.strip("srcfoo.bar", "src"));
    }

    @Test
    void sourceFolderItselfBecomesEmptyTest() {
        assertEquals("", PackagePrefix.strip("src.main.java", "src.main.java"));
    }

    @Test
    void emptyPrefixChangesNothingTest() {
        assertEquals("src.main.java.gr", PackagePrefix.strip("src.main.java.gr", ""));
    }

    @Test
    void prefixIsWhatComesBeforeTheDeclaredPackageTest() {
        assertEquals(
                "src.main.java",
                PackagePrefix.suggest(
                        "src.main.java.gr.uoi.ooad.parser.ast", "gr.uoi.ooad.parser.ast"));
    }

    @Test
    void prefixOfAFixtureIsSuggestedTest() {
        assertEquals(
                "src.test.resources.BookstoreAdvancedV01.src",
                PackagePrefix.suggest(
                        "src.test.resources.BookstoreAdvancedV01.src.bookstore", "bookstore"));
    }

    @Test
    void noPrefixWhenTheFolderIsThePackageTest() {
        assertEquals("", PackagePrefix.suggest("gr.uoi.ooad", "gr.uoi.ooad"));
    }

    @Test
    void noPrefixWhenTheNamesDoNotMatchTest() {
        assertEquals("", PackagePrefix.suggest("src.foo", "bar"));
    }

    @Test
    void suggestionMatchesWholeFoldersTest() {
        assertEquals("", PackagePrefix.suggest("src.xbookstore", "bookstore"));
    }

    @Test
    void longestMatchingPrefixIsRemovedFirstTest() {
        assertEquals(
                "model",
                PackagePrefix.strip(
                        "src.test.resources.LatexEditor.src.model",
                        List.of("src", "src.test.resources.LatexEditor.src")));
    }

    @Test
    void eachNameLosesItsOwnPrefixTest() {
        assertEquals(
                "gr.uoi",
                PackagePrefix.strip(
                        "src.test.java.gr.uoi", List.of("src.main.java", "src.test.java")));
    }

    @Test
    void nameWithoutAnyPrefixStaysTheSameTest() {
        assertEquals("target.x", PackagePrefix.strip("target.x", List.of("src.main.java")));
    }

    @Test
    void chosenPrefixIsHiddenTest() {
        PackagePrefix.setChosen(List.of("src"));
        assertEquals("bookstore", PackagePrefix.display("src.bookstore"));
    }

    @Test
    void sourceFolderKeepsItsNameTest() {
        PackagePrefix.setChosen(List.of("src"));
        assertEquals("src", PackagePrefix.display("src"));
    }
}
