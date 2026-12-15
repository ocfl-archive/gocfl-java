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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit and integration tests for the {@code extract} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Extract Command Tests")
public class ExtractCommandTest {

    @Test
    @DisplayName("Should successfully extract the latest version of an object by ID")
    public void testExtractLatestVersionById(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcV1 = tempDir.resolve("src-v1");
        Path srcV2 = tempDir.resolve("src-v2");
        Path destExtract = tempDir.resolve("extracted-latest");

        // 1. Create object with v1
        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("doc1.txt"), "Content v1 of doc1");
        Files.writeString(srcV1.resolve("common.txt"), "Common file");

        String objectId = "obj-extract-001";
        int createCode = GocflCli.execute(
                "create",
                rootPath.toString(),
                srcV1.toString(),
                "-i", objectId
        );
        assertThat(createCode).isEqualTo(0);

        // 2. Update to v2
        Files.createDirectories(srcV2.resolve("sub"));
        Files.writeString(srcV2.resolve("doc1.txt"), "Content v2 of doc1 - updated");
        Files.writeString(srcV2.resolve("sub/doc2.txt"), "New doc2 in subfolder");

        int updateCode = GocflCli.execute(
                "update",
                rootPath.toString(),
                srcV2.toString(),
                "-i", objectId,
                "-m", "Update to v2"
        );
        assertThat(updateCode).isEqualTo(0);

        // 3. Extract latest version (v2)
        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-i", objectId
        );
        assertThat(extractCode).isEqualTo(0);

        // 4. Verify extracted contents match v2
        assertThat(destExtract.resolve("doc1.txt")).exists();
        assertThat(Files.readString(destExtract.resolve("doc1.txt"))).isEqualTo("Content v2 of doc1 - updated");
        assertThat(destExtract.resolve("sub/doc2.txt")).exists();
        assertThat(Files.readString(destExtract.resolve("sub/doc2.txt"))).isEqualTo("New doc2 in subfolder");
    }

    @Test
    @DisplayName("Should successfully extract a specific historical version (v1) of an object")
    public void testExtractSpecificVersion(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcV1 = tempDir.resolve("src-v1");
        Path srcV2 = tempDir.resolve("src-v2");
        Path destExtractV1 = tempDir.resolve("extracted-v1");

        // 1. Create object with v1
        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("doc1.txt"), "Initial v1 content");

        String objectId = "obj-extract-002";
        GocflCli.execute("create", rootPath.toString(), srcV1.toString(), "-i", objectId);

        // 2. Update to v2
        Files.createDirectories(srcV2);
        Files.writeString(srcV2.resolve("doc1.txt"), "Modified v2 content");
        GocflCli.execute("update", rootPath.toString(), srcV2.toString(), "-i", objectId);

        // 3. Extract version v1
        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtractV1.toString(),
                "-i", objectId,
                "--version", "v1"
        );
        assertThat(extractCode).isEqualTo(0);

        // 4. Verify content matches v1
        assertThat(destExtractV1.resolve("doc1.txt")).exists();
        assertThat(Files.readString(destExtractV1.resolve("doc1.txt"))).isEqualTo("Initial v1 content");
    }

    @Test
    @DisplayName("Should successfully extract an object using --object-path")
    public void testExtractByObjectPath(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path src = tempDir.resolve("src");
        Path destExtract = tempDir.resolve("extracted-path");

        Files.createDirectories(src);
        Files.writeString(src.resolve("file.txt"), "Hello from object path");

        String objectId = "obj-extract-003";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        // Extract using object path
        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-p", objectId
        );
        assertThat(extractCode).isEqualTo(0);

        assertThat(destExtract.resolve("file.txt")).exists();
        assertThat(Files.readString(destExtract.resolve("file.txt"))).isEqualTo("Hello from object path");
    }

    @Test
    @DisplayName("Should fail when target destination folder is not empty")
    public void testExtractFailsIfTargetFolderNotEmpty(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path src = tempDir.resolve("src");
        Path destExtract = tempDir.resolve("non-empty-dest");

        Files.createDirectories(src);
        Files.writeString(src.resolve("data.txt"), "Data content");

        String objectId = "obj-extract-004";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        // Create non-empty destination folder
        Files.createDirectories(destExtract);
        Files.writeString(destExtract.resolve("existing.txt"), "I am blocking extraction");

        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-i", objectId
        );
        assertThat(extractCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should fail when both --object-id and --object-path are provided")
    public void testExtractFailsWithBothIdAndPath(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path src = tempDir.resolve("src");
        Path destExtract = tempDir.resolve("dest");

        Files.createDirectories(src);
        Files.writeString(src.resolve("file.txt"), "Content");

        String objectId = "obj-extract-005";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-i", objectId,
                "-p", objectId
        );
        assertThat(extractCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should fail when attempting to extract a non-existing object")
    public void testExtractNonExistingObjectFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path destExtract = tempDir.resolve("dest");

        GocflCli.execute("init", rootPath.toString());

        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-i", "non-existent-object"
        );
        assertThat(extractCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should successfully extract an object using TOML configuration")
    public void testExtractWithTomlConfig(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo");
        Path srcV1 = tempDir.resolve("src-v1");
        Path srcV2 = tempDir.resolve("src-v2");
        Path destExtract = tempDir.resolve("extracted-toml");
        Path configFile = tempDir.resolve("gocfl.toml");

        String objectId = "obj-extract-toml";

        // Create v1 and v2
        Files.createDirectories(srcV1);
        Files.writeString(srcV1.resolve("doc.txt"), "Version 1 TOML content");
        GocflCli.execute("create", rootPath.toString(), srcV1.toString(), "-i", objectId);

        Files.createDirectories(srcV2);
        Files.writeString(srcV2.resolve("doc.txt"), "Version 2 TOML content");
        GocflCli.execute("update", rootPath.toString(), srcV2.toString(), "-i", objectId);

        // Write TOML config specifying object-id and version v1
        String toml = """
                [Extract]
                ObjectID = "%s"
                Version = "v1"
                """.formatted(objectId);
        Files.writeString(configFile, toml);

        // Extract with --config
        int extractCode = GocflCli.execute(
                "extract",
                rootPath.toString(),
                destExtract.toString(),
                "-c", configFile.toString()
        );
        assertThat(extractCode).isEqualTo(0);

        // Verify version v1 content was extracted
        assertThat(destExtract.resolve("doc.txt")).exists();
        assertThat(Files.readString(destExtract.resolve("doc.txt"))).isEqualTo("Version 1 TOML content");
    }
}
