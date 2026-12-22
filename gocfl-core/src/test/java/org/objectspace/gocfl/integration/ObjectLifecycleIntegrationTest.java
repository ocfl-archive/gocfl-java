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
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test verifying the multi-version OCFL object lifecycle:
 * <ul>
 *     <li>v1: Initial version with multiple files in root and nested subfolders</li>
 *     <li>v2: Mutations (modify existing file, delete file, rename file, add new file)</li>
 *     <li>v3: Restore previously deleted file without re-adding physical content (deduplication)</li>
 *     <li>v4: Add identical content under a new path, verifying hash deduplication</li>
 *     <li>Validation: Validating consistency after each mutation step</li>
 *     <li>Extraction: Extracting each version into isolated directories and verifying exact file trees</li>
 * </ul>
 */
@DisplayName("Object Lifecycle Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class ObjectLifecycleIntegrationTest {

    private static final String OBJECT_ID = "urn:uuid:9f4c3b2e-1a5d-4f7c-8e3b-6a1d9c2e4f5a";
    private static final String INITIAL_CONTENT_1 = "Content of document 1 - Version 1";
    private static final String MANUAL_PDF_CONTENT = "%PDF-1.4 Mock binary manual data";
    private static final String LOGO_PNG_CONTENT = "\u0089PNG\r\n\u001a\nMock image binary data";
    private static final String MODIFIED_CONTENT_1 = "Content of document 1 - Updated for Version 2!";
    private static final String SETTINGS_JSON_CONTENT = "{\"version\": 2, \"active\": true}";

    @Test
    @DisplayName("Should successfully execute complete 4-version lifecycle with deduplication and extraction")
    public void testCompleteObjectLifecycle(@TempDir Path tempDir) throws IOException {
        Path objectDir = tempDir.resolve("ocfl-object-test");
        Path extractBaseDir = tempDir.resolve("extracted");

        // -------------------------------------------------------------
        // Step 1: Initialize Object and Commit Version 1
        // -------------------------------------------------------------
        OcflObject obj = Ocfl.initObject(objectDir, OBJECT_ID, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        assertThat(obj).isNotNull();
        assertThat(objectDir.resolve("0=ocfl_object_1.1")).exists();

        try (VersionWriter writer = obj.startUpdate("Initial version commit", "Alice Admin", "alice@example.org")) {
            writer.addData(INITIAL_CONTENT_1, "doc1.txt");
            writer.addData(MANUAL_PDF_CONTENT, "docs/manual.pdf");
            writer.addData(LOGO_PNG_CONTENT, "images/logo.png");
        }

        // Validate v1
        ValidationStatus v1Status = Ocfl.validateObject(objectDir);
        assertThat(v1Status.isValid()).isTrue();
        assertThat(v1Status.getErrors()).isEmpty();

        // Check Inventory v1
        OcflObject loadedV1 = Ocfl.loadObject(objectDir);
        Inventory invV1 = loadedV1.getInventory();
        assertThat(invV1.getHead()).isEqualTo(VersionNumber.of(1));
        assertThat(invV1.getManifest().getMap()).hasSize(3);

        // -------------------------------------------------------------
        // Step 2: Mutate in Version 2 (Modify, Delete, Rename, Add)
        // -------------------------------------------------------------
        try (VersionWriter writer = loadedV1.startUpdate("Version 2 updates", "Bob Editor", "bob@example.org")) {
            // Modify doc1.txt
            writer.addData(MODIFIED_CONTENT_1, "doc1.txt");
            // Delete images/logo.png
            writer.delete("images/logo.png");
            // Rename docs/manual.pdf -> docs/user_guide.pdf
            writer.rename("docs/manual.pdf", "docs/user_guide.pdf");
            // Add new file config/settings.json
            writer.addData(SETTINGS_JSON_CONTENT, "config/settings.json");
        }

        // Validate v2
        ValidationStatus v2Status = Ocfl.validateObject(objectDir);
        assertThat(v2Status.isValid()).isTrue();
        assertThat(v2Status.getErrors()).isEmpty();

        // Check Inventory v2
        OcflObject loadedV2 = Ocfl.loadObject(objectDir);
        Inventory invV2 = loadedV2.getInventory();
        assertThat(invV2.getHead()).isEqualTo(VersionNumber.of(2));
        Version ver2 = invV2.getVersions().getVersion(VersionNumber.of(2));
        assertThat(ver2).isNotNull();
        State state2 = ver2.getState();
        assertThat(state2.getFilesFlat()).containsExactlyInAnyOrder(
            "doc1.txt",
            "docs/user_guide.pdf",
            "config/settings.json"
        );
        assertThat(state2.getFilesFlat()).doesNotContain("images/logo.png");

        // Verify physical storage: docs/user_guide.pdf references v1 physical path in manifest
        Manifest manifestV2 = invV2.getManifest();
        String manualDigest = invV1.getManifest().getDigest("v1/content/docs/manual.pdf");
        assertThat(manualDigest).isNotNull();
        List<String> physicalPaths = manifestV2.getFiles(manualDigest);
        assertThat(physicalPaths).contains("v1/content/docs/manual.pdf");
        // No duplicate physical file written for user_guide.pdf in v2/content
        assertThat(objectDir.resolve("v2/content/docs/user_guide.pdf")).doesNotExist();

        // -------------------------------------------------------------
        // Step 3: Restore deleted file in Version 3 (Deduplication check)
        // -------------------------------------------------------------
        try (VersionWriter writer = loadedV2.startUpdate("Restoring logo in v3", "Charlie Curator", "charlie@example.org")) {
            // Restore images/logo.png with the original content
            writer.addData(LOGO_PNG_CONTENT, "images/logo.png");
        }

        ValidationStatus v3Status = Ocfl.validateObject(objectDir);
        assertThat(v3Status.isValid()).isTrue();

        OcflObject loadedV3 = Ocfl.loadObject(objectDir);
        Inventory invV3 = loadedV3.getInventory();
        assertThat(invV3.getHead()).isEqualTo(VersionNumber.of(3));
        State state3 = invV3.getVersions().getVersion(VersionNumber.of(3)).getState();
        assertThat(state3.getFilesFlat()).contains("images/logo.png");

        // Verify deduplication: logo was already stored in v1/content/images/logo.png
        String logoDigest = invV1.getManifest().getDigest("v1/content/images/logo.png");
        List<String> logoPaths = invV3.getManifest().getFiles(logoDigest);
        assertThat(logoPaths).contains("v1/content/images/logo.png");

        // -------------------------------------------------------------
        // Step 4: Add duplicate content under new path in Version 4
        // -------------------------------------------------------------
        try (VersionWriter writer = loadedV3.startUpdate("Adding backup copy of logo", "Alice Admin", "alice@example.org")) {
            // Add archive/logo_backup.png with identical content as logo.png
            writer.addData(LOGO_PNG_CONTENT, "archive/logo_backup.png");
        }

        ValidationStatus v4Status = Ocfl.validateObject(objectDir);
        assertThat(v4Status.isValid()).isTrue();

        OcflObject loadedV4 = Ocfl.loadObject(objectDir);
        Inventory invV4 = loadedV4.getInventory();
        assertThat(invV4.getHead()).isEqualTo(VersionNumber.of(4));
        State state4 = invV4.getVersions().getVersion(VersionNumber.of(4)).getState();
        assertThat(state4.getFilesFlat()).contains("images/logo.png", "archive/logo_backup.png");
        // Both point to the exact same digest
        assertThat(state4.getDigest("images/logo.png")).isEqualTo(state4.getDigest("archive/logo_backup.png"));

        // -------------------------------------------------------------
        // Step 5: Extract each version and verify file tree & contents
        // -------------------------------------------------------------
        // Extract v1
        Path v1Extract = extractBaseDir.resolve("v1");
        Ocfl.extract(objectDir, v1Extract, VersionNumber.of(1), false, "content", OcflLogger.nop());
        assertThat(v1Extract.resolve("doc1.txt")).hasContent(INITIAL_CONTENT_1);
        assertThat(v1Extract.resolve("docs/manual.pdf")).hasContent(MANUAL_PDF_CONTENT);
        assertThat(v1Extract.resolve("images/logo.png")).hasContent(LOGO_PNG_CONTENT);
        assertThat(v1Extract.resolve("config/settings.json")).doesNotExist();

        // Extract v2
        Path v2Extract = extractBaseDir.resolve("v2");
        Ocfl.extract(objectDir, v2Extract, VersionNumber.of(2), false, "content", OcflLogger.nop());
        assertThat(v2Extract.resolve("doc1.txt")).hasContent(MODIFIED_CONTENT_1);
        assertThat(v2Extract.resolve("docs/user_guide.pdf")).hasContent(MANUAL_PDF_CONTENT);
        assertThat(v2Extract.resolve("config/settings.json")).hasContent(SETTINGS_JSON_CONTENT);
        assertThat(v2Extract.resolve("docs/manual.pdf")).doesNotExist();
        assertThat(v2Extract.resolve("images/logo.png")).doesNotExist();

        // Extract v3
        Path v3Extract = extractBaseDir.resolve("v3");
        Ocfl.extract(objectDir, v3Extract, VersionNumber.of(3), false, "content", OcflLogger.nop());
        assertThat(v3Extract.resolve("images/logo.png")).hasContent(LOGO_PNG_CONTENT);
        assertThat(v3Extract.resolve("doc1.txt")).hasContent(MODIFIED_CONTENT_1);
        assertThat(v3Extract.resolve("docs/user_guide.pdf")).hasContent(MANUAL_PDF_CONTENT);

        // Extract v4
        Path v4Extract = extractBaseDir.resolve("v4");
        Ocfl.extract(objectDir, v4Extract, VersionNumber.of(4), false, "content", OcflLogger.nop());
        assertThat(v4Extract.resolve("archive/logo_backup.png")).hasContent(LOGO_PNG_CONTENT);
        assertThat(v4Extract.resolve("images/logo.png")).hasContent(LOGO_PNG_CONTENT);

        // Metadata extraction check
        Metadata meta = Ocfl.extractMetadata(objectDir);
        assertThat(meta.getId()).isEqualTo(OBJECT_ID);
        assertThat(meta.getHead()).isEqualTo(VersionNumber.of(4));
        assertThat(meta.getVersions()).containsKeys("v1", "v2", "v3", "v4");
    }
}
