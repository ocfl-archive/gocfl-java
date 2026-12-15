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
package org.objectspace.gocfl.cli;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit and integration tests for the {@code update} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Update Command Tests")
public class UpdateCommandTest {

    @Test
    @DisplayName("Should successfully update an existing object with a new version (v2)")
    public void testUpdateExistingObject(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcV1 = tempDir.resolve("src-v1");
        Path srcV2 = tempDir.resolve("src-v2");

        // 1. Create initial repo and object v1
        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("file1.txt"), "Initial version 1 content.");

        String objectId = "obj-update-001";
        int createCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcV1.toString(),
                "-i", objectId,
                "-m", "Initial commit v1",
                "-u", "Author One",
                "-a", "mailto:author1@example.org"
        );
        assertThat(createCode).isEqualTo(0);

        // 2. Prepare Source v2
        Files.createDirectories(srcV2.resolve("sub"));
        Files.writeString(srcV2.resolve("file1.txt"), "Updated version 2 content.");
        Files.writeString(srcV2.resolve("sub/file2.txt"), "New file in v2.");

        // 3. Execute Update Command
        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                srcV2.toString(),
                "-i", objectId,
                "-m", "Second version update v2",
                "-u", "Author Two",
                "-a", "mailto:author2@example.org"
        );
        assertThat(updateCode).isEqualTo(0);

        // 4. Verify Object Structure & Versions
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.objectExists(objectId)).isTrue();

        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);

        assertThat(Files.exists(objPath.resolve("v1/content/file1.txt"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v2/content/file1.txt"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v2/content/sub/file2.txt"))).isTrue();

        // 5. Verify Metadata and Validation
        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getId()).isEqualTo(objectId);
        assertThat(metadata.getHead().toString()).isEqualTo("v2");
        assertThat(metadata.getVersions()).hasSize(2);
    }

    @Test
    @DisplayName("Should fail when attempting to update a non-existing object")
    public void testUpdateNonExistingObjectFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-missing");
        Path src = tempDir.resolve("src");

        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(src);
        Files.writeString(src.resolve("doc.txt"), "Content");

        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                src.toString(),
                "-i", "non-existent-obj",
                "-m", "Trying to update"
        );
        assertThat(updateCode).isEqualTo(1);
    }

    @Test
    @DisplayName("Should successfully update object from a single file source")
    public void testUpdateSingleFileSource(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-single");
        Path initialFile = tempDir.resolve("initial.txt");
        Path updatedFile = tempDir.resolve("updated.txt");

        Files.writeString(initialFile, "File v1");
        Files.writeString(updatedFile, "File v2 content");

        String objectId = "obj-single-file";

        // Create initial object
        int createCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                initialFile.toString(),
                "-i", objectId
        );
        assertThat(createCode).isEqualTo(0);

        // Update with single file
        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                updatedFile.toString(),
                "-i", objectId,
                "-m", "Updated single file"
        );
        assertThat(updateCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getHead().toString()).isEqualTo("v2");

        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();
    }

    @Test
    @DisplayName("Should support echo mode reflecting deletions")
    public void testUpdateWithEcho(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-echo");
        Path srcV1 = tempDir.resolve("src-echo-v1");
        Path srcV2 = tempDir.resolve("src-echo-v2");

        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("keep.txt"), "Keep this file");
        Files.writeString(srcV1.resolve("delete_me.txt"), "Delete this in v2");

        String objectId = "obj-echo-test";

        int createCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcV1.toString(),
                "-i", objectId
        );
        assertThat(createCode).isEqualTo(0);

        // v2 contains only keep.txt
        Files.createDirectories(srcV2);
        Files.writeString(srcV2.resolve("keep.txt"), "Keep this file - modified v2");

        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                srcV2.toString(),
                "-i", objectId,
                "--echo",
                "-m", "Echo update removing deleted files"
        );
        assertThat(updateCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));

        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getHead().toString()).isEqualTo("v2");
    }

    @Test
    @DisplayName("Should use TOML configuration file for update defaults")
    public void testUpdateWithConfigFile(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-config");
        Path srcV1 = tempDir.resolve("src-cfg-v1");
        Path srcV2 = tempDir.resolve("src-cfg-v2");
        Path configFile = tempDir.resolve("gocfl.toml");

        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("doc.txt"), "Doc v1");

        Files.createDirectories(srcV2);
        Files.writeString(srcV2.resolve("doc.txt"), "Doc v2");

        String toml = """
                [update]
                message = "Configured update message"
                deduplicate = true
                echo = true

                [update.user]
                name = "TOML User"
                address = "mailto:toml@example.org"
                """;
        Files.writeString(configFile, toml);

        String objectId = "obj-toml-cfg";

        GocflCli.execute("create", rootPath.toString(), srcV1.toString(), "-i", objectId);

        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                srcV2.toString(),
                "-i", objectId,
                "-c", configFile.toString()
        );
        assertThat(updateCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getHead().toString()).isEqualTo("v2");
    }

    @Test
    @DisplayName("Should fail when required parameters are missing")
    public void testMissingParametersFail(@TempDir Path tempDir) {
        // Missing object ID
        int code1 = GocflCli.execute("update", tempDir.toString(), tempDir.toString());
        assertThat(code1).isNotEqualTo(0);

        // Missing storage root
        int code2 = GocflCli.execute("update");
        assertThat(code2).isNotEqualTo(0);
    }
}
