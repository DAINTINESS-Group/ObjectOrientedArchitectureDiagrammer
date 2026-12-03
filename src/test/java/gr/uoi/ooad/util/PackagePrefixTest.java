package gr.uoi.ooad.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class PackagePrefixTest {
    @Test
    void prefixIsRemovedFromTheNameTest() {
        assertEquals(
                "gr.uoi.ooad.parser.ast",
                PackagePrefix.strip("src.main.java.gr.uoi.ooad.parser.ast", "src.main.java"));
    }
}
