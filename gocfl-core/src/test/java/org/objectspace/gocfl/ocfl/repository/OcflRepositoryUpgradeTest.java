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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OcflRepository Transparent Version Upgrade ('Upgrade on Write') Tests")
public class OcflRepositoryUpgradeTest {

    @Test
    @DisplayName("Transparently upgrades OCFL 1.0 object to OCFL 1.1 when upgradeObjectsOnWrite is enabled")
    public void testUpgradeOnWriteEnabled(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("upgrade-repo");

        // 1. Create a Storage Root with default OCFL 1.1
        StorageRoot storageRoot = Ocfl.initStorageRoot(repoPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        // 2. Bootstrap an initial OCFL 1.0 object manually in this storage root
        String objId = "item-legacy-001";
        String relFolder = storageRoot.idToFolder(objId);
        WritableFileSystem objFS = FileSystemUtils.subWrite(storageRoot.getWriteFS(), relFolder);

        OcflObject legacyObj = Ocfl.initObject(objFS, OcflVersion.V1_0, objId, DigestAlgorithm.SHA512, null, null, null);
        try (VersionWriter writer = legacyObj.startUpdate("v1 initial in OCFL 1.0", "Legacy Author", "legacy@example.org")) {
            writer.addData("Legacy content v1", "content.txt");
        }
        storageRoot.setModified();

        // Verify initial state: object root has 0=ocfl_object_1.0 and inventory type 1.0
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.0")).isTrue();
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.1")).isFalse();
        String rootInvV1 = FileSystemUtils.readString(objFS, "inventory.json");
        assertThat(rootInvV1).contains("https://ocfl.io/1.0/spec/#inventory");
        String v1Inv = FileSystemUtils.readString(objFS, "v1/inventory.json");
        assertThat(v1Inv).contains("https://ocfl.io/1.0/spec/#inventory");

        // 3. Create repository with upgradeObjectsOnWrite = true
        OcflRepository repo = OcflRepository.builder()
                .withStorageRoot(storageRoot)
                .withDefaultVersion(OcflVersion.V1_1)
                .withUpgradeObjectsOnWrite(true)
                .build();

        assertThat(repo.isUpgradeObjectsOnWrite()).isTrue();

        // Check describeObject before update reflects 1.0
        ObjectDetails detailsBefore = repo.describeObject(objId);
        assertThat(detailsBefore.ocflVersion()).isEqualTo(OcflVersion.V1_0);
        assertThat(detailsBefore.headVersion()).isEqualTo(VersionNumber.of(1));

        // 4. Update the object (create v2)
        repo.updateObject(objId, VersionInfo.of("v2 upgrade to OCFL 1.1", "Modern Author", "modern@example.org"), updater -> {
            updater.addData("Modernized content v2", "content.txt");
            updater.addData("Extra metadata", "meta.json");
        });

        // 5. Verify upgraded state:
        // - Root namaste is now 0=ocfl_object_1.1
        // - Old 0=ocfl_object_1.0 is removed
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.1")).isTrue();
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.0")).isFalse();
        assertThat(FileSystemUtils.readString(objFS, "0=ocfl_object_1.1").trim()).isEqualTo("ocfl_object_1.1");

        // - Root inventory is updated to 1.1 spec
        String rootInvV2 = FileSystemUtils.readString(objFS, "inventory.json");
        assertThat(rootInvV2).contains("https://ocfl.io/1.1/spec/#inventory");

        // - v2 inventory has 1.1 spec
        String v2Inv = FileSystemUtils.readString(objFS, "v2/inventory.json");
        assertThat(v2Inv).contains("https://ocfl.io/1.1/spec/#inventory");

        // - Historical v1 inventory remains strictly untouched as 1.0 (spec conformance!)
        String v1InvAfter = FileSystemUtils.readString(objFS, "v1/inventory.json");
        assertThat(v1InvAfter).contains("https://ocfl.io/1.0/spec/#inventory");

        // - describeObject now reports OCFL 1.1 and Head = v2
        ObjectDetails detailsAfter = repo.describeObject(objId);
        assertThat(detailsAfter.ocflVersion()).isEqualTo(OcflVersion.V1_1);
        assertThat(detailsAfter.headVersion()).isEqualTo(VersionNumber.of(2));
        assertThat(detailsAfter.hasFile("meta.json")).isTrue();

        // 6. Validate object against OCFL specification
        ValidationStatus valStatus = repo.validateObject(objId);
        assertThat(valStatus.getErrors()).isEmpty();
        assertThat(valStatus.isValid()).isTrue();
    }

    @Test
    @DisplayName("Preserves existing OCFL 1.0 version when upgradeObjectsOnWrite is disabled")
    public void testUpgradeOnWriteDisabled(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("no-upgrade-repo");

        StorageRoot storageRoot = Ocfl.initStorageRoot(repoPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        String objId = "item-legacy-002";
        String relFolder = storageRoot.idToFolder(objId);
        WritableFileSystem objFS = FileSystemUtils.subWrite(storageRoot.getWriteFS(), relFolder);

        OcflObject legacyObj = Ocfl.initObject(objFS, OcflVersion.V1_0, objId, DigestAlgorithm.SHA512, null, null, null);
        try (VersionWriter writer = legacyObj.startUpdate("v1 initial in OCFL 1.0", "Legacy Author", "legacy@example.org")) {
            writer.addData("Legacy content v1", "content.txt");
        }
        storageRoot.setModified();

        // Create repository with upgradeObjectsOnWrite = false (default)
        OcflRepository repo = OcflRepository.builder()
                .withStorageRoot(storageRoot)
                .withDefaultVersion(OcflVersion.V1_1)
                .withUpgradeObjectsOnWrite(false)
                .build();

        assertThat(repo.isUpgradeObjectsOnWrite()).isFalse();

        // Update the object
        repo.updateObject(objId, VersionInfo.of("v2 keep OCFL 1.0", "Author", "author@example.org"), updater -> {
            updater.addData("Still OCFL 1.0 content", "content.txt");
        });

        // Verify that object remains OCFL 1.0
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.0")).isTrue();
        assertThat(FileSystemUtils.exists(objFS, "0=ocfl_object_1.1")).isFalse();

        String rootInv = FileSystemUtils.readString(objFS, "inventory.json");
        assertThat(rootInv).contains("https://ocfl.io/1.0/spec/#inventory");

        ObjectDetails details = repo.describeObject(objId);
        assertThat(details.ocflVersion()).isEqualTo(OcflVersion.V1_0);
        assertThat(details.headVersion()).isEqualTo(VersionNumber.of(2));

        ValidationStatus valStatus = repo.validateObject(objId);
        assertThat(valStatus.getErrors()).isEmpty();
        assertThat(valStatus.isValid()).isTrue();
    }
}
