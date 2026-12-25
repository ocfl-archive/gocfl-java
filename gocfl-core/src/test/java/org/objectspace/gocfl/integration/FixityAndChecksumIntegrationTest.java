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
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.objectspace.gocfl.utils.checksum.ChecksumOutputStream;
import org.objectspace.gocfl.utils.checksum.DigestRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test verifying multi-hash cryptographic checksum streaming and fixity verification:
 * <ul>
 *     <li>Integration between {@code gocfl-utils} ({@link ChecksumOutputStream}) and {@code gocfl-core}</li>
 *     <li>Simultaneous calculation of primary digest (SHA-512) and fixities (SHA-256, MD5, SHA-1)</li>
 *     <li>Validation of valid fixity blocks against payload data on disk</li>
 *     <li>Detection of fixity corruption with specific error reporting</li>
 * </ul>
 */
@DisplayName("Fixity & Multi-Checksum Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class FixityAndChecksumIntegrationTest {

    private static final String SAMPLE_PAYLOAD = "The quick brown fox jumps over the lazy dog. Fixity test stream.";

    @Test
    @DisplayName("Should verify multi-checksum stream calculation directly via gocfl-utils ChecksumOutputStream")
    public void testChecksumOutputStreamIntegration() throws IOException {
        List<org.objectspace.gocfl.utils.checksum.DigestAlgorithm> algorithms = List.of(
            org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA512,
            org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA256,
            org.objectspace.gocfl.utils.checksum.DigestAlgorithm.MD5,
            org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA1
        );

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ChecksumOutputStream cos = new ChecksumOutputStream(algorithms, baos);
        cos.write(SAMPLE_PAYLOAD.getBytes(StandardCharsets.UTF_8));
        cos.close();
        Map<org.objectspace.gocfl.utils.checksum.DigestAlgorithm, String> digests = cos.getChecksums();

        assertThat(digests).containsKey(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA512);
        assertThat(digests).containsKey(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA256);
        assertThat(digests).containsKey(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.MD5);
        assertThat(digests).containsKey(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA1);

        // Verify SHA-512 matches gocfl-core DigestAlgorithm computation
        String coreSha512 = DigestAlgorithm.SHA512.calculateChecksum(SAMPLE_PAYLOAD.getBytes(StandardCharsets.UTF_8));
        assertThat(digests.get(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA512)).isEqualToIgnoringCase(coreSha512);

        // Verify SHA-256 matches
        String coreSha256 = DigestAlgorithm.SHA256.calculateChecksum(SAMPLE_PAYLOAD.getBytes(StandardCharsets.UTF_8));
        assertThat(digests.get(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA256)).isEqualToIgnoringCase(coreSha256);

        // Verify MD5 matches
        String coreMd5 = DigestAlgorithm.MD5.calculateChecksum(SAMPLE_PAYLOAD.getBytes(StandardCharsets.UTF_8));
        assertThat(digests.get(org.objectspace.gocfl.utils.checksum.DigestAlgorithm.MD5)).isEqualToIgnoringCase(coreMd5);
    }

    @Test
    @DisplayName("Should create object with fixity block and successfully validate fixities against disk")
    public void testObjectFixityGenerationAndValidation(@TempDir Path tempDir) throws Exception {
        Path objectDir = tempDir.resolve("fixity-object");

        // 1. Initialize Object
        OcflObject obj = Ocfl.initObject(objectDir, "urn:example:fixity-obj", OcflVersion.V1_1, DigestAlgorithm.SHA512);
        Inventory inv = obj.getInventory();

        // 2. Commit Version 1
        try (VersionWriter writer = obj.startUpdate("Fixity commit", "Curator", "curator@example.org")) {
            writer.addData(SAMPLE_PAYLOAD, "data/file.txt");
        }

        // 3. Add Fixities manually into Inventory and re-save
        byte[] payloadBytes = SAMPLE_PAYLOAD.getBytes(StandardCharsets.UTF_8);
        String sha256Fixity = DigestAlgorithm.SHA256.calculateChecksum(payloadBytes);
        String md5Fixity = DigestAlgorithm.MD5.calculateChecksum(payloadBytes);
        String sha1Fixity = DigestAlgorithm.SHA1.calculateChecksum(payloadBytes);

        Fixity fixity = inv.getFixity();
        if (fixity == null) {
            fixity = Fixity.create(OcflVersion.V1_1);
            inv.setFixity(fixity);
        }

        fixity.addFile("v1/content/data/file.txt", DigestAlgorithm.SHA256, sha256Fixity);
        fixity.addFile("v1/content/data/file.txt", DigestAlgorithm.MD5, md5Fixity);
        fixity.addFile("v1/content/data/file.txt", DigestAlgorithm.SHA1, sha1Fixity);

        // Write updated inventory and sidecar to root and head version directory (v1)
        WritableFileSystem fs = FileSystemUtils.openLocal(objectDir);
        inv.write(fs);
        WritableFileSystem v1Fs = FileSystemUtils.subWrite(fs, "v1");
        inv.write(v1Fs);

        // 4. Validate Object with Fixities
        ValidationStatus status = Ocfl.validateObject(objectDir);
        assertThat(status.isValid()).isTrue();
        assertThat(status.getErrors()).isEmpty();

        // 5. Test Fixity Corruption Detection
        // Replace with corrupted MD5 fixity hash in inventory
        Fixity corruptedFixity = Fixity.create(OcflVersion.V1_1);
        corruptedFixity.addFile("v1/content/data/file.txt", DigestAlgorithm.MD5, "00000000000000000000000000000000");
        inv.setFixity(corruptedFixity);
        inv.write(fs);
        inv.write(v1Fs);

        ValidationStatus corruptStatus = Ocfl.validateObject(objectDir);
        assertThat(corruptStatus.isValid()).isFalse();
        assertThat(corruptStatus.getErrors()).anyMatch(err -> err.getCode() == ErrorCode.E056);
    }
}
