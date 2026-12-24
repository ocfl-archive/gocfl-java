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
package org.objectspace.gocfl.extensions.integration;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.extensions.digest0009.DigestAlgorithms0009Extension;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Config;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Extension;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Config;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Extension;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration test combining multiple extensions (layout 0004, fixity 0009, sanitization 0011)
 * across multi-version lifecycles, file deduplication, and {@link MemoryFileSystem} in-memory storage.
 *
 * @author Juergen Enge
 */
@DisplayName("Multi-Extension & In-Memory Storage Root Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class MultiExtensionStorageRootIntegrationTest {

    @Test
    @DisplayName("Should orchestrate multiple extensions with deduplication and in-memory MemoryFileSystem")
    public void testMultiExtensionInMemoryE2E() throws Exception {
        try (WritableFileSystem rootFS = new MemoryFileSystem()) {
            // 1. Setup factory with combined extensions:
            // - StorageRoot default: 0004 Hashed N-Tuple layout
            // - Object default: 0009 Fixity Digest Algorithms (all 9 algorithms)
            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addStorageRootDefaultExtension(new HashedNTupleStorageLayout0004Extension(
                    new HashedNTupleStorageLayout0004Config("0004-hashed-n-tuple-storage-layout", "sha256", 3, 3, false)
            ));
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

            var srFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());

            // 2. Initialize storage root
            StorageRoot sr = srFactory.newStorageRoot();
            sr.withWriteFS(rootFS).withReadFS(rootFS);
            sr.getInitializer().init();

            String objectId = "ark:/12345/collection-item-99";
            String relFolder = sr.idToFolder(objectId);
            WritableFileSystem objectFS = FileSystemUtils.subWrite(rootFS, relFolder);

            OcflObject obj = objFactory.newObject();
            obj.withWriteFS(objectFS).withReadFS(objectFS);
            obj.getInitializer().init(objectId, DigestAlgorithm.SHA512, List.of());

            String reusedContent = "Payload that will be created in v1, deleted in v2, and restored in v3";
            String docContent = "Documentation file content";

            // --- Version 1 ---
            try (VersionWriter writer = obj.startUpdate("v1: initial commit", "Alice", "mailto:alice@example.org")) {
                writer.addData(reusedContent, "common/reused.txt");
                writer.addData(docContent, "docs/manual.md");
            }

            // --- Version 2: Delete reused.txt, add update.txt ---
            try (VersionWriter writer = obj.startUpdate("v2: delete reused file", "Alice", "mailto:alice@example.org")) {
                writer.delete("common/reused.txt");
                writer.addData("New update file", "update.txt");
            }

            // --- Version 3: Restore reused.txt (Deduplication check) ---
            try (VersionWriter writer = obj.startUpdate("v3: restore reused file without writing payload", "Alice", "mailto:alice@example.org")) {
                writer.addData(reusedContent, "common/reused.txt");
            }

            // 3. Verify deduplication: reused.txt should NOT exist in v3/content/
            assertThat(FileSystemUtils.exists(objectFS, "v3/content/common/reused.txt")).isFalse();
            assertThat(FileSystemUtils.exists(objectFS, "v1/content/common/reused.txt")).isTrue();

            // 4. Verify fixity block contains all 9 algorithms from 0009
            Fixity fixity = obj.getInventory().getFixity();
            assertThat(fixity).isNotNull();
            List<String> algNames = List.of("blake2b-160", "blake2b-256", "blake2b-384", "blake2b-512", "md5", "sha512", "sha256", "sha1", "size");
            for (String alg : algNames) {
                assertThat(fixity.getJsonMap().get(alg))
                        .as("Fixity block must contain entries for algorithm '%s'", alg)
                        .isNotNull()
                        .isNotEmpty();
            }

            // 5. Discover object through Storage Root
            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly(relFolder);

            // 6. Validate object
            ValidationStatus status = Ocfl.validateObject(objectFS);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();

            // 7. Extract Version 3 and verify content
            WritableFileSystem exportFS = new MemoryFileSystem();
            Ocfl.extract(objectFS, exportFS, VersionNumber.of(3));

            assertThat(FileSystemUtils.readString(exportFS, "common/reused.txt")).isEqualTo(reusedContent);
            assertThat(FileSystemUtils.readString(exportFS, "docs/manual.md")).isEqualTo(docContent);
            assertThat(FileSystemUtils.readString(exportFS, "update.txt")).isEqualTo("New update file");
        }
    }

    @Test
    @DisplayName("Should run multi-extension workflow on physical disk storage (@TempDir)")
    public void testMultiExtensionPhysicalDiskE2E(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("physical-repo");

        ExtensionFactory extFactory = GocflExtensions.createFactory();
        DirectCleanPathLayout0011Config config0011 = new DirectCleanPathLayout0011Config();
        config0011.setReplacementString("_");
        extFactory.addStorageRootDefaultExtension(new DirectCleanPathLayout0011Extension(config0011));
        extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

        var srFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
        var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());

        StorageRoot sr = srFactory.newStorageRoot();
        WritableFileSystem rootFS = FileSystemUtils.openLocal(rootPath);
        sr.withWriteFS(rootFS).withReadFS(rootFS);
        sr.getInitializer().init();

        String id = "urn:uuid:photo:2026:item?*1";
        String relFolder = sr.idToFolder(id);
        Path objectPath = rootPath.resolve(relFolder);
        Files.createDirectories(objectPath);

        OcflObject obj = objFactory.newObject();
        WritableFileSystem objectFS = FileSystemUtils.openLocal(objectPath);
        obj.withWriteFS(objectFS).withReadFS(objectFS);
        obj.getInitializer().init(id, DigestAlgorithm.SHA512, List.of());

        try (VersionWriter writer = obj.startUpdate("v1", "Bob", "mailto:bob@example.org")) {
            writer.addData("Clean path payload content", "sample.txt");
        }

        ValidationStatus status = Ocfl.validateObject(objectPath);
        assertThat(status.isValid()).isTrue();

        List<String> discovered = sr.getObjectFolders();
        assertThat(discovered).containsExactly(relFolder);
    }

    @Test
    @DisplayName("Should apply 0011-direct-clean-path-layout and NNNN-content-subpath to object content paths and extraction")
    public void testContentSubpathAnd0011DirectCleanPathLayoutE2E(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("ocfl-subpath-0011-repo");

        ExtensionFactory extFactory = GocflExtensions.createFactory();

        // 1. Content subpath extension: content -> "data"
        org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathConfig subpathConfig =
                new org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathConfig();
        subpathConfig.getSubPath().put("content", new org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathEntry("data", "data content"));
        extFactory.addObjectDefaultExtension(new org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathExtension(subpathConfig));

        // 2. 0011 direct clean path layout with utfEncode = true
        DirectCleanPathLayout0011Config config0011 = new DirectCleanPathLayout0011Config();
        config0011.setUtfEncode(true);
        extFactory.addObjectDefaultExtension(new DirectCleanPathLayout0011Extension(config0011));

        var srFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
        var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());

        StorageRoot sr = srFactory.newStorageRoot();
        WritableFileSystem rootFS = FileSystemUtils.openLocal(rootPath);
        sr.withWriteFS(rootFS).withReadFS(rootFS);
        sr.getInitializer().init();

        String id = "uid:testing123";
        Path objectPath = rootPath.resolve("testing123");
        Files.createDirectories(objectPath);

        OcflObject obj = objFactory.newObject();
        WritableFileSystem objectFS = FileSystemUtils.openLocal(objectPath);
        obj.withWriteFS(objectFS).withReadFS(objectFS);
        obj.getInitializer().init(id, DigestAlgorithm.SHA512, List.of());

        try (VersionWriter writer = obj.startUpdate("v1", "User", "mailto:user@example.org")) {
            // Add files with spaces and special characters
            writer.addData("Audio payload", "#1    audio/track [01].mp3");
            writer.addData("Document payload", "Together Elsewhere 01.docx");
        }

        // Check physical paths in v1/content/
        // Content subpath prepends 'data/' and 0011 encodes '#', spaces, '[', ']'
        // '#1    audio/track [01].mp3' -> 'data/=u00231=u0020=u0020=u0020=u0020audio/track=u0020=u005B01=u005D.mp3'
        // 'Together Elsewhere 01.docx' -> 'data/Together=u0020Elsewhere=u002001.docx'
        Path audioFile = objectPath.resolve("v1/content/data/=u00231=u0020=u0020=u0020=u0020audio/track=u0020=u005B01=u005D.mp3");
        Path docxFile = objectPath.resolve("v1/content/data/Together=u0020Elsewhere=u002001.docx");

        assertThat(Files.exists(audioFile)).as("Audio file should be placed in data/ with UTF-encoded characters").isTrue();
        assertThat(Files.exists(docxFile)).as("Docx file should be placed in data/ with UTF-encoded spaces").isTrue();

        // Validate object
        ValidationStatus status = Ocfl.validateObject(objectPath);
        assertThat(status.isValid()).isTrue();

        // Extract and verify that files are extracted to clean original logical paths
        Path exportDir = tempDir.resolve("export");
        Files.createDirectories(exportDir);
        Ocfl.extract(objectPath, exportDir, VersionNumber.of(1), false, "content", extFactory, OcflLogger.nop());

        assertThat(Files.exists(exportDir.resolve("#1    audio/track [01].mp3"))).isTrue();
        assertThat(Files.exists(exportDir.resolve("Together Elsewhere 01.docx"))).isTrue();
        assertThat(Files.readString(exportDir.resolve("Together Elsewhere 01.docx"))).isEqualTo("Document payload");
    }
}
