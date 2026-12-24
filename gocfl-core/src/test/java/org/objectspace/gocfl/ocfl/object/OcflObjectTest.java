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
package org.objectspace.gocfl.ocfl.object;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.impl.v10.OcflObjectV10;
import org.objectspace.gocfl.ocfl.object.impl.v11.OcflObjectV11;
import org.objectspace.gocfl.ocfl.object.impl.v20.OcflObjectV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("OcflObject Tests")
public class OcflObjectTest {

    @Nested
    @DisplayName("Initialization Tests")
    public class InitTests {

        @Test
        @DisplayName("Should initialize object with Namaste declaration, extensions, and initial inventory")
        public void testInitObject() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1)
                    .withWriteFS(fs)
                    .withExtensionManager(new GocflExtensionManager());

            obj.getInitializer().init("ark:/12345/bcd987", DigestAlgorithm.SHA512, List.of(DigestAlgorithm.SHA1, DigestAlgorithm.MD5));

            assertThat(FileSystemUtils.exists(fs, "0=ocfl_object_1.1")).isTrue();
            assertThat(FileSystemUtils.readString(fs, "0=ocfl_object_1.1").trim()).isEqualTo("ocfl_object_1.1");
            assertThat(obj.getId()).isEqualTo("ark:/12345/bcd987");
            assertThat(obj.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);
        }

        @Test
        @DisplayName("Should reject blank object ID")
        public void testInitBlankId() {
            WritableFileSystem fs = new MemoryFileSystem();
            OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1).withWriteFS(fs);

            assertThatThrownBy(() -> obj.getInitializer().init("", DigestAlgorithm.SHA512, List.of()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Version Mutation & Commit Tests (VersionWriter)")
    public class VersionWriterTests {

        @Test
        @DisplayName("Should create v1 and v2, add files, rename, delete and write inventories")
        public void testVersionWriterMultiVersion() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1)
                    .withWriteFS(fs)
                    .withExtensionManager(new GocflExtensionManager());

            obj.getInitializer().init("urn:example:obj1", DigestAlgorithm.SHA512, List.of(DigestAlgorithm.MD5));

            // --- Version 1 ---
            try (VersionWriter vw1 = obj.startUpdate("Initial version", "Alice", "alice@example.org", false)) {
                vw1.addData("Hello World content\n".getBytes(StandardCharsets.UTF_8), "folder/hello.txt", true, "", false, false);
                vw1.addData("Second file data\n".getBytes(StandardCharsets.UTF_8), "data.txt", true, "", false, false);
            }

            assertThat(FileSystemUtils.exists(fs, "0=ocfl_object_1.1")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v1/content/folder/hello.txt")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v1/content/data.txt")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v1/inventory.json")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v1/inventory.json.sha512")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "inventory.json")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "inventory.json.sha512")).isTrue();
            assertThat(obj.getInventory().getHead().number()).isEqualTo(1);

            // --- Version 2 ---
            try (VersionWriter vw2 = obj.startUpdate("Second version with rename and delete", "Bob", "bob@example.org", false)) {
                vw2.renameFile("folder/hello.txt", "folder/greeting.txt", null);
                vw2.deleteFile("data.txt", null);
                vw2.addData("Third version file\n".getBytes(StandardCharsets.UTF_8), "new.txt", true, "", false, false);
            }

            assertThat(FileSystemUtils.exists(fs, "v2/content/new.txt")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v2/inventory.json")).isTrue();
            assertThat(FileSystemUtils.exists(fs, "v2/inventory.json.sha512")).isTrue();
            assertThat(obj.getInventory().getHead().number()).isEqualTo(2);

            // Check State of v2
            assertThat(obj.getInventory().getVersions().getVersion(VersionNumber.of(2)).getState().hasFile("folder/greeting.txt")).isTrue();
            assertThat(obj.getInventory().getVersions().getVersion(VersionNumber.of(2)).getState().hasFile("folder/hello.txt")).isFalse();
            assertThat(obj.getInventory().getVersions().getVersion(VersionNumber.of(2)).getState().hasFile("data.txt")).isFalse();
            assertThat(obj.getInventory().getVersions().getVersion(VersionNumber.of(2)).getState().hasFile("new.txt")).isTrue();
        }

        @Test
        @DisplayName("Should add folder from source filesystem")
        public void testAddFolder() throws Exception {
            WritableFileSystem objFS = new MemoryFileSystem();
            OcflObject obj = OcflObject.forVersion(OcflVersion.V1_1)
                    .withWriteFS(objFS);
            obj.getInitializer().init("urn:obj:folder", DigestAlgorithm.SHA512, List.of());

            WritableFileSystem sourceFS = new MemoryFileSystem();
            FileSystemUtils.writeString(sourceFS, "a.txt", "A");
            FileSystemUtils.writeString(sourceFS, "sub/b.txt", "B");

            try (VersionWriter vw = obj.startUpdate("Folder commit", "Carol", "carol@example.org", false)) {
                vw.addFolder(sourceFS, true, "");
            }

            assertThat(FileSystemUtils.exists(objFS, "v1/content/a.txt")).isTrue();
            assertThat(FileSystemUtils.exists(objFS, "v1/content/sub/b.txt")).isTrue();
        }
    }

    @Nested
    @DisplayName("Loader & Extractor Tests")
    public class LoaderAndExtractorTests {

        @Test
        @DisplayName("Should load committed object and extract version snapshot")
        public void testLoadAndExtract() throws Exception {
            WritableFileSystem objFS = new MemoryFileSystem();
            OcflObject objInit = OcflObject.create().withWriteFS(objFS);
            objInit.getInitializer().init("urn:example:extract-test", DigestAlgorithm.SHA512, List.of());

            try (VersionWriter vw = objInit.startUpdate("v1", "Dave", "dave@example.org", false)) {
                vw.addData("Document Text".getBytes(StandardCharsets.UTF_8), "docs/doc1.txt", false, "", false, false);
            }

            // Load from storage
            OcflObject objLoad = OcflObject.create().withReadFS(objFS);
            objLoad.getLoader().load();

            assertThat(objLoad.getId()).isEqualTo("urn:example:extract-test");
            assertThat(objLoad.getInventory().getHead().number()).isEqualTo(1);

            // Read file directly
            try (InputStream in = objLoad.getExtractor().getFileReader("docs/doc1.txt")) {
                String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertThat(content).isEqualTo("Document Text");
            }

            // Extract entire version to destination filesystem
            WritableFileSystem destFS = new MemoryFileSystem();
            objLoad.getExtractor().withDestFS(destFS).extract(VersionNumber.V1, false, "");

            assertThat(FileSystemUtils.exists(destFS, "docs/doc1.txt")).isTrue();
            assertThat(FileSystemUtils.readString(destFS, "docs/doc1.txt")).isEqualTo("Document Text");

            // Extract Metadata
            Metadata metadata = objLoad.getExtractor().getMetadata();
            assertThat(metadata.getId()).isEqualTo("urn:example:extract-test");
            assertThat(metadata.getHead()).isEqualTo(VersionNumber.V1);
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    public class ValidatorTests {

        @Test
        @DisplayName("Should pass validation for a conformant OCFL object")
        public void testValidateConformantObject() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            OcflObject obj = OcflObject.create().withWriteFS(fs);
            obj.getInitializer().init("urn:valid:obj", DigestAlgorithm.SHA512, List.of());

            try (VersionWriter vw = obj.startUpdate("v1", "Eve", "eve@example.org", false)) {
                vw.addData("Content".getBytes(StandardCharsets.UTF_8), "file.txt", false, "", false, false);
            }

            OcflLogger logger = OcflLogger.nop();
            Validator validator = obj.getValidator();
            if (validator instanceof org.objectspace.gocfl.ocfl.object.impl.DefaultObjectValidator dov) {
                dov.withLogger(logger);
            }

            validator.validate();
            assertThat(logger.isValid()).isTrue();
        }

        @Test
        @DisplayName("Should detect missing Namaste file during validation")
        public void testValidateMissingNamaste() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            // Object without 0=ocfl_object_...
            FileSystemUtils.writeString(fs, "inventory.json", "{}");

            OcflObject obj = OcflObject.create().withReadFS(fs);
            OcflLogger logger = OcflLogger.nop();
            Validator validator = obj.getValidator();
            if (validator instanceof org.objectspace.gocfl.ocfl.object.impl.DefaultObjectValidator dov) {
                dov.withLogger(logger);
            }

            validator.validate();
            assertThat(logger.isValid()).isFalse();
        }
    }

    @Nested
    @DisplayName("Version Implementations & Statistics Tests")
    public class VersionAndStatTests {

        @Test
        @DisplayName("Should instantiate correct Object versions")
        public void testVersionInstantiations() {
            OcflObject obj10 = OcflObject.forVersion(OcflVersion.V1_0);
            OcflObject obj11 = OcflObject.forVersion(OcflVersion.V1_1);
            OcflObject obj20 = OcflObject.forVersion(OcflVersion.V2_0);

            assertThat(obj10).isInstanceOf(OcflObjectV10.class);
            assertThat(obj11).isInstanceOf(OcflObjectV11.class);
            assertThat(obj20).isInstanceOf(OcflObjectV20.class);

            assertThat(obj10.getVersion()).isEqualTo(OcflVersion.V1_0);
            assertThat(obj11.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(obj20.getVersion()).isEqualTo(OcflVersion.V2_0);
        }

        @Test
        @DisplayName("Should write statistics for object")
        public void testObjectStat() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            OcflObject obj = OcflObject.create().withWriteFS(fs);
            obj.getInitializer().init("urn:stat:obj", DigestAlgorithm.SHA512, List.of());

            try (VersionWriter vw = obj.startUpdate("v1", "Frank", "frank@example.org", false)) {
                vw.addData("Sample".getBytes(StandardCharsets.UTF_8), "sample.txt", false, "", false, false);
            }

            StringWriter sw = new StringWriter();
            obj.stat(sw, List.of(StatInfo.OBJECT_VERSIONS, StatInfo.OBJECT_VERSION_STATE, StatInfo.OBJECT_MANIFEST));

            String output = sw.toString();
            assertThat(output).contains("[urn:stat:obj] Head: v1");
            assertThat(output).contains("[urn:stat:obj] Version v1");
            assertThat(output).contains("Frank (frank@example.org)");
            assertThat(output).contains("sample.txt");
        }
    }
}
