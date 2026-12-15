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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Metadata & Obfuscation Tests")
public class MetadataTest {

    private static class MockObfuscatable implements Obfuscatable {
        private final Map<String, Object> data = new HashMap<>();
        private final boolean shouldFail;

        public MockObfuscatable(boolean shouldFail) {
            this.shouldFail = shouldFail;
            this.data.put("secret", "123");
        }

        @Override
        public void obfuscate() throws Exception {
            if (shouldFail) {
                throw new RuntimeException("obfuscation failed");
            }
            data.clear();
            data.put("cleaned", true);
        }

        public Map<String, Object> getData() {
            return data;
        }
    }

    @Test
    @DisplayName("Should extract metadata from Inventory and obfuscate sensitive details")
    public void testMetadataExtractionAndObfuscation() throws Exception {
        Inventory inv = Inventory.fromJson("""
                {
                   "id": "https://example.org/objects/confidential-obj",
                   "type": "https://ocfl.io/1.1/spec/#inventory",
                   "digestAlgorithm": "sha512",
                   "head": "v2",
                   "manifest": {
                      "1a873f": [
                         "v1/content/secret_doc.pdf",
                         "v2/content/secret_doc.pdf"
                      ]
                   },
                   "versions": {
                      "v1": {
                         "created": "2026-12-13T12:00:00Z",
                         "message": "Sensitive message about client",
                         "user": {
                            "name": "Secret Agent",
                            "address": "mailto:agent@example.org"
                         },
                         "state": {
                            "1a873f": [
                               "financials/secret_doc.pdf"
                            ]
                         }
                      },
                      "v2": {
                         "created": "2026-12-13T13:00:00Z",
                         "message": "Another secret note",
                         "user": {
                            "name": "Secret Agent",
                            "address": "mailto:agent@example.org"
                         },
                         "state": {
                            "1a873f": [
                               "financials/secret_doc.pdf"
                            ]
                         }
                      }
                   }
                }
                """);

        Metadata meta = Metadata.fromInventory(inv);
        assertThat(meta.getId()).isEqualTo("https://example.org/objects/confidential-obj");
        assertThat(meta.getVersions()).hasSize(2);
        assertThat(meta.getFiles()).containsKey("1a873f");

        // Add custom obfuscatable extension
        MockObfuscatable mockExt = new MockObfuscatable(false);
        meta.getFiles().get("1a873f").getExtension().put("custom-ext", mockExt);
        meta.getFiles().get("1a873f").getExtension().put("unsupported-ext", Map.of("secret", "leak"));

        // Obfuscate
        meta.obfuscate();

        // ID should be replaced with random UUID
        assertThat(meta.getId()).doesNotContain("confidential-obj");
        assertThat(UUID.fromString(meta.getId())).isNotNull();

        // User and messages in all versions should be wiped
        for (VersionMetadata vm : meta.getVersions().values()) {
            assertThat(vm.getMessage()).isEmpty();
            assertThat(vm.getName()).isEmpty();
            assertThat(vm.getAddress()).isEmpty();
        }

        // File metadata keys should be UUIDs
        assertThat(meta.getFiles()).doesNotContainKey("1a873f");
        assertThat(meta.getFiles()).hasSize(1);

        FileMetadata obfuscatedFm = meta.getFiles().values().iterator().next();

        // Internal paths should keep v1/content/ prefix but replace filename with UUID
        for (String internalPath : obfuscatedFm.getInternalName()) {
            String[] parts = internalPath.split("/");
            assertThat(parts).hasSize(3);
            assertThat(parts[1]).isEqualTo("content");
            assertThat(UUID.fromString(parts[2])).isNotNull();
        }

        // Logical version names should be UUIDs
        for (List<String> logicalNames : obfuscatedFm.getVersionName().values()) {
            for (String name : logicalNames) {
                assertThat(UUID.fromString(name)).isNotNull();
            }
        }

        // Obfuscatable extension should be cleaned
        assertThat(obfuscatedFm.getExtension()).containsKey("custom-ext");
        assertThat(mockExt.getData()).containsEntry("cleaned", true);

        // Non-obfuscatable extension should be dropped
        assertThat(obfuscatedFm.getExtension()).doesNotContainKey("unsupported-ext");
    }

    @Test
    @DisplayName("Should throw exception when internal filename format is invalid during obfuscation")
    public void testInvalidInternalFilename() {
        Metadata meta = new Metadata();
        FileMetadata fm = new FileMetadata();
        fm.setInternalName(List.of("invalid_path_without_enough_slashes"));
        meta.getFiles().put("file1", fm);

        assertThatThrownBy(meta::obfuscate)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid version filename");
    }
}
