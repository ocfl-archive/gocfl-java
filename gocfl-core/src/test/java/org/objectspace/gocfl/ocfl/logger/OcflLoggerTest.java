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
package org.objectspace.gocfl.ocfl.logger;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.logger.impl.Slf4jOcflLogger;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OcflLogger Tests")
public class OcflLoggerTest {

    @Nested
    @DisplayName("Slf4jOcflLogger Basic & Context Tests")
    public class Slf4jLoggerTests {

        @Test
        @DisplayName("Should initialize with default version and empty context")
        public void testInitialization() {
            OcflLogger logger = OcflLogger.getLogger(OcflLoggerTest.class);
            assertThat(logger.getVersion()).isEqualTo(OcflVersion.DEFAULT);
            assertThat(logger.getContext()).isEmpty();
            assertThat(logger.isValid()).isTrue();
            assertThat(logger.hasErrors()).isFalse();
            assertThat(logger.hasWarnings()).isFalse();
        }

        @Test
        @DisplayName("Should immutably add context attributes")
        public void testWithContext() {
            OcflLogger logger1 = OcflLogger.getLogger("test.logger");
            OcflLogger logger2 = logger1.with("objectId", "urn:obj1").with("version", "v1").with("count", 42);

            assertThat(logger1.getContext()).isEmpty();
            assertThat(logger2.getContext()).containsEntry("objectId", "urn:obj1")
                                           .containsEntry("version", "v1")
                                           .containsEntry("count", "42");
        }

        @Test
        @DisplayName("Should update version and preserve validation status")
        public void testWithVersion() {
            OcflLogger logger1 = OcflLogger.getLogger("test.logger", OcflVersion.V1_0);
            assertThat(logger1.getVersion()).isEqualTo(OcflVersion.V1_0);

            OcflLogger logger2 = logger1.withVersion(OcflVersion.V1_1);
            assertThat(logger2.getVersion()).isEqualTo(OcflVersion.V1_1);

            logger1.validationError(ErrorCode.E001, "Error in v1.0");
            assertThat(logger2.getValidationErrors()).hasSize(1);
            assertThat(logger2.isValid()).isFalse();
        }

        @Test
        @DisplayName("Should log standard messages without throwing exceptions")
        public void testStandardLogging() {
            OcflLogger logger = OcflLogger.getLogger(OcflLoggerTest.class)
                                          .with("objectId", "urn:test:123");

            logger.trace("Trace message with %s", "param");
            logger.debug("Debug message with {}", "placeholder");
            logger.info("Info message: simple text");
            logger.warn("Warn message: count = %d", 10);
            logger.error("Error message: critical fault");
            logger.error("Error with exception", new RuntimeException("Test exception"));
            logger.error(new IllegalArgumentException("Arg fault"), "Error with cause and %s", "arg");
        }

        @Test
        @DisplayName("Should correctly format messages using formatMessage helper")
        public void testFormatMessage() {
            assertThat(Slf4jOcflLogger.formatMessage(null)).isEqualTo("");
            assertThat(Slf4jOcflLogger.formatMessage("Hello")).isEqualTo("Hello");
            assertThat(Slf4jOcflLogger.formatMessage("Hello %s %d", "world", 100)).isEqualTo("Hello world 100");
            assertThat(Slf4jOcflLogger.formatMessage("User {} logged in with id {}", "Alice", 123)).isEqualTo("User Alice logged in with id 123");
        }
    }

    @Nested
    @DisplayName("Validation Tracking Tests")
    public class ValidationTrackingTests {

        @Test
        @DisplayName("Should track validation errors and look up official specifications")
        public void testValidationErrorTracking() {
            OcflLogger logger = OcflLogger.getLogger("test.validation", OcflVersion.V1_1);

            logger.validationError(ErrorCode.E001, "Object root missing inventory: %s", "inventory.json");

            assertThat(logger.isValid()).isFalse();
            assertThat(logger.hasErrors()).isTrue();
            assertThat(logger.hasWarnings()).isFalse();

            List<ValidationError> errors = logger.getValidationErrors();
            assertThat(errors).hasSize(1);
            ValidationError err = errors.get(0);
            assertThat(err.getCode()).isEqualTo(ErrorCode.E001);
            assertThat(err.isError()).isTrue();
            assertThat(err.isWarning()).isFalse();
            assertThat(err.getContext()).contains("Object root missing inventory: inventory.json");
            assertThat(err.getDescription()).isNotBlank();
        }

        @Test
        @DisplayName("Should track warnings without marking status as invalid")
        public void testValidationWarningTracking() {
            OcflLogger logger = OcflLogger.getLogger("test.warning", OcflVersion.V1_1);

            logger.validationErrorWithContext(ErrorCode.W001, "storage root", "Storage root layout is not recommended");

            assertThat(logger.isValid()).isTrue();
            assertThat(logger.hasErrors()).isFalse();
            assertThat(logger.hasWarnings()).isTrue();

            List<ValidationError> errors = logger.getValidationErrors();
            assertThat(errors).hasSize(1);
            ValidationError warn = errors.get(0);
            assertThat(warn.getCode()).isEqualTo(ErrorCode.W001);
            assertThat(warn.isWarning()).isTrue();
            assertThat(warn.getContext()).isEqualTo("storage root");
            assertThat(warn.getDescription2()).isEqualTo("Storage root layout is not recommended");
        }

        @Test
        @DisplayName("Should clear validation errors")
        public void testClearValidationErrors() {
            OcflLogger logger = OcflLogger.getLogger("test.clear");
            logger.validationError(ErrorCode.E002, "Some error");
            assertThat(logger.isValid()).isFalse();

            logger.clearValidationErrors();
            assertThat(logger.isValid()).isTrue();
            assertThat(logger.getValidationErrors()).isEmpty();
        }
    }

    @Nested
    @DisplayName("NopOcflLogger Tests")
    public class NopLoggerTests {

        @Test
        @DisplayName("Should support no-op logging while tracking validation status")
        public void testNopLogger() {
            OcflLogger nop = OcflLogger.nop(OcflVersion.V1_0);

            nop.info("This info log will be discarded");
            nop.error("This error log will be discarded");

            assertThat(nop.isValid()).isTrue();

            nop.validationError(ErrorCode.E001, "Missing inventory file");
            assertThat(nop.isValid()).isFalse();
            assertThat(nop.getValidationErrors()).hasSize(1);

            OcflLogger child = nop.with("key", "val").withVersion(OcflVersion.V1_1);
            assertThat(child.getContext()).containsEntry("key", "val");
            assertThat(child.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(child.isValid()).isFalse();
        }
    }

    @Nested
    @DisplayName("Integration with Inventory, Manifest, and State")
    public class IntegrationTests {

        @Test
        @DisplayName("Should validate Inventory using OcflLogger")
        public void testInventoryValidation() {
            Inventory inv = Inventory.create("urn:example:obj1", OcflVersion.V1_1, DigestAlgorithm.SHA512);
            inv.newVersion("Initial commit", "Alice", "mailto:alice@example.org");
            OcflLogger logger = OcflLogger.nop(OcflVersion.V1_1);

            inv.validate(logger);

            assertThat(logger.getValidationStatus()).isNotNull();
            assertThat(logger.isValid()).isTrue();
        }

        @Test
        @DisplayName("Should validate Manifest and record issues in OcflLogger")
        public void testManifestValidation() {
            Manifest manifest = Manifest.create();
            manifest.addFile("v1/content/file1.txt", "abc12345");

            OcflLogger logger = OcflLogger.nop();
            manifest.validate(Map.of(), Set.of("def67890"), logger);

            assertThat(logger.hasErrors()).isTrue();
        }

        @Test
        @DisplayName("Should validate State and record missing manifest digest in OcflLogger")
        public void testStateValidation() {
            State state = State.create();
            state.addFile("docs/readme.md", "hash999");

            OcflLogger logger = OcflLogger.nop();
            state.validate(null, Set.of("hash111"), logger);

            assertThat(logger.hasErrors()).isTrue();
        }
    }
}
