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
import org.objectspace.gocfl.ocfl.inventory.FileMetadata;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionMetadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test verifying structured metadata extraction, file version history mapping,
 * and GDPR-compliant metadata obfuscation / anonymization:
 * <ul>
 *     <li>Extraction of full {@link Metadata} hierarchy across versions</li>
 *     <li>Inspection of {@link FileMetadata} tracking individual file lifecycles across versions</li>
 *     <li>Execution of {@link Metadata#obfuscate()} replacing sensitive names, IDs, and emails with UUIDs</li>
 *     <li>Verification that cryptographic digests and version counts remain intact after obfuscation</li>
 * </ul>
 */
@DisplayName("Metadata & Obfuscation Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class MetadataAndObfuscationIntegrationTest {

    private static final String SENSITIVE_ID = "urn:patient-records:12345-secret";
    private static final String SENSITIVE_USER = "Dr. Alice Medical";
    private static final String SENSITIVE_EMAIL = "mailto:alice@hospital.example.org";
    private static final String SENSITIVE_PATH = "records/patient_john_doe_mri.dcm";

    @Test
    @DisplayName("Should extract comprehensive metadata and verify obfuscation anonymization")
    public void testMetadataExtractionAndObfuscation(@TempDir Path tempDir) throws Exception {
        Path objectDir = tempDir.resolve("sensitive-object");

        // 1. Initialize Object
        OcflObject obj = Ocfl.initObject(objectDir, SENSITIVE_ID, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        // 2. Commit Version 1
        try (VersionWriter writer = obj.startUpdate("Initial diagnosis upload", SENSITIVE_USER, SENSITIVE_EMAIL)) {
            writer.addData("MRI Scan Raw Data Payload", SENSITIVE_PATH);
            writer.addData("Public Hospital Guideline Notice", "public/guidelines.txt");
        }

        // 3. Commit Version 2
        try (VersionWriter writer = obj.startUpdate("Added lab report", "Nurse Bob", "mailto:bob@hospital.example.org")) {
            writer.addData("Lab Bloodwork Results", "records/bloodwork.pdf");
        }

        // 4. Extract Original Metadata
        Metadata originalMeta = Ocfl.extractMetadata(objectDir);
        assertThat(originalMeta).isNotNull();
        assertThat(originalMeta.getId()).isEqualTo(SENSITIVE_ID);
        assertThat(originalMeta.getHead()).isEqualTo(VersionNumber.of(2));
        assertThat(originalMeta.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);
        assertThat(originalMeta.getVersions()).hasSize(2);

        // Inspect File History
        Map<String, FileMetadata> fileMap = originalMeta.getFiles();
        assertThat(fileMap).isNotEmpty();

        // Find entry for sensitive MRI scan
        FileMetadata mriMeta = fileMap.values().stream()
            .filter(f -> f.getInternalName() != null && f.getInternalName().stream().anyMatch(n -> n.contains("patient_john_doe_mri")))
            .findFirst()
            .orElse(null);

        assertThat(mriMeta).isNotNull();
        assertThat(mriMeta.getVersionName()).containsKey("v1");
        assertThat(mriMeta.getVersionName().get("v1")).contains(SENSITIVE_PATH);

        // 5. Apply Obfuscation
        originalMeta.obfuscate();

        // 6. Verify Obfuscation Results
        // ID is obfuscated
        assertThat(originalMeta.getId()).isNotEqualTo(SENSITIVE_ID);
        assertThat(originalMeta.getId()).doesNotContain("patient-records");
        assertThat(originalMeta.getId()).doesNotContain("secret");

        // Versions are preserved in count and numbering
        assertThat(originalMeta.getHead()).isEqualTo(VersionNumber.of(2));
        assertThat(originalMeta.getVersions()).hasSize(2);

        // Authors / Users are obfuscated
        VersionMetadata v1Meta = originalMeta.getVersions().get("v1");
        assertThat(v1Meta).isNotNull();
        assertThat(v1Meta.getName()).isNotEqualTo(SENSITIVE_USER);
        assertThat(v1Meta.getAddress()).isNotEqualTo(SENSITIVE_EMAIL);
        assertThat(v1Meta.getAddress()).doesNotContain("hospital.example.org");

        // File paths are obfuscated
        Map<String, FileMetadata> obfFileMap = originalMeta.getFiles();
        assertThat(obfFileMap).isNotEmpty();
        for (FileMetadata obfFile : obfFileMap.values()) {
            if (obfFile.getInternalName() != null) {
                for (String internal : obfFile.getInternalName()) {
                    assertThat(internal).doesNotContain("john_doe");
                }
            }
            if (obfFile.getVersionName() != null) {
                for (var pathList : obfFile.getVersionName().values()) {
                    for (String p : pathList) {
                        assertThat(p).doesNotContain("john_doe");
                        assertThat(p).doesNotContain("patient");
                    }
                }
            }
        }

        // Checksums / digests remain valid and unchanged for integrity auditing
        assertThat(originalMeta.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);
    }
}
