/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.ocfl.validation;

import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidationErrors Catalog Tests")
public class ValidationErrorsTest {

    @Nested
    @DisplayName("Catalog Loading from JSON")
    public class CatalogLoadingTests {

        @Test
        @DisplayName("Should have loaded OCFL 1.0 validation errors and mappings from JSON")
        public void testOcfl10Loaded() {
            Map<ErrorCode, ValidationError> errors10 = ValidationErrors.OCFL_VALIDATION_ERRORS_1_0;
            assertThat(errors10).isNotNull().isNotEmpty();
            assertThat(errors10).containsKey(ErrorCode.E001);
            assertThat(errors10).containsKey(ErrorCode.W001);

            ValidationError e001 = errors10.get(ErrorCode.E001);
            assertThat(e001.getCode()).isEqualTo(ErrorCode.E001);
            assertThat(e001.getVersion()).isEqualTo(OcflVersion.V1_0);
            assertThat(e001.getRef()).contains("1.0/spec/validation-codes.html#E001");
            assertThat(e001.getDescription()).contains("The OCFL ObjectBase Root must not contain files");

            Map<ErrorCode, ErrorCode> mapping10 = ValidationErrors.OCFL_VALIDATION_ERROR_MAPPING_1_0;
            assertThat(mapping10).containsEntry(ErrorCode.E104, ErrorCode.E001);
        }

        @Test
        @DisplayName("Should have loaded OCFL 1.1 validation errors from JSON")
        public void testOcfl11Loaded() {
            Map<ErrorCode, ValidationError> errors11 = ValidationErrors.OCFL_VALIDATION_ERRORS_1_1;
            assertThat(errors11).isNotNull().isNotEmpty();
            assertThat(errors11).containsKey(ErrorCode.E001);
            assertThat(errors11).containsKey(ErrorCode.E104);
            assertThat(errors11).containsKey(ErrorCode.E112);
            assertThat(errors11).containsKey(ErrorCode.W016);

            ValidationError e001 = errors11.get(ErrorCode.E001);
            assertThat(e001.getCode()).isEqualTo(ErrorCode.E001);
            assertThat(e001.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(e001.getRef()).contains("1.1/spec/validation-codes.html#E001");

            ValidationError e104 = errors11.get(ErrorCode.E104);
            assertThat(e104.getCode()).isEqualTo(ErrorCode.E104);
            assertThat(e104.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(e104.getDescription()).contains("Version directory names MUST be constructed by prepending v");
        }
    }

    @Nested
    @DisplayName("Lookup and Resolution")
    public class LookupTests {

        @ParameterizedTest
        @CsvSource({
                "V1_0, E001, E001",
                "V1_1, E001, E001",
                "V1_1, E104, E104",
                "V1_0, E104, E001" // E104 maps to E001 in OCFL 1.0
        })
        @DisplayName("Should resolve error codes for specified version including mappings")
        public void testGetValidationError(String versionStr, String inputCodeStr, String expectedCodeStr) {
            OcflVersion version = OcflVersion.valueOf(versionStr);
            ErrorCode inputCode = ErrorCode.valueOf(inputCodeStr);
            ErrorCode expectedCode = ErrorCode.valueOf(expectedCodeStr);

            ValidationError err = ValidationErrors.getValidationError(version, inputCode);
            assertThat(err).isNotNull();
            assertThat(err.getCode()).isEqualTo(expectedCode);
        }

        @Test
        @DisplayName("Should return unknown error for unknown error code")
        public void testUnknownError() {
            ValidationError err = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.E000);
            assertThat(err.getCode()).isEqualTo(ErrorCode.E000);

            // Null code
            ValidationError nullErr = ValidationErrors.getValidationError(OcflVersion.V1_1, null);
            assertThat(nullErr.getCode()).isEqualTo(ErrorCode.E000);
            assertThat(nullErr.getDescription()).contains("unknown error null");
        }

        @Test
        @DisplayName("Should return unknown warning for unknown warning code")
        public void testUnknownWarning() {
            ValidationError warn = ValidationErrors.getValidationError(OcflVersion.V1_1, ErrorCode.W000);
            assertThat(warn.getCode()).isEqualTo(ErrorCode.W000);
            assertThat(warn.isWarning()).isTrue();
        }
    }
}
