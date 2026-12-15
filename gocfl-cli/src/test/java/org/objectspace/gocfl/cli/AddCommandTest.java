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
import org.objectspace.gocfl.ocfl.object.OcflObject;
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
 * Unit and integration tests for the {@code add} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Add Command Tests")
public class AddCommandTest {

    @Test
    @DisplayName("Should successfully add a new object to an initialized storage root")
    public void testAddNewObject(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcPath = tempDir.resolve("src-data");

        // 1. Initialize Storage Root
        int initCode = GocflCli.execute("init", rootPath.toString());
        assertThat(initCode).isEqualTo(0);

        // 2. Prepare Source Data
        Files.createDirectories(srcPath.resolve("sub"));
        Files.writeString(srcPath.resolve("file1.txt"), "Hello OCFL World!");
        Files.writeString(srcPath.resolve("sub/file2.txt"), "Nested file content.");

        // 3. Execute Add Command
        String objectId = "obj-001";
        int addCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Initial commit of obj-001",
                "-u", "Jane Doe",
                "-a", "mailto:jane@example.org"
        );
        assertThat(addCode).isEqualTo(0);

        // 4. Verify Object Structure
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.objectExists(objectId)).isTrue();

        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = rootPath.resolve(relPath);
        assertThat(Files.exists(objPath.resolve("0=ocfl_object_1.1"))).isTrue();
        assertThat(Files.exists(objPath.resolve("inventory.json"))).isTrue();
        assertThat(Files.exists(objPath.resolve("inventory.json.sha512"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/inventory.json"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/content/file1.txt"))).isTrue();
        assertThat(Files.exists(objPath.resolve("v1/content/sub/file2.txt"))).isTrue();

        // 5. Verify Object Validity and Metadata
        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();

        Metadata metadata = Ocfl.extractMetadata(objPath);
        assertThat(metadata.getId()).isEqualTo(objectId);
        assertThat(metadata.getHead().toString()).isEqualTo("v1");
        assertThat(metadata.getFiles()).isNotEmpty();
    }

    @Test
    @DisplayName("Should fail when attempting to add an already existing object")
    public void testAddDuplicateObjectFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-dup");
        Path srcPath = tempDir.resolve("src-dup");

        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("sample.txt"), "Sample data");

        String objectId = "obj-duplicate";

        // First add succeeds
        int code1 = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "First add",
                "-u", "Admin",
                "-a", "mailto:admin@example.org"
        );
        assertThat(code1).isEqualTo(0);

        // Second add with same ID fails
        int code2 = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Second add duplicate",
                "-u", "Admin",
                "-a", "mailto:admin@example.org"
        );
        assertThat(code2).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should add an object with auxiliary fixity algorithms")
    public void testAddWithFixity(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-fixity");
        Path srcPath = tempDir.resolve("src-fixity");

        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("report.pdf"), "Fake PDF report data");

        String objectId = "fixity-obj-1";
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Add with fixities",
                "-u", "Curator",
                "-a", "mailto:curator@archive.ch",
                "-f", "sha256,md5"
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));
        OcflObject obj = Ocfl.loadObject(objPath);

        assertThat(obj.getInventory().getFixity().getAlgorithms())
                .contains(DigestAlgorithm.SHA256, DigestAlgorithm.MD5);

        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).isTrue();
    }

    @Test
    @DisplayName("Should add an object with deduplication enabled")
    public void testAddWithDeduplication(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-dedup");
        Path srcPath = tempDir.resolve("src-dedup");

        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath.resolve("a"));
        Files.createDirectories(srcPath.resolve("b"));
        Files.writeString(srcPath.resolve("a/doc.txt"), "Identical text content");
        Files.writeString(srcPath.resolve("b/doc_copy.txt"), "Identical text content");

        String objectId = "dedup-obj-2";
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Add deduplicated",
                "-u", "Archivist",
                "-a", "mailto:archivist@example.org",
                "--deduplicate",
                "-q"
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));
        OcflObject obj = Ocfl.loadObject(objPath);

        // State has 2 logical files, manifest has 1 physical digest entry
        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getState().getFilesFlat()).hasSize(2);
        assertThat(obj.getInventory().getManifest().getMap()).hasSize(1);
    }

    @Test
    @DisplayName("Should add an object using default metadata and fixities from embedded TOML configuration")
    public void testAddUsingTomlDefaults(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-toml-defaults");
        Path srcPath = tempDir.resolve("src-toml-defaults");
        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("data.txt"), "Data with TOML defaults");

        String objectId = "obj-toml-default";
        // Call add without -m, -u, -a -> should take defaults from default.toml
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));
        OcflObject obj = Ocfl.loadObject(objPath);

        // Check defaults from embedded default.toml
        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getMessage())
                .isEqualTo("initial commit");
        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getUser().getName())
                .isEqualTo("unknown user");
        assertThat(obj.getInventory().getFixity().getAlgorithms())
                .contains(DigestAlgorithm.SHA256, DigestAlgorithm.SHA1, DigestAlgorithm.MD5);
    }

    @Test
    @DisplayName("Should add an object using custom TOML config file")
    public void testAddWithCustomConfigFile(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-custom-toml");
        Path srcPath = tempDir.resolve("src-custom-toml");
        Path configFile = tempDir.resolve("custom-gocfl.toml");

        Files.writeString(configFile, """
                [Add]
                Message = "Automated research dataset ingest"
                Fixity = "sha256,blake2b-384"
                Deduplicate = true

                [Add.User]
                Name = "Dr. Archive Specialist"
                Address = "mailto:specialist@archive.org"
                """);

        GocflCli.execute("init", rootPath.toString(), "-c", configFile.toString());
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("experiment.csv"), "col1,col2\nval1,val2");

        String objectId = "obj-custom-toml";
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-c", configFile.toString(),
                "-i", objectId
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(storageRoot.idToFolder(objectId));
        OcflObject obj = Ocfl.loadObject(objPath);

        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getMessage())
                .isEqualTo("Automated research dataset ingest");
        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getUser().getName())
                .isEqualTo("Dr. Archive Specialist");
        assertThat(obj.getInventory().getVersions().getVersion(obj.getInventory().getHead()).getUser().getAddress())
                .isEqualTo("mailto:specialist@archive.org");
        assertThat(obj.getInventory().getFixity().getAlgorithms())
                .contains(DigestAlgorithm.SHA256, DigestAlgorithm.BLAKE2B_384);
    }

    @Test
    @DisplayName("Should fail when required parameters or object ID are missing")
    public void testMissingRequiredParameters(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-missing");
        Path srcPath = tempDir.resolve("src-missing");
        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath);

        // Missing -i (object-id)
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString()
        );
        assertThat(exitCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should display add command help output")
    public void testAddHelpOutput() {
        StringWriter out = new StringWriter();
        CommandLine cmd = GocflCli.createCommandLine();
        cmd.setOut(new PrintWriter(out));

        int exitCode = cmd.execute("add", "--help");
        assertThat(exitCode).isEqualTo(0);
        assertThat(out.toString()).contains("Usage: gocfl add", "--object-id", "--message", "--user-name", "--fixity", "--s3-endpoint", "--s3-region");
    }

    @Test
    @DisplayName("Should accept S3 CLI options when adding an object")
    public void testAddWithS3Options(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-s3-add");
        Path srcPath = tempDir.resolve("src-s3-add");

        GocflCli.execute("init", rootPath.toString());
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("s3-test.txt"), "S3 hybrid content");

        String objectId = "obj-s3-flags";
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "--s3-endpoint", "http://localhost:9000",
                "--s3-region", "us-east-1",
                "--s3-access-key-id", "minioadmin",
                "--s3-secret-access-key", "minioadmin"
        );

        assertThat(exitCode).isEqualTo(0);
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.objectExists(objectId)).isTrue();
    }

    @Test
    @DisplayName("Should add an object into storage root configured with layout extension")
    public void testAddWithLayoutExtension(@TempDir Path tempDir) throws Exception {
        Path extDir = tempDir.resolve("ext-configs");
        Path pairTreeDir = extDir.resolve("0002-flat-direct-storage-layout");
        Files.createDirectories(pairTreeDir);
        Files.writeString(pairTreeDir.resolve("config.json"), "{\"extensionName\": \"0002-flat-direct-storage-layout\"}");

        Path rootPath = tempDir.resolve("repo-layout");
        Path srcPath = tempDir.resolve("src-layout");
        Files.createDirectories(srcPath);
        Files.writeString(srcPath.resolve("data.bin"), "Binary data payload");

        // Init with layout extension
        GocflCli.execute("init", rootPath.toString(), "--default-storageroot-extensions", extDir.toString());

        String objectId = "obj-layout-test";
        int exitCode = GocflCli.execute(
                "add",
                rootPath.toString(),
                srcPath.toString(),
                "-i", objectId,
                "-m", "Add with layout",
                "-u", "Admin",
                "-a", "mailto:admin@unibas.ch"
        );
        assertThat(exitCode).isEqualTo(0);

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.objectExists(objectId)).isTrue();
    }
}
