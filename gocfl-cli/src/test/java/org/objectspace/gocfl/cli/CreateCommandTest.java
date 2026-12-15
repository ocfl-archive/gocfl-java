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
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit and integration tests for the {@code create} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Create Command Tests")
public class CreateCommandTest {

    @Test
    @DisplayName("Should successfully create a new storage root and ingest initial object")
    public void testCreateStorageRootAndObject(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcPath = tempDir.resolve("src-data");

        // Prepare Source Data
        Files.createDirectories(srcPath.resolve("sub"));
        Files.writeString(srcPath.resolve("file1.txt"), "Hello OCFL World!");
        Files.writeString(srcPath.resolve("sub/file2.txt"), "Nested file content.");

        String objectId = "obj-create-001";

        // Execute Create Command
        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Initial commit of obj-create-001",
                "-u", "Jane Doe",
                "-a", "mailto:jane@example.org"
        );
        assertThat(exitCode).isEqualTo(0);

        // Verify Storage Root
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_1);
        assertThat(storageRoot.getDigest()).isEqualTo(DigestAlgorithm.SHA512);
        assertThat(storageRoot.objectExists(objectId)).isTrue();

        // Verify Object Files & Structure
        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        assertThat(Files.exists(objPath.resolve("0=ocfl_object_1.1"))).isTrue();
        assertThat(Files.exists(objPath.resolve("inventory.json"))).isTrue();
        assertThat(Files.exists(objPath.resolve("inventory.json.sha512"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/inventory.json"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/content/file1.txt"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/content/sub/file2.txt"))).isTrue();

        // Verify Object Validity & Metadata
        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getId()).isEqualTo(objectId);
        assertThat(metadata.getHead().toString()).isEqualTo("v1");
        assertThat(metadata.getFiles()).isNotEmpty();
    }

    @Test
    @DisplayName("Should create storage root with custom version, digest and fixity algorithms")
    public void testCreateWithCustomVersionAndFixity(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-custom");
        Path srcPath = tempDir.resolve("src-custom");

        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("data.bin"), "Binary data content");

        String objectId = "obj-custom-alg";

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-v", "1.0",
                "-d", "sha256",
                "-f", "sha512,md5",
                "-m", "Custom algorithms version",
                "-u", "Archivist",
                "-a", "mailto:archivist@example.org"
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_0);

        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        assertThat(Files.exists(objPath.resolve("0=ocfl_object_1.0"))).isTrue();
        assertThat(Files.exists(objPath.resolve("inventory.json.sha256"))).isTrue();

        String invJson = Files.readString(objPath.resolve("inventory.json"));
        assertThat(invJson).contains("\"digestAlgorithm\"");
        assertThat(invJson).contains("\"sha256\"");
        assertThat(invJson).contains("\"fixity\"");
        assertThat(invJson).contains("\"sha512\"");
        assertThat(invJson).contains("\"md5\"");
    }

    @Test
    @DisplayName("Should create object from a single source file")
    public void testCreateWithSingleFileSource(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-single");
        Path srcFile = tempDir.resolve("single-file.txt");
        Files.writeString(srcFile, "Solo content");

        String objectId = "obj-single-file";

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcFile.toString(),
                "-i", objectId
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        assertThat(Files.exists(objPath.resolve("v1/content/single-file.txt"))).isTrue();
    }

    @Test
    @DisplayName("Should fail when target directory exists and is not empty")
    public void testCreateNonEmptyDirectoryFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-non-empty");
        Files.createDirectories(rootPath);
        Files.writeString(rootPath.resolve("existing.txt"), "I am here first");

        Path srcPath = tempDir.resolve("src");
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("file.txt"), "New data");

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", "obj-1"
        );
        assertThat(exitCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should fail when source path does not exist")
    public void testCreateNonExistentSourceFails(@TempDir Path tempDir) {
        Path rootPath = tempDir.resolve("repo-non-existent-src");
        Path nonExistentSrc = tempDir.resolve("does-not-exist");

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                nonExistentSrc.toString(),
                "-i", "obj-1"
        );
        assertThat(exitCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should support default storage root and object extensions")
    public void testCreateWithExtensions(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-ext");
        Path srcPath = tempDir.resolve("src-ext");
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("test.txt"), "Extension test content");

        // Setup custom storage root extension
        Path rootExtDir = tempDir.resolve("sr-extensions/0002-flat-direct-storage-layout");
        Files.createDirectories(rootExtDir);
        Files.writeString(rootExtDir.resolve("config.json"), """
                {
                    "extensionName": "0002-flat-direct-storage-layout"
                }
                """);

        // Setup custom object extension
        Path objExtDir = tempDir.resolve("obj-extensions/0001-digest-algorithms");
        Files.createDirectories(objExtDir);
        Files.writeString(objExtDir.resolve("config.json"), """
                {
                    "extensionName": "0001-digest-algorithms"
                }
                """);

        String objectId = "obj-with-ext";

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "--default-storageroot-extensions", tempDir.resolve("sr-extensions").toString(),
                "--default-object-extensions", tempDir.resolve("obj-extensions").toString()
        );
        assertThat(exitCode).isEqualTo(0);

        // Verify Storage Root extensions
        assertThat(Files.exists(rootPath.resolve("extensions/0002-flat-direct-storage-layout"))).isTrue();

        // Verify Object extensions
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        assertThat(Files.exists(objPath.resolve("extensions/0001-digest-algorithms"))).isTrue();
    }

    @Test
    @DisplayName("Should support custom TOML configuration file")
    public void testCreateWithConfigFile(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-config");
        Path srcPath = tempDir.resolve("src-config");
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("file.txt"), "Toml test");

        Path configFile = tempDir.resolve("custom-gocfl.toml");
        Files.writeString(configFile, """
                [Init]
                OCFLVersion = "1.0"
                Digest = "sha256"

                [Add]
                Message = "Config-specified commit message"

                [Add.User]
                Name = "Config User"
                Address = "mailto:config@example.org"
                """);

        String objectId = "obj-config";

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-c", configFile.toString()
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_0);

        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        String invJson = Files.readString(objPath.resolve("inventory.json"));
        assertThat(invJson).contains("\"digestAlgorithm\"");
        assertThat(invJson).contains("\"sha256\"");
        assertThat(invJson).contains("Config-specified commit message");
        assertThat(invJson).contains("Config User");
        assertThat(invJson).contains("mailto:config@example.org");
    }

    @Test
    @DisplayName("Should display help message correctly including extension flags")
    public void testCreateHelp() {
        CommandLine cmd = GocflCli.createCommandLine();
        StringWriter sw = new StringWriter();
        cmd.setOut(new PrintWriter(sw));

        int exitCode = cmd.execute("create", "--help");
        assertThat(exitCode).isEqualTo(0);
        String helpOutput = sw.toString();
        assertThat(helpOutput).contains("create");
        assertThat(helpOutput).contains("--object-id");
        assertThat(helpOutput).contains("--ocfl-version");
        assertThat(helpOutput).contains("--digest");
        assertThat(helpOutput).contains("--ext-NNNN-metafile-source");
        assertThat(helpOutput).contains("--ext-NNNN-mets-descriptive-metadata");
    }

    @Test
    @DisplayName("Should support CLI extension flags such as --ext-NNNN-metafile-source")
    public void testCreateWithExtensionFlags(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-ext-flag");
        Path srcPath = tempDir.resolve("src-ext-flag");
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("data.txt"), "Payload with metafile");

        Path metadataFile = tempDir.resolve("info.json");
        Files.writeString(metadataFile, """
                {
                    "title": "Test Title",
                    "description": "Test Metadata via CLI flag"
                }
                """);

        // Setup Metafile extension in default object extensions folder
        Path objExtDir = tempDir.resolve("obj-extensions/NNNN-metafile");
        Files.createDirectories(objExtDir);
        Files.writeString(objExtDir.resolve("config.json"), """
                {
                    "extensionName": "NNNN-metafile",
                    "storageType": "extension",
                    "storageName": "metadata",
                    "name": "info.json"
                }
                """);

        String objectId = "obj-meta-flag";

        int exitCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "--default-object-extensions", tempDir.resolve("obj-extensions").toString(),
                "--ext-NNNN-metafile-source", metadataFile.toString()
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);

        // Verify that metafile info.json was generated and written in extension folder
        Path targetMetaFile = objPath.resolve("extensions/NNNN-metafile/metadata/info.json");
        assertThat(Files.exists(targetMetaFile)).isTrue();
        assertThat(Files.readString(targetMetaFile)).contains("Test Metadata via CLI flag");
    }
}
