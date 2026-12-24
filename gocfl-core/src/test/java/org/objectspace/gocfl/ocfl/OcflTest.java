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
package org.objectspace.gocfl.ocfl;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Ocfl Facade Tests")
public class OcflTest {

    @Nested
    @DisplayName("Version Detection")
    public class VersionDetectionTests {

        @Test
        @DisplayName("Should detect object version from Namaste file")
        void testDetectObjectVersion() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                FileSystemUtils.writeString(fs, "0=ocfl_object_1.1", "ocfl_object_1.1\n");
                Optional<OcflVersion> ver = Ocfl.detectObjectVersion(fs);
                assertThat(ver).contains(OcflVersion.V1_1);
            }
        }

        @Test
        @DisplayName("Should detect storage root version from Namaste file")
        void testDetectStorageRootVersion() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                FileSystemUtils.writeString(fs, "0=ocfl_1.1", "ocfl_1.1\n");
                Optional<OcflVersion> ver = Ocfl.detectStorageRootVersion(fs);
                assertThat(ver).contains(OcflVersion.V1_1);
            }
        }

        @Test
        @DisplayName("Should return empty when no Namaste file exists")
        void testDetectVersionEmpty() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                assertThat(Ocfl.detectObjectVersion(fs)).isEmpty();
                assertThat(Ocfl.detectStorageRootVersion(fs)).isEmpty();
            }
        }
    }

    @Nested
    @DisplayName("Storage Root Operations")
    public class StorageRootTests {

        @Test
        @DisplayName("Should initialize and load storage root in memory")
        void testInitAndLoadStorageRootInMemory() throws IOException {
            try (WritableFileSystem fs = new MemoryFileSystem()) {
                // 1. Initialize
                StorageRoot sr = Ocfl.initStorageRoot(fs, OcflVersion.V1_1, DigestAlgorithm.SHA512, null, null, OcflLogger.nop());
                assertThat(sr).isNotNull();
                assertThat(FileSystemUtils.exists(fs, "0=ocfl_1.1")).isTrue();

                // 2. Load
                StorageRoot loadedSr = Ocfl.loadStorageRoot(fs, null, null, OcflLogger.nop());
                assertThat(loadedSr).isNotNull();
                assertThat(loadedSr.getVersion()).isEqualTo(OcflVersion.V1_1);
            }
        }

        @Test
        @DisplayName("Should initialize and load storage root on local disk")
        void testInitAndLoadStorageRootOnDisk(@TempDir Path tempDir) throws IOException {
            Path rootPath = tempDir.resolve("my-storage-root");

            // 1. Initialize
            StorageRoot sr = Ocfl.initStorageRoot(rootPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);
            assertThat(sr).isNotNull();

            // 2. Detect Version
            Optional<OcflVersion> ver = Ocfl.detectStorageRootVersion(rootPath);
            assertThat(ver).contains(OcflVersion.V1_1);

            // 3. Load
            StorageRoot loadedSr = Ocfl.loadStorageRoot(rootPath);
            assertThat(loadedSr).isNotNull();
            assertThat(loadedSr.getVersion()).isEqualTo(OcflVersion.V1_1);
        }
    }

    @Nested
    @DisplayName("Object Lifecycle, Validation, and Extraction")
    public class ObjectLifecycleTests {

        @Test
        @DisplayName("Should initialize, mutate, validate, extract metadata and files")
        void testCompleteObjectWorkflowInMemory() throws IOException {
            try (WritableFileSystem objFS = new MemoryFileSystem();
                 WritableFileSystem exportFS = new MemoryFileSystem()) {

                // 1. Initialize Object
                OcflObject obj = Ocfl.initObject(objFS, OcflVersion.V1_1, "urn:example:doc001", DigestAlgorithm.SHA512, null, null, OcflLogger.nop());
                assertThat(obj).isNotNull();
                assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.1")).isTrue();

                // 2. Add files and commit v1
                try (VersionWriter writer = obj.startUpdate("Initial version commit", "Alice", "alice@example.com", false)) {
                    writer.addData("Hello OCFL Java".getBytes(StandardCharsets.UTF_8), "data/sample.txt", true, "", false, false);
                }

                assertThat(FileSystemUtils.exists(objFS, "inventory.json")).isTrue();
                assertThat(FileSystemUtils.exists(objFS, "inventory.json.sha512")).isTrue();
                assertThat(FileSystemUtils.exists(objFS, "v1/content/data/sample.txt")).isTrue();

                // 3. Load Object
                OcflObject loadedObj = Ocfl.loadObject(objFS, OcflLogger.nop());
                assertThat(loadedObj).isNotNull();
                assertThat(loadedObj.getInventory()).isNotNull();
                assertThat(loadedObj.getInventory().getId()).isEqualTo("urn:example:doc001");
                assertThat(loadedObj.getInventory().getHead().number()).isEqualTo(1);

                // 4. Validate Object
                ValidationStatus status = Ocfl.validateObject(objFS, OcflLogger.nop());
                assertThat(status.isValid()).isTrue();
                assertThat(status.getErrors()).isEmpty();

                // 5. Extract Metadata
                Metadata metadata = Ocfl.extractMetadata(objFS, OcflLogger.nop());
                assertThat(metadata).isNotNull();
                assertThat(metadata.getId()).isEqualTo("urn:example:doc001");
                assertThat(metadata.getVersions()).containsKey("v1");
                assertThat(metadata.getFiles()).isNotEmpty();
                var fileMeta = metadata.getFiles().values().iterator().next();
                assertThat(fileMeta.getVersionName().get("v1")).contains("data/sample.txt");

                // 6. Extract Files to Destination
                Ocfl.extract(objFS, exportFS, VersionNumber.of(1), true, "content", OcflLogger.nop());
                assertThat(FileSystemUtils.exists(exportFS, "data/sample.txt")).isTrue();
                assertThat(FileSystemUtils.readString(exportFS, "data/sample.txt")).isEqualTo("Hello OCFL Java");
            }
        }

        @Test
        @DisplayName("Should initialize, validate, and extract on local disk")
        void testObjectWorkflowOnDisk(@TempDir Path tempDir) throws IOException {
            Path objectPath = tempDir.resolve("sample-object");
            Path exportPath = tempDir.resolve("export-dir");

            // 1. Initialize
            OcflObject obj = Ocfl.initObject(objectPath, "urn:local:obj42", DigestAlgorithm.SHA512);
            assertThat(obj).isNotNull();

            // 2. Commit version
            try (VersionWriter writer = obj.startUpdate("First report version", "Bob", "bob@example.com", false)) {
                writer.addData("PDF-Data-Stream".getBytes(StandardCharsets.UTF_8), "report.pdf", true, "", false, false);
            }

            // 3. Detect version
            Optional<OcflVersion> ver = Ocfl.detectObjectVersion(objectPath);
            assertThat(ver).contains(OcflVersion.V1_1);

            // 4. Validate
            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();

            // 5. Metadata
            Metadata metadata = Ocfl.extractMetadata(objectPath);
            assertThat(metadata.getId()).isEqualTo("urn:local:obj42");

            // 6. Extract
            Ocfl.extract(objectPath, exportPath, VersionNumber.LATEST, false, "content", OcflLogger.nop());
            assertThat(exportPath.resolve("report.pdf")).exists();
        }
    }
}
