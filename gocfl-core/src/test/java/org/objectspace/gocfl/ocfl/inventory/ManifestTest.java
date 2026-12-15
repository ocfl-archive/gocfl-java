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

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Manifest Tests")
public class ManifestTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Manifest Operations")
    public class OperationTests {

        @Test
        @DisplayName("Should add physical files and retrieve duplicate paths")
        public void testAddAndGet() {
            Manifest manifest = Manifest.create();
            assertThat(manifest.isEmpty()).isTrue();

            boolean added1 = manifest.addFile("v1/content/file1.txt", "digest1");
            boolean added2 = manifest.addFile("v1/content/file2.txt", "digest1");
            assertThat(added1).isTrue();
            assertThat(added2).isTrue();

            assertThat(manifest.getFiles("digest1")).containsExactly("v1/content/file1.txt", "v1/content/file2.txt");
            assertThat(manifest.getDuplicates("digest1")).hasSize(2);
            assertThat(manifest.getFilesFlat()).containsExactly("v1/content/file1.txt", "v1/content/file2.txt");
            assertThat(manifest.hasChecksum("digest1")).isTrue();
            assertThat(manifest.hasFile("v1/content/file1.txt")).isTrue();
        }
    }

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should error when manifest digest does not appear in any version state (E107)")
        public void testUnreferencedDigest() {
            Manifest manifest = Manifest.create();
            manifest.addFile("v1/content/orphan.txt", "orphan_digest");

            ValidationStatus status = new ValidationStatus();
            manifest.validate(null, Set.of("used_digest"), status);

            assertThat(status.hasCode(ErrorCode.E107)).isTrue();
        }

        @Test
        @DisplayName("Should error when manifest file has invalid checksum on disk (E092)")
        public void testDiskMismatch() {
            Manifest manifest = Manifest.create();
            manifest.addFile("v1/content/file.txt", "digest_a");

            ValidationStatus status = new ValidationStatus();
            Map<String, List<String>> diskContent = Map.of("digest_a", List.of("v1/content/different_file.txt"));
            manifest.validate(diskContent, Set.of("digest_a"), status);

            assertThat(status.hasCode(ErrorCode.E092)).isTrue();
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize manifest map")
        public void testJsonRoundtrip() throws Exception {
            Manifest manifest = Manifest.create();
            manifest.addFile("v1/content/test.file1", "1a873f");

            String json = mapper.writeValueAsString(manifest);
            assertThat(json).contains("\"1a873f\":[\"v1/content/test.file1\"]");

            Manifest deserialized = mapper.readValue(json, Manifest.class);
            assertThat(deserialized.getMap()).isEqualTo(manifest.getMap());
        }
    }
}
