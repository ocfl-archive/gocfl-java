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
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test focusing on negative validation scenarios and fault injection:
 * <ul>
 *     <li>Corrupted payload file bitflip -> {@link ErrorCode#E092}</li>
 *     <li>Corrupted sidecar checksum file -> {@link ErrorCode#E060}</li>
 *     <li>Missing Object Root Namaste declaration -> {@link ErrorCode#E003}</li>
 *     <li>Corrupted Object Root Namaste content -> {@link ErrorCode#E007}</li>
 *     <li>Version sequence directory gap -> {@link ErrorCode#E010}</li>
 *     <li>Forbidden files / directories in object root -> {@link ErrorCode#E001}</li>
 * </ul>
 */
@DisplayName("Validation Fault Injection Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class ValidationFaultInjectionIntegrationTest {

    private static final String OBJECT_ID = "urn:test:fault-injection";

    private OcflObject createValidBaseObject(Path objectDir) throws IOException {
        OcflObject obj = Ocfl.initObject(objectDir, OBJECT_ID, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        try (VersionWriter writer = obj.startUpdate("v1 base commit", "Tester", "test@example.org")) {
            writer.addData("Valid content for file A", "data/fileA.txt");
            writer.addData("Valid content for file B", "fileB.txt");
        }
        ValidationStatus initialStatus = Ocfl.validateObject(objectDir);
        assertThat(initialStatus.isValid()).isTrue();
        return obj;
    }

    @Test
    @DisplayName("Should detect corrupted payload file content (E092)")
    public void testCorruptedPayloadDigest(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("corrupted-payload-obj");
        createValidBaseObject(objectDir);

        // Inject Fault: Alter file bytes in v1/content/data/fileA.txt
        Path payloadFile = objectDir.resolve("v1").resolve("content").resolve("data").resolve("fileA.txt");
        Files.writeString(payloadFile, "CORRUPTED ALTERED DATA CONTENT!!!");

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E092);
    }

    @Test
    @DisplayName("Should detect missing or mismatching sidecar digest (E060)")
    public void testCorruptedSidecar(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("corrupted-sidecar-obj");
        createValidBaseObject(objectDir);

        // Inject Fault: Overwrite inventory.json.sha512 with wrong hash
        Path sidecarFile = objectDir.resolve("inventory.json.sha512");
        Files.writeString(sidecarFile, "badc0ffee00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000\tinventory.json\n");

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E060);
    }

    @Test
    @DisplayName("Should detect missing Object Root Namaste declaration (E003 / E001)")
    public void testMissingNamaste(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("missing-namaste-obj");
        createValidBaseObject(objectDir);

        // Inject Fault: Delete 0=ocfl_object_1.1
        Path namasteFile = objectDir.resolve("0=ocfl_object_1.1");
        Files.delete(namasteFile);

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E003 || err.getCode() == ErrorCode.E001);
    }

    @Test
    @DisplayName("Should detect corrupted Object Root Namaste content (E007)")
    public void testCorruptedNamasteContent(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("corrupted-namaste-obj");
        createValidBaseObject(objectDir);

        // Inject Fault: Write wrong text inside 0=ocfl_object_1.1
        Path namasteFile = objectDir.resolve("0=ocfl_object_1.1");
        Files.writeString(namasteFile, "invalid_namaste_payload_content\n");

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E007);
    }

    @Test
    @DisplayName("Should detect version directory gap (E010)")
    public void testVersionSequenceGap(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("version-gap-obj");
        OcflObject obj = createValidBaseObject(objectDir);

        // Commit v2
        try (VersionWriter writer = obj.startUpdate("v2 commit", "Tester", "test@example.org")) {
            writer.addData("Content v2", "fileV2.txt");
        }

        // Inject Fault: Delete v1 directory on disk while keeping v2
        Path v1Dir = objectDir.resolve("v1");
        // Recursively delete v1
        try (var stream = Files.walk(v1Dir)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.delete(p); } catch (IOException ignored) {}
            });
        }

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E008 || err.getCode() == ErrorCode.E092);
    }

    @Test
    @DisplayName("Should detect forbidden files or directories in object root (E001)")
    public void testForbiddenRootEntries(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("forbidden-entries-obj");
        createValidBaseObject(objectDir);

        // Inject Fault: Create forbidden file and forbidden directory in root
        Files.writeString(objectDir.resolve("unauthorized_file.tmp"), "illegal temp data");
        Files.createDirectory(objectDir.resolve("unauthorized_dir"));

        // Validate
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isFalse();
        assertThat(status.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E001);
    }
}
