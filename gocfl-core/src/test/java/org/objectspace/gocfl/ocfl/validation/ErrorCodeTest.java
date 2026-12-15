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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ErrorCode Tests")
public class ErrorCodeTest {

    @Nested
    @DisplayName("Error vs Warning classification")
    public class ClassificationTests {

        @ParameterizedTest
        @ValueSource(strings = {"E000", "E001", "E042", "E112"})
        @DisplayName("Should identify error codes as errors")
        public void testIsError(String codeStr) {
            ErrorCode code = ErrorCode.from(codeStr);
            assertThat(code.isError()).isTrue();
            assertThat(code.isWarning()).isFalse();
            assertThat(code.getCode()).isEqualTo(codeStr);
            assertThat(code.toString()).isEqualTo(codeStr);
        }

        @ParameterizedTest
        @ValueSource(strings = {"W000", "W001", "W007", "W016"})
        @DisplayName("Should identify warning codes as warnings")
        public void testIsWarning(String codeStr) {
            ErrorCode code = ErrorCode.from(codeStr);
            assertThat(code.isWarning()).isTrue();
            assertThat(code.isError()).isFalse();
            assertThat(code.getCode()).isEqualTo(codeStr);
            assertThat(code.toString()).isEqualTo(codeStr);
        }
    }

    @Nested
    @DisplayName("Parsing and Lookup")
    public class LookupTests {

        @ParameterizedTest
        @CsvSource({
                "E001, E001",
                "e001, E001",
                "W005, W005",
                "w005, W005",
                " E104 , E104"
        })
        @DisplayName("Should parse and find codes case-insensitively with trimming")
        public void testFindValid(String input, String expected) {
            Optional<ErrorCode> found = ErrorCode.find(input);
            assertThat(found).isPresent();
            assertThat(found.get()).isEqualTo(ErrorCode.valueOf(expected));
            assertThat(ErrorCode.from(input)).isEqualTo(ErrorCode.valueOf(expected));
            assertThat(ErrorCode.isValidCode(input)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "E999", "X001", "INVALID", "null"})
        @DisplayName("Should handle invalid or unknown codes gracefully")
        public void testFindInvalid(String input) {
            String code = "null".equals(input) ? null : input;
            assertThat(ErrorCode.find(code)).isEmpty();
            assertThat(ErrorCode.isValidCode(code)).isFalse();
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when from() is called on unknown code")
        public void testFromInvalid() {
            assertThatThrownBy(() -> ErrorCode.from("E999"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unknown or unsupported OCFL error code: E999");
        }
    }
}
