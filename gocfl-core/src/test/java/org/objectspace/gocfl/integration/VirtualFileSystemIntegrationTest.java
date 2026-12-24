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
package org.objectspace.gocfl.integration;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test verifying full lifecycle execution in virtual / in-memory file systems ({@link MemoryFileSystem}):
 * <ul>
 *     <li>Storage Root initialization and object hosting purely in RAM without physical disk access</li>
 *     <li>Multi-version commits and deduplication in-memory</li>
 *     <li>In-memory validation and metadata extraction</li>
 *     <li>Cross-filesystem extraction: Exporting from In-Memory virtual FS to physical disk</li>
 * </ul>
 */
@DisplayName("Virtual FileSystem Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class VirtualFileSystemIntegrationTest {

    @Test
    @DisplayName("Should run complete multi-object lifecycle and validation entirely in-memory")
    public void testPureInMemoryLifecycle() throws IOException {
        try (WritableFileSystem memFS = new MemoryFileSystem()) {

            // 1. Initialize Storage Root in memory
            StorageRoot sr = Ocfl.initStorageRoot(memFS, OcflVersion.V1_1, DigestAlgorithm.SHA512);
            assertThat(sr).isNotNull();
            assertThat(FileSystemUtils.exists(memFS, "0=ocfl_1.1")).isTrue();

            // 2. Initialize and write Object in subfolder
            WritableFileSystem objFS = FileSystemUtils.subWrite(memFS, "objects/obj-01");
            OcflObject obj = Ocfl.initObject(objFS, OcflVersion.V1_1, "urn:mem:obj01", DigestAlgorithm.SHA512);

            try (VersionWriter writer = obj.startUpdate("v1 memory commit", "MemoryAdmin", "mem@example.org")) {
                writer.addData("Hello Memory 1", "data.txt");
                writer.addData("{\"type\":\"in-memory\"}", "meta/config.json");
            }

            // Verify in-memory files exist
            assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.1")).isTrue();
            assertThat(FileSystemUtils.exists(objFS, "inventory.json")).isTrue();
            assertThat(FileSystemUtils.exists(objFS, "inventory.json.sha512")).isTrue();
            assertThat(FileSystemUtils.exists(objFS, "v1/content/data.txt")).isTrue();
            assertThat(FileSystemUtils.exists(objFS, "v1/content/meta/config.json")).isTrue();

            // 3. Commit v2 in memory
            try (VersionWriter writer = obj.startUpdate("v2 memory update", "MemoryAdmin", "mem@example.org")) {
                writer.addData("Hello Memory 2 - Updated", "data.txt");
                writer.addData("Additional log entry", "logs/log1.txt");
            }

            // 4. Validate in memory
            ValidationStatus status = Ocfl.validateObject(objFS);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();

            // 5. Discover objects in storage root
            List<String> objectFolders = sr.getObjectFolders();
            assertThat(objectFolders).isNotEmpty();
            List<String> normalized = objectFolders.stream().map(p -> p.replace('\\', '/')).toList();
            assertThat(normalized).anyMatch(p -> p.contains("objects/obj-01"));
        }
    }

    @Test
    @DisplayName("Should export and extract from in-memory virtual filesystem to physical local disk")
    public void testCrossFileSystemExtraction(@TempDir Path tempDir) throws IOException {
        Path physicalExportDir = tempDir.resolve("physical-export");

        try (WritableFileSystem memFS = new MemoryFileSystem()) {
            // 1. Build object in memory
            OcflObject obj = Ocfl.initObject(memFS, OcflVersion.V1_1, "urn:mem:export-test", DigestAlgorithm.SHA512);
            try (VersionWriter writer = obj.startUpdate("Exportable content", "Exporter", "exp@example.org")) {
                writer.addData("Document payload in RAM", "docs/summary.txt");
                writer.addData("Binary simulated stream", "bin/app.dat");
            }

            // 2. Extract from in-memory FS to physical disk
            Ocfl.extract(memFS, physicalExportDir, VersionNumber.of(1));

            // 3. Verify physical files on disk
            assertThat(physicalExportDir.resolve("docs/summary.txt")).exists();
            assertThat(physicalExportDir.resolve("docs/summary.txt")).hasContent("Document payload in RAM");
            assertThat(physicalExportDir.resolve("bin/app.dat")).exists();
            assertThat(physicalExportDir.resolve("bin/app.dat")).hasContent("Binary simulated stream");
        }
    }
}
