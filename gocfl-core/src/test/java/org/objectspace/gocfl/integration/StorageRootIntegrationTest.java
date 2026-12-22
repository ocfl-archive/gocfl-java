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

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test for OCFL Storage Root management and multi-object hierarchy:
 * <ul>
 *     <li>Storage root initialization across OCFL 1.0, 1.1, and 2.0</li>
 *     <li>Creation of multiple OCFL objects across distinct directory levels and subhierarchies</li>
 *     <li>Recursive discovery of all object folders using {@link StorageRoot#getObjectFolders()}</li>
 *     <li>Loading and validating all discovered objects in the storage root</li>
 * </ul>
 */
@DisplayName("Storage Root Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class StorageRootIntegrationTest {

    @Test
    @DisplayName("Should initialize storage roots for OCFL 1.0, 1.1, and 2.0 with proper Namaste declarations")
    public void testStorageRootInitAllVersions(@TempDir Path tempDir) throws IOException {
        // OCFL 1.0 Storage Root
        Path root10 = tempDir.resolve("sr-10");
        StorageRoot sr10 = Ocfl.initStorageRoot(root10, OcflVersion.V1_0, DigestAlgorithm.SHA512);
        assertThat(sr10).isNotNull();
        assertThat(sr10.getVersion()).isEqualTo(OcflVersion.V1_0);
        assertThat(root10.resolve("0=ocfl_1.0")).exists();
        assertThat(Ocfl.detectStorageRootVersion(root10)).contains(OcflVersion.V1_0);

        // OCFL 1.1 Storage Root
        Path root11 = tempDir.resolve("sr-11");
        StorageRoot sr11 = Ocfl.initStorageRoot(root11, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        assertThat(sr11).isNotNull();
        assertThat(sr11.getVersion()).isEqualTo(OcflVersion.V1_1);
        assertThat(root11.resolve("0=ocfl_1.1")).exists();
        assertThat(Ocfl.detectStorageRootVersion(root11)).contains(OcflVersion.V1_1);

        // OCFL 2.0 Storage Root
        Path root20 = tempDir.resolve("sr-20");
        StorageRoot sr20 = Ocfl.initStorageRoot(root20, OcflVersion.V2_0, DigestAlgorithm.SHA256);
        assertThat(sr20).isNotNull();
        assertThat(sr20.getVersion()).isEqualTo(OcflVersion.V2_0);
        assertThat(root20.resolve("0=ocfl_2.0")).exists();
        assertThat(Ocfl.detectStorageRootVersion(root20)).contains(OcflVersion.V2_0);
    }

    @Test
    @DisplayName("Should manage multiple objects in hierarchy and discover them via getObjectFolders")
    public void testMultiObjectHierarchyAndDiscovery(@TempDir Path tempDir) throws IOException {
        Path rootDir = tempDir.resolve("main-storage-root");

        // 1. Initialize Storage Root
        StorageRoot storageRoot = Ocfl.initStorageRoot(rootDir, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        assertThat(storageRoot).isNotNull();

        // 2. Create 4 objects in different directory structures
        // Object 1: Direct child
        Path obj1Path = rootDir.resolve("obj-001");
        OcflObject obj1 = Ocfl.initObject(obj1Path, OcflVersion.V1_1, "urn:org:obj-001", DigestAlgorithm.SHA512);
        try (VersionWriter w = obj1.startUpdate("Obj 1 v1", "Admin", "admin@org.org")) {
            w.addData("Data of object 1", "data.txt");
        }

        // Object 2: In a subfolder
        Path obj2Path = rootDir.resolve("department_a").resolve("obj-002");
        OcflObject obj2 = Ocfl.initObject(obj2Path, OcflVersion.V1_1, "urn:org:obj-002", DigestAlgorithm.SHA512);
        try (VersionWriter w = obj2.startUpdate("Obj 2 v1", "Admin", "admin@org.org")) {
            w.addData("Data of object 2", "data.txt");
        }

        // Object 3: In a deeply nested folder
        Path obj3Path = rootDir.resolve("archives").resolve("2026").resolve("q4").resolve("obj-003");
        OcflObject obj3 = Ocfl.initObject(obj3Path, OcflVersion.V1_1, "urn:org:obj-003", DigestAlgorithm.SHA512);
        try (VersionWriter w = obj3.startUpdate("Obj 3 v1", "Admin", "admin@org.org")) {
            w.addData("Data of object 3", "data.txt");
        }

        // Object 4: Another sibling in department_a
        Path obj4Path = rootDir.resolve("department_a").resolve("obj-004");
        OcflObject obj4 = Ocfl.initObject(obj4Path, OcflVersion.V1_1, "urn:org:obj-004", DigestAlgorithm.SHA512);
        try (VersionWriter w = obj4.startUpdate("Obj 4 v1", "Admin", "admin@org.org")) {
            w.addData("Data of object 4", "data.txt");
        }

        // 3. Reload Storage Root from Disk
        StorageRoot loadedRoot = Ocfl.loadStorageRoot(rootDir);
        assertThat(loadedRoot).isNotNull();

        // 4. Discover Object Folders
        List<String> objectFolders = loadedRoot.getObjectFolders();
        assertThat(objectFolders).hasSize(4);

        // Normalize paths for cross-platform matching
        List<String> normalizedFolders = objectFolders.stream()
            .map(p -> p.replace('\\', '/').replaceAll("^\\./", ""))
            .toList();

        assertThat(normalizedFolders).containsExactlyInAnyOrder(
            "obj-001",
            "department_a/obj-002",
            "department_a/obj-004",
            "archives/2026/q4/obj-003"
        );

        // 5. Load and Validate each discovered object
        for (String relFolder : objectFolders) {
            Path targetObjectPath = rootDir.resolve(relFolder);

            Optional<OcflVersion> detectedVersion = Ocfl.detectObjectVersion(targetObjectPath);
            assertThat(detectedVersion).contains(OcflVersion.V1_1);

            OcflObject loadedObj = Ocfl.loadObject(targetObjectPath);
            assertThat(loadedObj).isNotNull();
            assertThat(loadedObj.getInventory()).isNotNull();
            assertThat(loadedObj.getInventory().getHead().number()).isEqualTo(1);

            ValidationStatus status = Ocfl.validateObject(targetObjectPath);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();
        }
    }
}
