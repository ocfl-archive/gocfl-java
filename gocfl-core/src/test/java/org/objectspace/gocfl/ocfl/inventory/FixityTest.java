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

import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Fixity Tests")
public class FixityTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Nested
    @DisplayName("Fixity Operations")
    public class OperationTests {

        @Test
        @DisplayName("Should add and retrieve additional fixity checksums for physical files")
        public void testAddAndGet() {
            Fixity fixity = Fixity.create();
            assertThat(fixity.isEmpty()).isTrue();

            boolean added = fixity.addFile("v1/content/file.txt", Map.of(
                    DigestAlgorithm.SHA256, "sha256hash",
                    DigestAlgorithm.MD5, "md5hash"
            ));
            assertThat(added).isTrue();
            assertThat(fixity.isEmpty()).isFalse();

            Map<DigestAlgorithm, String> checksums = fixity.getDigests("v1/content/file.txt");
            assertThat(checksums)
                    .containsEntry(DigestAlgorithm.SHA256, "sha256hash")
                    .containsEntry(DigestAlgorithm.MD5, "md5hash");

            assertThat(fixity.getFiles(DigestAlgorithm.SHA256, "sha256hash"))
                    .containsExactly("v1/content/file.txt");
            assertThat(fixity.getAlgorithms())
                    .containsExactlyInAnyOrder(DigestAlgorithm.SHA256, DigestAlgorithm.MD5);
        }
    }

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should error when fixity references a file not present in the manifest (E026)")
        public void testFileNotInManifest() {
            Fixity fixity = Fixity.create();
            fixity.addFile("v1/content/missing_from_manifest.txt", DigestAlgorithm.MD5, "some_md5");

            Manifest manifest = Manifest.create();
            manifest.addFile("v1/content/other_file.txt", "some_sha512");

            ValidationStatus status = new ValidationStatus();
            fixity.validate(manifest, null, status);

            assertThat(status.hasCode(ErrorCode.E026)).isTrue();
        }
    }

    @Nested
    @DisplayName("JSON Serialization")
    public class JsonTests {

        @Test
        @DisplayName("Should serialize and deserialize fixity map")
        public void testJsonRoundtrip() throws Exception {
            Fixity fixity = Fixity.create();
            fixity.addFile("v1/content/data.bin", DigestAlgorithm.MD5, "d41d8cd98f00b204e9800998ecf8427e");

            String json = mapper.writeValueAsString(fixity);
            assertThat(json).contains("\"md5\":{\"d41d8cd98f00b204e9800998ecf8427e\":[\"v1/content/data.bin\"]}");

            Fixity deserialized = mapper.readValue(json, Fixity.class);
            assertThat(deserialized.getMap()).isEqualTo(fixity.getMap());
        }
    }
}
