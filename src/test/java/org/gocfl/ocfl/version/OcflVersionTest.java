package org.gocfl.ocfl.version;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("OcflVersion Tests")
public class OcflVersionTest {

    @Nested
    @DisplayName("Constants and Basic Properties")
    public class BasicPropertiesTests {

        @Test
        @DisplayName("Should have correct version strings and float representations")
        void testVersionValues() {
            assertThat(OcflVersion.V1_0.getVersion()).isEqualTo("1.0");
            assertThat(OcflVersion.V1_0.getFloatVersion()).isEqualTo(1.0);
            assertThat(OcflVersion.V1_0.toString()).isEqualTo("1.0");

            assertThat(OcflVersion.V1_1.getVersion()).isEqualTo("1.1");
            assertThat(OcflVersion.V1_1.getFloatVersion()).isEqualTo(1.1);
            assertThat(OcflVersion.V1_1.toString()).isEqualTo("1.1");

            assertThat(OcflVersion.V2_0.getVersion()).isEqualTo("2.0");
            assertThat(OcflVersion.V2_0.getFloatVersion()).isEqualTo(2.0);
            assertThat(OcflVersion.V2_0.toString()).isEqualTo("2.0");
        }

        @Test
        @DisplayName("Should match Go-compatible aliases")
        void testAliases() {
            assertThat(OcflVersion.V10).isSameAs(OcflVersion.V1_0);
            assertThat(OcflVersion.V11).isSameAs(OcflVersion.V1_1);
            assertThat(OcflVersion.V20).isSameAs(OcflVersion.V2_0);
            assertThat(OcflVersion.DEFAULT).isSameAs(OcflVersion.V1_1);
        }

        @Test
        @DisplayName("Should contain all versions in VALID_VERSIONS")
        void testValidVersionsList() {
            assertThat(OcflVersion.VALID_VERSIONS)
                    .containsExactly(OcflVersion.V1_1, OcflVersion.V1_0, OcflVersion.V2_0);
        }

        @Test
        @DisplayName("Should map float versions correctly")
        void testFloatVersionsMap() {
            assertThat(OcflVersion.FLOAT_VERSIONS)
                    .containsEntry(OcflVersion.V1_0, 1.0)
                    .containsEntry(OcflVersion.V1_1, 1.1)
                    .containsEntry(OcflVersion.V2_0, 2.0);
        }
    }

    @Nested
    @DisplayName("Validation")
    public class ValidationTests {

        @Test
        @DisplayName("Should validate enum instances correctly")
        void testIsValidVersionEnum() {
            assertThat(OcflVersion.isValidVersion(OcflVersion.V1_0)).isTrue();
            assertThat(OcflVersion.isValidVersion(OcflVersion.V1_1)).isTrue();
            assertThat(OcflVersion.isValidVersion(OcflVersion.V2_0)).isTrue();
            assertThat(OcflVersion.isValidVersion((OcflVersion) null)).isFalse();
        }

        @ParameterizedTest
        @ValueSource(strings = {"1.0", "1.1", "2.0", "v1.0", "v1.1", "V2.0", "ocfl_1.1"})
        @DisplayName("Should validate valid version strings")
        void testIsValidVersionStringTrue(String versionStr) {
            assertThat(OcflVersion.isValidVersion(versionStr)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "0.9", "3.0", "invalid", "1.1.0"})
        @DisplayName("Should reject invalid version strings")
        void testIsValidVersionStringFalse(String versionStr) {
            assertThat(OcflVersion.isValidVersion(versionStr)).isFalse();
            assertThat(OcflVersion.isValidVersion((String) null)).isFalse();
        }
    }

    @Nested
    @DisplayName("Comparison")
    public class ComparisonTests {

        @Test
        @DisplayName("Should compare versions using static less method")
        void testStaticLess() {
            assertThat(OcflVersion.less(OcflVersion.V1_0, OcflVersion.V1_1)).isTrue();
            assertThat(OcflVersion.less(OcflVersion.V1_1, OcflVersion.V2_0)).isTrue();
            assertThat(OcflVersion.less(OcflVersion.V1_0, OcflVersion.V2_0)).isTrue();

            assertThat(OcflVersion.less(OcflVersion.V1_1, OcflVersion.V1_0)).isFalse();
            assertThat(OcflVersion.less(OcflVersion.V2_0, OcflVersion.V1_1)).isFalse();
            assertThat(OcflVersion.less(OcflVersion.V1_1, OcflVersion.V1_1)).isFalse();

            assertThat(OcflVersion.less(null, OcflVersion.V1_1)).isFalse();
            assertThat(OcflVersion.less(OcflVersion.V1_1, null)).isFalse();
            assertThat(OcflVersion.less(null, null)).isFalse();
        }

        @Test
        @DisplayName("Should compare versions using instance methods")
        void testInstanceComparisons() {
            assertThat(OcflVersion.V1_0.isLessThan(OcflVersion.V1_1)).isTrue();
            assertThat(OcflVersion.V1_1.isGreaterThan(OcflVersion.V1_0)).isTrue();

            assertThat(OcflVersion.V1_1.isAtLeast(OcflVersion.V1_0)).isTrue();
            assertThat(OcflVersion.V1_1.isAtLeast(OcflVersion.V1_1)).isTrue();
            assertThat(OcflVersion.V1_0.isAtLeast(OcflVersion.V1_1)).isFalse();

            assertThat(OcflVersion.V1_0.compareTo(OcflVersion.V1_1)).isLessThan(0);
            assertThat(OcflVersion.V1_1.compareTo(OcflVersion.V1_0)).isGreaterThan(0);
            assertThat(OcflVersion.V1_1.compareTo(OcflVersion.V1_1)).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("Parsing and Factory Methods")
    public class ParsingTests {

        @ParameterizedTest
        @CsvSource({
                "1.0, V1_0",
                "1.1, V1_1",
                "2.0, V2_0",
                "v1.0, V1_0",
                "V1.1, V1_1",
                "ocfl_1.1, V1_1",
                "OCFL_1.0, V1_0"
        })
        @DisplayName("Should parse valid version strings with from and find")
        void testFindAndFrom(String input, String expectedEnumName) {
            OcflVersion expected = OcflVersion.valueOf(expectedEnumName);
            assertThat(OcflVersion.find(input)).contains(expected);
            assertThat(OcflVersion.from(input)).isEqualTo(expected);
        }

        @Test
        @DisplayName("Should return empty Optional for unknown version strings in find")
        void testFindInvalid() {
            assertThat(OcflVersion.find("invalid")).isEmpty();
            assertThat(OcflVersion.find(null)).isEmpty();
            assertThat(OcflVersion.find("")).isEmpty();
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException for unknown version strings in from")
        void testFromInvalid() {
            assertThatThrownBy(() -> OcflVersion.from("unknown"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unknown or unsupported OCFL version");
        }
    }

    @Nested
    @DisplayName("Namaste Filename Handling")
    public class NamasteTests {

        @Test
        @DisplayName("Should generate correct Namaste filenames")
        void testNamasteFileNames() {
            assertThat(OcflVersion.V1_0.getStorageRootNamasteFileName()).isEqualTo("0=ocfl_1.0");
            assertThat(OcflVersion.V1_1.getStorageRootNamasteFileName()).isEqualTo("0=ocfl_1.1");
            assertThat(OcflVersion.V2_0.getStorageRootNamasteFileName()).isEqualTo("0=ocfl_2.0");

            assertThat(OcflVersion.V1_0.getObjectNamasteFileName()).isEqualTo("0=ocfl_object_1.0");
            assertThat(OcflVersion.V1_1.getObjectNamasteFileName()).isEqualTo("0=ocfl_object_1.1");
            assertThat(OcflVersion.V2_0.getObjectNamasteFileName()).isEqualTo("0=ocfl_object_2.0");
        }

        @ParameterizedTest
        @CsvSource({
                "0=ocfl_1.0, V1_0",
                "0=ocfl_1.1, V1_1",
                "0=ocfl_2.0, V2_0"
        })
        @DisplayName("Should extract OcflVersion from storage root Namaste file")
        void testExtractFromStorageRootNamaste(String fileName, String expectedEnumName) {
            OcflVersion expected = OcflVersion.valueOf(expectedEnumName);
            assertThat(OcflVersion.extractFromStorageRootNamaste(fileName)).contains(expected);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0=ocfl_object_1.1", "0=ocfl_3.0", "0=ocfl_", "ocfl_1.1", "", "null"})
        @DisplayName("Should return empty Optional for invalid storage root Namaste filename")
        void testExtractFromStorageRootNamasteInvalid(String fileName) {
            String input = "null".equals(fileName) ? null : fileName;
            assertThat(OcflVersion.extractFromStorageRootNamaste(input)).isEmpty();
        }

        @ParameterizedTest
        @CsvSource({
                "0=ocfl_object_1.0, V1_0",
                "0=ocfl_object_1.1, V1_1",
                "0=ocfl_object_2.0, V2_0"
        })
        @DisplayName("Should extract OcflVersion from object Namaste file")
        void testExtractFromObjectNamaste(String fileName, String expectedEnumName) {
            OcflVersion expected = OcflVersion.valueOf(expectedEnumName);
            assertThat(OcflVersion.extractFromObjectNamaste(fileName)).contains(expected);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0=ocfl_1.1", "0=ocfl_object_3.0", "0=ocfl_object_", "", "null"})
        @DisplayName("Should return empty Optional for invalid object Namaste filename")
        void testExtractFromObjectNamasteInvalid(String fileName) {
            String input = "null".equals(fileName) ? null : fileName;
            assertThat(OcflVersion.extractFromObjectNamaste(input)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Embedded Specifications")
    public class SpecificationTests {

        @Test
        @DisplayName("Should have loaded embedded OCFL 1.0 and 1.1 specs")
        void testSpecsLoaded() {
            assertThat(OcflVersion.OCFL_SPEC_1_0)
                    .isNotNull()
                    .isNotEmpty()
                    .contains("Oxford Common File Layout Specification")
                    .contains("https://ocfl.io/1.0/spec/");

            assertThat(OcflVersion.OCFL_SPEC_1_1)
                    .isNotNull()
                    .isNotEmpty()
                    .contains("Oxford Common File Layout Specification")
                    .contains("https://ocfl.io/1.1/spec/");

            assertThat(OcflVersion.V1_0.getSpec()).contains(OcflVersion.OCFL_SPEC_1_0);
            assertThat(OcflVersion.V1_1.getSpec()).contains(OcflVersion.OCFL_SPEC_1_1);
            assertThat(OcflVersion.V2_0.getSpec()).isEmpty();

            assertThat(OcflVersion.SPECS)
                    .containsKeys(OcflVersion.V1_0, OcflVersion.V1_1)
                    .doesNotContainKey(OcflVersion.V2_0);
        }
    }
}
