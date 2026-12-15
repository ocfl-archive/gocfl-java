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

import org.objectspace.gocfl.ocfl.inventory.impl.DefaultInventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.InventoryV20;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Inventory Tests")
public class InventoryTest {

    private static final String INVENTORY_JSON_SAMPLE = """
            {
               "id": "https://example.org/objects/obj-123",
               "type": "https://ocfl.io/1.1/spec/#inventory",
               "digestAlgorithm": "sha512",
               "head": "v1",
               "contentDirectory": "content",
               "manifest": {
                  "1a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea": [
                     "v1/content/test.file1"
                  ],
                  "2a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea": [
                     "v1/content/test.file2"
                  ]
               },
               "versions": {
                  "v1": {
                     "created": "2026-12-13T12:00:00Z",
                     "message": "Initial version",
                     "user": {
                        "name": "Alice Smith",
                        "address": "mailto:alice@example.org"
                     },
                     "state": {
                        "1a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea": [
                           "test.file1"
                        ],
                        "2a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea": [
                           "test.file2"
                        ]
                     }
                  }
               },
               "fixity": {}
            }
            """;

    @Nested
    @DisplayName("Creation & Deserialization")
    public class CreationTests {

        @Test
        @DisplayName("Should parse valid OCFL 1.1 inventory from JSON")
        public void testParseValidJson() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);

            assertThat(inv.getId()).isEqualTo("https://example.org/objects/obj-123");
            assertThat(inv.getType()).isEqualTo("https://ocfl.io/1.1/spec/#inventory");
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(inv.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);
            assertThat(inv.getHead()).isEqualTo(VersionNumber.V1);
            assertThat(inv.getContentDirectory()).isEqualTo("content");
            assertThat(inv.getManifest().size()).isEqualTo(2);
            assertThat(inv.getVersions().size()).isEqualTo(1);

            ValidationStatus status = inv.validate();
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();
        }

        @Test
        @DisplayName("Should build inventory via programmatic API")
        public void testProgrammaticBuild() {
            Inventory inv = Inventory.create("urn:uuid:12345", OcflVersion.V1_1, DigestAlgorithm.SHA512);
            assertThat(inv.getId()).isEqualTo("urn:uuid:12345");
            assertThat(inv.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);

            inv.getVersions().newVersion("First commit", "Alice", "mailto:alice@example.com");

            String digest = "3a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea";
            inv.addFile(
                    List.of("sub/test.txt"),
                    inv.buildManifestName("sub/test.txt"),
                    Map.of(DigestAlgorithm.SHA512, digest)
            );

            assertThat(inv.getManifest().hasFile("v1/content/sub/test.txt")).isTrue();
            assertThat(inv.getVersions().getVersion(VersionNumber.V1).getState().getDigest("sub/test.txt")).isEqualTo(digest);

            ValidationStatus status = inv.validate();
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("File Addition & Iteration")
    public class FileOperationTests {

        @Test
        @DisplayName("Should add duplicate file with same checksum and different logical name")
        public void testAddDuplicateFile() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            String digest1 = "1a873f7ee602d253faa48a3fb64dde4202194611264f5f33541daaec4400a808c2100b90cda575c1f1a8b0465fa1f8d8c8c4336decd6845d26fbb904060937ea";

            inv.addFile(
                    List.of("add.file1"),
                    "v1/content/add.file1",
                    Map.of(DigestAlgorithm.SHA512, digest1)
            );

            assertThat(inv.getManifest().getFiles(digest1)).containsExactly("v1/content/test.file1", "v1/content/add.file1");
            assertThat(inv.getVersions().getVersion(VersionNumber.V1).getState().getDigest("add.file1")).isEqualTo(digest1);
        }

        @Test
        @DisplayName("Should iterate files across version state and manifest")
        public void testIterateFiles() throws Exception {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            List<String> collected = new ArrayList<>();

            inv.iterateFiles(VersionNumber.V1, (internalPaths, externalPaths, digest) -> {
                collected.add(externalPaths.get(0) + " -> " + internalPaths.get(0));
            });

            assertThat(collected).hasSize(2);
            assertThat(collected).contains("test.file1 -> v1/content/test.file1");
            assertThat(collected).contains("test.file2 -> v1/content/test.file2");
        }
    }

    @Nested
    @DisplayName("Validation Rules")
    public class ValidationTests {

        @Test
        @DisplayName("Should report error when object ID is missing (E036)")
        public void testMissingId() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            inv.setId("");

            ValidationStatus status = inv.validate();
            assertThat(status.hasCode(ErrorCode.E036)).isTrue();
        }

        @Test
        @DisplayName("Should warn when object ID is not a URI (W005)")
        public void testNonUriId() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            inv.setId("simple-plain-id-without-scheme");

            ValidationStatus status = inv.validate();
            assertThat(status.hasCode(ErrorCode.W005)).isTrue();
        }

        @Test
        @DisplayName("Should error on invalid content directory (E017)")
        public void testInvalidContentDirectory() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            inv.setContentDirectory("nested/dir");

            ValidationStatus status = inv.validate();
            assertThat(status.hasCode(ErrorCode.E017)).isTrue();
        }

        @Test
        @DisplayName("Should warn when using SHA-256 as primary algorithm (W004)")
        public void testSha256Warning() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            inv.setDigestAlgorithm(DigestAlgorithm.SHA256);

            ValidationStatus status = inv.validate();
            assertThat(status.hasCode(ErrorCode.W004)).isTrue();
        }
    }

    @Nested
    @DisplayName("Serialization & Digest Calculation")
    public class SerializationTests {

        @Test
        @DisplayName("Should calculate SHA-512 inventory checksum over serialized bytes")
        public void testInventoryDigest() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);
            String digest = inv.calculateInventoryDigest();

            assertThat(digest).isNotBlank();
            assertThat(digest).hasSize(128);
        }
    }

    @Nested
    @DisplayName("Polymorphic Deserialization & Versions (1.0, 1.1, 2.0)")
    public class PolymorphicTests {

        @Test
        @DisplayName("Should deserialize OCFL 1.0 inventory as InventoryV10")
        public void testDeserializeV10() {
            String jsonV10 = INVENTORY_JSON_SAMPLE.replace("https://ocfl.io/1.1/spec/#inventory", "https://ocfl.io/1.0/spec/#inventory");
            Inventory inv = Inventory.fromJson(jsonV10);

            assertThat(inv).isInstanceOf(InventoryV10.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_1_0);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V1_0);

            String summary = switch (inv) {
                case InventoryV10 v10 -> "v1.0:" + v10.getId();
                case InventoryV11 v11 -> "v1.1:" + v11.getId();
                case InventoryV20 v20 -> "v2.0:" + v20.getId();
                default -> "other";
            };
            assertThat(summary).isEqualTo("v1.0:https://example.org/objects/obj-123");
        }

        @Test
        @DisplayName("Should deserialize OCFL 1.1 inventory as InventoryV11")
        public void testDeserializeV11() {
            Inventory inv = Inventory.fromJson(INVENTORY_JSON_SAMPLE);

            assertThat(inv).isInstanceOf(InventoryV11.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_1_1);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V1_1);
        }

        @Test
        @DisplayName("Should deserialize OCFL 2.0 inventory as InventoryV20")
        public void testDeserializeV20() {
            String jsonV20 = INVENTORY_JSON_SAMPLE.replace("https://ocfl.io/1.1/spec/#inventory", "https://ocfl.io/2.0/spec/#inventory");
            Inventory inv = Inventory.fromJson(jsonV20);

            assertThat(inv).isInstanceOf(InventoryV20.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_2_0);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V2_0);
        }

        @Test
        @DisplayName("Should create correct version instances via factory methods")
        public void testFactoryCreation() {
            Inventory v10 = Inventory.create("urn:v10", OcflVersion.V1_0, DigestAlgorithm.SHA512);
            Inventory v11 = Inventory.create("urn:v11", OcflVersion.V1_1, DigestAlgorithm.SHA512);
            Inventory v20 = Inventory.create("urn:v20", OcflVersion.V2_0, DigestAlgorithm.SHA512);

            assertThat(v10).isInstanceOf(InventoryV10.class);
            assertThat(v11).isInstanceOf(InventoryV11.class);
            assertThat(v20).isInstanceOf(InventoryV20.class);
        }

        @Test
        @DisplayName("Should instantiate components via InventoryFactory")
        public void testInventoryFactory() {
            InventoryFactory factory = Inventory.factory(OcflVersion.V1_1);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V1_1);

            Inventory inv = factory.newInventory("urn:test", DigestAlgorithm.SHA512);
            assertThat(inv).isInstanceOf(InventoryV11.class);
            assertThat(inv.getId()).isEqualTo("urn:test");

            Versions versions = factory.newVersions();
            assertThat(versions).isNotNull();

            Version version = factory.newVersion(VersionNumber.V1);
            assertThat(version).isNotNull();

            User user = factory.newUser("Bob", "mailto:bob@example.com");
            assertThat(user.getName()).isEqualTo("Bob");
            assertThat(user.getAddress()).isEqualTo("mailto:bob@example.com");

            Manifest manifest = factory.newManifest();
            assertThat(manifest).isNotNull();

            Fixity fixity = factory.newFixity();
            assertThat(fixity).isNotNull();
        }
    }
}
