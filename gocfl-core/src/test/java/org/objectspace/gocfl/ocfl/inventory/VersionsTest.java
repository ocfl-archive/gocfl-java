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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Versions Tests")
public class VersionsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Version History Operations")
    public class OperationTests {

        @Test
        @DisplayName("Should create successive versions carrying over state")
        public void testSuccessiveVersions() {
            Versions versions = Versions.create();
            assertThat(versions.isEmpty()).isTrue();

            // v1
            Version v1 = versions.newVersion("Initial commit", "Alice", "mailto:alice@example.com");
            VersionNumber vn1 = v1.getVersionNumber();
            assertThat(vn1.text()).isEqualTo("v1");
            versions.addFile("doc.txt", "digest_v1");

            assertThat(versions.size()).isEqualTo(1);
            assertThat(versions.getLatestVersionNumber()).isEqualTo(vn1);
            assertThat(versions.fileExists("doc.txt", "digest_v1")).isTrue();

            // v2
            Version v2 = versions.newVersion("Update document", "Bob", "mailto:bob@example.com");
            VersionNumber vn2 = v2.getVersionNumber();
            assertThat(vn2.text()).isEqualTo("v2");
            assertThat(versions.size()).isEqualTo(2);
            assertThat(versions.getLatestVersionNumber()).isEqualTo(vn2);

            // v2 should inherit doc.txt from v1
            assertThat(versions.getVersion(vn2).getState().getDigest("doc.txt")).isEqualTo("digest_v1");

            // Update in v2
            versions.addFile("doc.txt", "digest_v2");
            assertThat(versions.getVersion(vn1).getState().getDigest("doc.txt")).isEqualTo("digest_v1");
            assertThat(versions.getVersion(vn2).getState().getDigest("doc.txt")).isEqualTo("digest_v2");
        }
    }

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should error on version sequence gap (E010)")
        public void testSequenceGap() {
            Versions versions = Versions.create();
            versions.setVersion(VersionNumber.of(1), Version.create().withMessage("v1"));
            versions.setVersion(VersionNumber.of(3), Version.create().withMessage("v3")); // gap: missing v2

            ValidationStatus status = new ValidationStatus();
            versions.validate(status, Set.of());

            assertThat(status.hasCode(ErrorCode.E010)).isTrue();
        }

        @Test
        @DisplayName("Should error on inconsistent zero-padding (E011)")
        public void testInconsistentPadding() {
            Versions versions = Versions.create();
            versions.setVersion(VersionNumber.from("v001"), Version.create().withMessage("v1"));
            versions.setVersion(VersionNumber.from("v02"), Version.create().withMessage("v2")); // padding changed from 2 to 1

            ValidationStatus status = new ValidationStatus();
            versions.validate(status, Set.of());

            assertThat(status.hasCode(ErrorCode.E011)).isTrue();
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize versions history")
        public void testJsonRoundtrip() throws Exception {
            Versions versions = Versions.create();
            versions.newVersion("Initial release", "Alice", "mailto:alice@example.com");
            versions.addFile("file.txt", "hash1");

            String json = mapper.writeValueAsString(versions);
            assertThat(json).contains("\"v1\":");
            assertThat(json).contains("\"message\":\"Initial release\"");

            Versions deserialized = mapper.readValue(json, Versions.class);
            assertThat(deserialized.size()).isEqualTo(1);
            assertThat(deserialized.getVersion(VersionNumber.V1).getMessage()).isEqualTo("Initial release");
        }
    }
}
