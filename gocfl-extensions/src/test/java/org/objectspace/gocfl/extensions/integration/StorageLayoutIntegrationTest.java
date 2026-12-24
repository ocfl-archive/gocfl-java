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

import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.extensions.layout0002.FlatDirectStorageLayout0002Extension;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Config;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Extension;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Config;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Extension;
import org.objectspace.gocfl.extensions.layout0006.FlatOmitPrefixStorageLayout0006Config;
import org.objectspace.gocfl.extensions.layout0006.FlatOmitPrefixStorageLayout0006Extension;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Config;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Extension;
import org.objectspace.gocfl.extensions.layout0010.DifferentialNTupleOmitPrefixStorageLayout0010Config;
import org.objectspace.gocfl.extensions.layout0010.DifferentialNTupleOmitPrefixStorageLayout0010Extension;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Config;
import org.objectspace.gocfl.extensions.layout0011.DirectCleanPathLayout0011Extension;
import org.objectspace.gocfl.extensions.layout0012.HashAndNoPrefixIdNTupleStorageLayout0012Config;
import org.objectspace.gocfl.extensions.layout0012.HashAndNoPrefixIdNTupleStorageLayout0012Extension;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end integration tests for all OCFL layout extensions (0002, 0003, 0004, 0006, 0007, 0010, 0011, 0012)
 * in realistic Storage Root and Object environments.
 *
 * @author Juergen Enge
 */
@DisplayName("Storage Layout Extensions Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class StorageLayoutIntegrationTest {

    @Nested
    @DisplayName("0002 Flat Direct Storage Layout E2E")
    public class Layout0002Tests {

        @Test
        @DisplayName("Should create storage root and objects with direct 1:1 path mapping")
        public void test0002LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0002");
            Extension layoutExt = new FlatDirectStorageLayout0002Extension();

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);
            assertThat(sr.idToFolder("my-object-1")).isEqualTo("my-object-1");
            assertThat(sr.idToFolder("ark:/12345/bcd987")).isEqualTo("ark:/12345/bcd987");

            // Verify layout config files
            assertThat(Files.exists(rootPath.resolve("ocfl_layout.json"))).isTrue();
            assertThat(Files.readString(rootPath.resolve("ocfl_layout.json"))).contains("0002-flat-direct-storage-layout");

            // Create objects
            createObjectAndCommitVersion(rootPath, sr.idToFolder("object-alpha"), "object-alpha", "Alpha content");
            createObjectAndCommitVersion(rootPath, sr.idToFolder("object-beta"), "object-beta", "Beta content");

            // Scan storage root for objects
            List<String> objectFolders = sr.getObjectFolders();
            assertThat(objectFolders).containsExactlyInAnyOrder("object-alpha", "object-beta");

            // Validate objects
            for (String folder : objectFolders) {
                ValidationStatus status = Ocfl.validateObject(rootPath.resolve(folder));
                assertThat(status.isValid()).isTrue();
            }
        }
    }

    @Nested
    @DisplayName("0003 Hash and ID N-Tuple Storage Layout E2E")
    public class Layout0003Tests {

        @Test
        @DisplayName("Should create hashed N-tuple encapsulation folders and discover objects")
        public void test0003LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0003");
            Extension layoutExt = new HashAndIdNTupleStorageLayout0003Extension(
                    new HashAndIdNTupleStorageLayout0003Config("0003-hash-and-id-n-tuple-storage-layout", "sha256", 3, 3)
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            // sha256("object-01") starts with 3c0ff4240... -> 3c0/ff4/240/object-01
            String relFolder = sr.idToFolder("object-01");
            assertThat(relFolder).isEqualTo("3c0/ff4/240/object-01");

            createObjectAndCommitVersion(rootPath, relFolder, "object-01", "Payload inside 0003 layout");

            // Discover and validate
            List<String> objectFolders = sr.getObjectFolders();
            assertThat(objectFolders).hasSize(1);
            assertThat(objectFolders.get(0)).isEqualTo(relFolder);

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(objectFolders.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("0004 Hashed N-Tuple Storage Layout E2E")
    public class Layout0004Tests {

        @Test
        @DisplayName("Should create full hashed N-tuple hierarchy and validate objects")
        public void test0004LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0004");
            Extension layoutExt = new HashedNTupleStorageLayout0004Extension(
                    new HashedNTupleStorageLayout0004Config("0004-hashed-n-tuple-storage-layout", "sha256", 3, 3, false)
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String id1 = "object-01";
            String id2 = "urn:nbn:de:12345-6789";

            String folder1 = sr.idToFolder(id1);
            String folder2 = sr.idToFolder(id2);

            createObjectAndCommitVersion(rootPath, folder1, id1, "Hashed payload 1");
            createObjectAndCommitVersion(rootPath, folder2, id2, "Hashed payload 2");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactlyInAnyOrder(folder1, folder2);

            for (String folder : discovered) {
                ValidationStatus status = Ocfl.validateObject(rootPath.resolve(folder));
                assertThat(status.isValid()).isTrue();
            }
        }
    }

    @Nested
    @DisplayName("0006 Flat Omit Prefix Storage Layout E2E")
    public class Layout0006Tests {

        @Test
        @DisplayName("Should omit namespace prefix and store flatly")
        public void test0006LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0006");
            Extension layoutExt = new FlatOmitPrefixStorageLayout0006Extension(
                    new FlatOmitPrefixStorageLayout0006Config("0006-flat-omit-prefix-storage-layout", ":")
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String id = "https://example.org/item:12345";
            String folder = sr.idToFolder(id);
            assertThat(folder).isEqualTo("12345");

            createObjectAndCommitVersion(rootPath, folder, id, "Omitted prefix payload");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly("12345");

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(discovered.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("0007 N-Tuple Omit Prefix Storage Layout E2E")
    public class Layout0007Tests {

        @Test
        @DisplayName("Should omit prefix and create pairtree segments with zero padding")
        public void test0007LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0007");
            Extension layoutExt = new NTupleOmitPrefixStorageLayout0007Extension(
                    new NTupleOmitPrefixStorageLayout0007Config("0007-n-tuple-omit-prefix-storage-layout", ":", 3, 2, "left", false)
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String id = "https://example.org/item:42";
            String folder = sr.idToFolder(id);

            createObjectAndCommitVersion(rootPath, folder, id, "0007 layout item 42");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly(folder);

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(discovered.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("0010 Differential N-Tuple Omit Prefix Storage Layout E2E")
    public class Layout0010Tests {

        @Test
        @DisplayName("Should create differential tuple segments of variable length")
        public void test0010LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0010");
            Extension layoutExt = new DifferentialNTupleOmitPrefixStorageLayout0010Extension(
                    new DifferentialNTupleOmitPrefixStorageLayout0010Config("0010-differential-n-tuple-omit-prefix-storage-layout", ":", List.of(2, 4, 2), true)
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String id = "ark:/123456789:12345678";
            String folder = sr.idToFolder(id);
            createObjectAndCommitVersion(rootPath, folder, id, "Differential tuple payload");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly(folder);

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(discovered.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("0011 Direct Clean Path Layout E2E")
    public class Layout0011Tests {

        @Test
        @DisplayName("Should sanitize invalid filesystem characters with replacement")
        public void test0011LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0011");
            DirectCleanPathLayout0011Config config0011 = new DirectCleanPathLayout0011Config();
            config0011.setReplacementString("_");
            Extension layoutExt = new DirectCleanPathLayout0011Extension(config0011);

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String idWithIllegalChars = "my<object>:name?*|1";
            String folder = sr.idToFolder(idWithIllegalChars);
            assertThat(folder).isEqualTo("my_object__name___1");

            createObjectAndCommitVersion(rootPath, folder, idWithIllegalChars, "Clean path sanitized payload");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly(folder);

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(discovered.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("0012 Hash and No Prefix ID N-Tuple Storage Layout E2E")
    public class Layout0012Tests {

        @Test
        @DisplayName("Should strip prefix and hash remainder into N-tuple folders")
        public void test0012LayoutE2E(@TempDir Path tempDir) throws Exception {
            Path rootPath = tempDir.resolve("sr-0012");
            Extension layoutExt = new HashAndNoPrefixIdNTupleStorageLayout0012Extension(
                    new HashAndNoPrefixIdNTupleStorageLayout0012Config("0012-hash-and-no-prefix-id-n-tuple-storage-layout", "sha256", 3, 2, List.of(":"))
            );

            StorageRoot sr = initStorageRootWithLayout(rootPath, layoutExt);

            String id = "urn:nbn:ch:bel-12345";
            String folder = sr.idToFolder(id);

            createObjectAndCommitVersion(rootPath, folder, id, "0012 hashed remainder payload");

            List<String> discovered = sr.getObjectFolders();
            assertThat(discovered).containsExactly(folder);

            ValidationStatus status = Ocfl.validateObject(rootPath.resolve(discovered.get(0)));
            assertThat(status.isValid()).isTrue();
        }
    }

    // Helper methods for clean E2E testing
    private StorageRoot initStorageRootWithLayout(Path rootPath, Extension layoutExtension) throws Exception {
        ExtensionFactory extFactory = GocflExtensions.createFactory();
        extFactory.addStorageRootDefaultExtension(layoutExtension);

        var srFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
        StorageRoot sr = srFactory.newStorageRoot();
        WritableFileSystem rootFS = FileSystemUtils.openLocal(rootPath);
        sr.withWriteFS(rootFS).withReadFS(rootFS);
        sr.getInitializer().init();
        return sr;
    }

    private void createObjectAndCommitVersion(Path storageRootPath, String relativeObjectFolder, String objectId, String content) throws Exception {
        Path objectPath = storageRootPath.resolve(relativeObjectFolder);
        Files.createDirectories(objectPath);

        OcflObject obj = Ocfl.initObject(objectPath, objectId, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        try (VersionWriter writer = obj.startUpdate("Initial version", "Layout Tester", "mailto:test@example.org")) {
            writer.addData(content, "data/content.txt");
            writer.addData("{\"id\": \"" + objectId + "\"}", "meta.json");
        }
    }
}
