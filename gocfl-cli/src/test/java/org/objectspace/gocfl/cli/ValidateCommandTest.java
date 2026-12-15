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
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit and integration tests for the {@code validate} / {@code check} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Validate Command Tests")
public class ValidateCommandTest {

    @Test
    @DisplayName("Should successfully validate an entire OCFL storage root and its objects")
    public void testValidateStorageRoot(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-val");
        Path src1 = tempDir.resolve("src1");
        Path src2 = tempDir.resolve("src2");

        Files.createDirectories(src1);
        Files.writeString(src1.resolve("file1.txt"), "Data 1");

        Files.createDirectories(src2);
        Files.writeString(src2.resolve("file2.txt"), "Data 2");

        // Create storage root with two objects
        GocflCli.execute("create", rootPath.toString(), src1.toString(), "-i", "obj-001");
        GocflCli.execute("add", rootPath.toString(), src2.toString(), "-i", "obj-002");

        // Validate entire storage root
        int valCode = GocflCli.execute("validate", rootPath.toString());
        assertThat(valCode).isEqualTo(0);

        // Check alias "check"
        int checkCode = GocflCli.execute("check", rootPath.toString());
        assertThat(checkCode).isEqualTo(0);
    }

    @Test
    @DisplayName("Should validate a single object by ID")
    public void testValidateObjectById(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-val-id");
        Path src = tempDir.resolve("src");

        Files.createDirectories(src);
        Files.writeString(src.resolve("doc.txt"), "Doc content");

        String objectId = "obj-single-val";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        int valCode = GocflCli.execute("validate", rootPath.toString(), "-i", objectId);
        assertThat(valCode).isEqualTo(0);
    }

    @Test
    @DisplayName("Should validate a single object by relative folder path")
    public void testValidateObjectByPath(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-val-path");
        Path src = tempDir.resolve("src");

        Files.createDirectories(src);
        Files.writeString(src.resolve("doc.txt"), "Doc content");

        String objectId = "obj-path-val";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        StorageRoot sr = Ocfl.loadStorageRoot(rootPath);
        String relFolder = sr.idToFolder(objectId);

        int valCode = GocflCli.execute("validate", rootPath.toString(), "-o", relFolder);
        assertThat(valCode).isEqualTo(0);
    }

    @Test
    @DisplayName("Should fail when both --object-id and --object-path are specified")
    public void testValidateBothIdAndPathFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-both");
        Path src = tempDir.resolve("src");

        Files.createDirectories(src);
        Files.writeString(src.resolve("doc.txt"), "Doc content");

        String objectId = "obj-both";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        int valCode = GocflCli.execute("validate", rootPath.toString(), "-i", objectId, "-o", objectId);
        assertThat(valCode).isEqualTo(1);
    }

    @Test
    @DisplayName("Should fail validation on non-existent storage root")
    public void testValidateNonExistentStorageRootFails(@TempDir Path tempDir) {
        Path nonExistent = tempDir.resolve("does-not-exist");
        int valCode = GocflCli.execute("validate", nonExistent.toString());
        assertThat(valCode).isEqualTo(1);
    }

    @Test
    @DisplayName("Should detect corrupt files in an object during validation")
    public void testValidateCorruptObjectFails(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-corrupt");
        Path src = tempDir.resolve("src");

        Files.createDirectories(src);
        Files.writeString(src.resolve("original.txt"), "Original uncorrupted content");

        String objectId = "obj-corrupt-test";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        // Corrupt content file in v1
        StorageRoot sr = Ocfl.loadStorageRoot(rootPath);
        Path objPath = rootPath.resolve(sr.idToFolder(objectId));
        Path contentFile = objPath.resolve("v1/content/original.txt");
        Files.writeString(contentFile, "Corrupted content with mismatched digest!");

        // Validate single object -> fails
        int objValCode = GocflCli.execute("validate", rootPath.toString(), "-i", objectId);
        assertThat(objValCode).isEqualTo(1);

        // Validate entire repo -> fails
        int repoValCode = GocflCli.execute("validate", rootPath.toString());
        assertThat(repoValCode).isEqualTo(1);
    }

    @Test
    @DisplayName("Should support TOML configuration file for validation defaults")
    public void testValidateWithConfigFile(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-cfg-val");
        Path src = tempDir.resolve("src");
        Path configFile = tempDir.resolve("gocfl.toml");

        Files.createDirectories(src);
        Files.writeString(src.resolve("data.txt"), "Data");

        String objectId = "obj-cfg-target";
        GocflCli.execute("create", rootPath.toString(), src.toString(), "-i", objectId);

        String toml = """
                [validate]
                object_id = "obj-cfg-target"
                """;
        Files.writeString(configFile, toml);

        int valCode = GocflCli.execute("validate", rootPath.toString(), "-c", configFile.toString());
        assertThat(valCode).isEqualTo(0);
    }
}
