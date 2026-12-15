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

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidationError Tests")
public class ValidationErrorTest {

    @Nested
    @DisplayName("Creation and Basic Properties")
    public class BasicPropertiesTests {

        @Test
        @DisplayName("Should initialize properties correctly")
        public void testConstructorAndGetters() {
            ValidationError err = new ValidationError(
                    ErrorCode.E001,
                    "The OCFL Object Root must not contain files...",
                    "https://ocfl.io/1.1/spec/validation-codes.html#E001",
                    "extra details",
                    "object root",
                    OcflVersion.V1_1
            );

            assertThat(err.getCode()).isEqualTo(ErrorCode.E001);
            assertThat(err.getDescription()).isEqualTo("The OCFL Object Root must not contain files...");
            assertThat(err.getRef()).isEqualTo("https://ocfl.io/1.1/spec/validation-codes.html#E001");
            assertThat(err.getDescription2()).isEqualTo("extra details");
            assertThat(err.getContext()).isEqualTo("object root");
            assertThat(err.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(err.isError()).isTrue();
            assertThat(err.isWarning()).isFalse();
        }

        @Test
        @DisplayName("Should handle null values gracefully")
        public void testNullSafety() {
            ValidationError err = new ValidationError(null, null, null, null, null, null);
            assertThat(err.getCode()).isEqualTo(ErrorCode.E000);
            assertThat(err.getDescription()).isEmpty();
            assertThat(err.getRef()).isEmpty();
            assertThat(err.getDescription2()).isEmpty();
            assertThat(err.getContext()).isEmpty();
            assertThat(err.getVersion()).isEqualTo(OcflVersion.DEFAULT);
        }
    }

    @Nested
    @DisplayName("Immutability and Modification Methods")
    public class ModificationTests {

        @Test
        @DisplayName("Should append description immutably with formatting")
        public void testAppendDescription() {
            ValidationError base = new ValidationError(ErrorCode.E001, "desc", "ref", OcflVersion.V1_1);
            assertThat(base.getDescription2()).isEmpty();

            ValidationError step1 = base.appendDescription("found file: %s", "test.txt");
            assertThat(base.getDescription2()).isEmpty();
            assertThat(step1.getDescription2()).isEqualTo("found file: test.txt");

            ValidationError step2 = step1.appendDescription("size=%d bytes", 1024);
            assertThat(step2.getDescription2()).isEqualTo("found file: test.txt size=1024 bytes");

            // Empty or null append should return the same instance
            assertThat(step2.appendDescription("")).isSameAs(step2);
            assertThat(step2.appendDescription(null)).isSameAs(step2);
        }

        @Test
        @DisplayName("Should append context immutably with formatting")
        public void testAppendContext() {
            ValidationError base = new ValidationError(ErrorCode.E001, "desc", "ref", OcflVersion.V1_1);
            assertThat(base.getContext()).isEmpty();

            ValidationError step1 = base.appendContext("object root");
            assertThat(base.getContext()).isEmpty();
            assertThat(step1.getContext()).isEqualTo("object root");

            ValidationError step2 = step1.appendContext("v1/content");
            assertThat(step2.getContext()).isEqualTo("object root v1/content");

            // Empty or null append should return the same instance
            assertThat(step2.appendContext("")).isSameAs(step2);
            assertThat(step2.appendContext(null)).isSameAs(step2);
        }

        @Test
        @DisplayName("Should create updated instances with with methods")
        public void testWithMethods() {
            ValidationError base = new ValidationError(ErrorCode.E001, "desc", "ref", OcflVersion.V1_1);

            ValidationError withDesc = base.withDescription2("new desc");
            assertThat(withDesc.getDescription2()).isEqualTo("new desc");

            ValidationError withCtx = base.withContext("storage root");
            assertThat(withCtx.getContext()).isEqualTo("storage root");

            ValidationError withVer = base.withVersion(OcflVersion.V1_0);
            assertThat(withVer.getVersion()).isEqualTo(OcflVersion.V1_0);
        }
    }

    @Nested
    @DisplayName("Formatting and Output")
    public class FormattingTests {

        @Test
        @DisplayName("Should format error message matching specification")
        public void testErrorMessageFormat() {
            ValidationError err = new ValidationError(
                    ErrorCode.E001,
                    "Invalid file",
                    "https://ocfl.io/1.1/spec/validation-codes.html#E001",
                    "bad.file",
                    "object root",
                    OcflVersion.V1_1
            );

            assertThat(err.getMessage())
                    .isEqualTo("Error #E001 [object root] Invalid file (https://ocfl.io/1.1/spec/validation-codes.html#E001) [bad.file]");
            assertThat(err.toString()).isEqualTo(err.getMessage());
        }

        @Test
        @DisplayName("Should format warning message matching specification (with double space after context)")
        public void testWarningMessageFormat() {
            ValidationError warn = new ValidationError(
                    ErrorCode.W001,
                    "Zero padding warning",
                    "https://ocfl.io/1.1/spec/validation-codes.html#W001",
                    "found v01",
                    "object root",
                    OcflVersion.V1_1
            );

            assertThat(warn.getMessage())
                    .isEqualTo("Warning #W001 [object root]  Zero padding warning (https://ocfl.io/1.1/spec/validation-codes.html#W001) [found v01]");
            assertThat(warn.toString()).isEqualTo(warn.getMessage());
        }

        @Test
        @DisplayName("Should generate correct detail strings for versions")
        public void testDetailString() {
            ValidationError err11 = new ValidationError(ErrorCode.E001, "desc", "ref", OcflVersion.V1_1);
            assertThat(err11.getDetailString()).isEqualTo("ocfl11.E001");

            ValidationError err10 = new ValidationError(ErrorCode.E001, "desc", "ref", OcflVersion.V1_0);
            assertThat(err10.getDetailString()).isEqualTo("ocfl10.E001");
        }
    }
}
