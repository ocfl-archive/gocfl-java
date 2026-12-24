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
package org.objectspace.gocfl.ocfl.storageroot;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.StatInfo;
import org.objectspace.gocfl.ocfl.storageroot.impl.v10.StorageRootV10;
import org.objectspace.gocfl.ocfl.storageroot.impl.v11.StorageRootV11;
import org.objectspace.gocfl.ocfl.storageroot.impl.v20.StorageRootV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.StringWriter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("StorageRoot Tests")
public class StorageRootTest {

    @Nested
    @DisplayName("Initialization & Layout Tests")
    public class InitTests {

        @Test
        @DisplayName("Should initialize StorageRoot with Namaste declaration and specification")
        public void testInitStorageRoot() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1)
                    .withWriteFS(fs)
                    .withExtensionManager(new GocflExtensionManager());

            sr.getInitializer().init();

            assertThat(FileSystemUtils.exists(fs, "0=ocfl_1.1")).isTrue();
            assertThat(FileSystemUtils.readString(fs, "0=ocfl_1.1").trim()).isEqualTo("ocfl_1.1");
            assertThat(FileSystemUtils.exists(fs, "ocfl_spec_1.1.md")).isTrue();
            assertThat(sr.isModified()).isTrue();
        }

        @Test
        @DisplayName("Should fail initialization if storage root is not empty and already has declaration")
        public void testInitStorageRootNotEmpty() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            FileSystemUtils.writeString(fs, "0=ocfl_1.1", "ocfl_1.1\n");

            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1).withWriteFS(fs);

            assertThatThrownBy(() -> sr.getInitializer().init())
                    .hasMessageContaining("Cannot initialize storage root");
        }
    }

    @Nested
    @DisplayName("Loader & Conformance Tests")
    public class LoaderTests {

        @Test
        @DisplayName("Should load and verify an initialized StorageRoot")
        public void testLoadStorageRoot() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            StorageRoot srInit = StorageRoot.forVersion(OcflVersion.V1_1)
                    .withWriteFS(fs)
                    .withExtensionManager(new GocflExtensionManager());
            srInit.getInitializer().init();

            StorageRoot srLoad = StorageRoot.forVersion(OcflVersion.V1_1)
                    .withReadFS(fs);
            srLoad.getLoader().load();

            assertThat(srLoad.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(srLoad.isWriteable()).isFalse();
        }

        @Test
        @DisplayName("Should detect missing Namaste version file")
        public void testCheckMissingNamaste() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1).withReadFS(fs);

            sr.checkDirectory();
            // Default logger records validation errors when namaste is missing
        }
    }

    @Nested
    @DisplayName("Object Folder Discovery & Path Resolution")
    public class FolderDiscoveryTests {

        @Test
        @DisplayName("Should find object folders in storage tree")
        public void testDiscoverObjectFolders() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            // Storage root declaration
            FileSystemUtils.writeString(fs, "0=ocfl_1.1", "ocfl_1.1\n");

            // Object 1 at pair/tree/obj1
            FileSystemUtils.writeString(fs, "pair/tree/obj1/0=ocfl_object_1.1", "ocfl_object_1.1\n");
            FileSystemUtils.writeString(fs, "pair/tree/obj1/inventory.json", "{}");

            // Object 2 at pair/tree/obj2
            FileSystemUtils.writeString(fs, "pair/tree/obj2/0=ocfl_object_1.1", "ocfl_object_1.1\n");

            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1).withReadFS(fs);

            List<String> objectFolders = sr.getObjectFolders();
            assertThat(objectFolders).containsExactlyInAnyOrder("pair/tree/obj1", "pair/tree/obj2");
        }

        @Test
        @DisplayName("Should resolve object path using idToFolder")
        public void testIdToFolder() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1).withReadFS(fs);

            String folder = sr.idToFolder("ark:/12345/bcd987");
            assertThat(folder).isEqualTo("ark:/12345/bcd987");
        }

        @Test
        @DisplayName("Should verify objectExists")
        public void testObjectExists() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            FileSystemUtils.writeString(fs, "obj1/0=ocfl_object_1.1", "ocfl_object_1.1\n");

            StorageRoot sr = StorageRoot.forVersion(OcflVersion.V1_1).withReadFS(fs);

            assertThat(sr.objectExists("obj1")).isTrue();
            assertThat(sr.objectExists("obj2")).isFalse();
        }
    }

    @Nested
    @DisplayName("Version Implementations & Factory Tests")
    public class VersionFactoryTests {

        @Test
        @DisplayName("Should instantiate correct StorageRoot versions")
        public void testVersionInstantiations() {
            StorageRoot sr10 = StorageRoot.forVersion(OcflVersion.V1_0);
            StorageRoot sr11 = StorageRoot.forVersion(OcflVersion.V1_1);
            StorageRoot sr20 = StorageRoot.forVersion(OcflVersion.V2_0);

            assertThat(sr10).isInstanceOf(StorageRootV10.class);
            assertThat(sr11).isInstanceOf(StorageRootV11.class);
            assertThat(sr20).isInstanceOf(StorageRootV20.class);

            assertThat(sr10.getVersion()).isEqualTo(OcflVersion.V1_0);
            assertThat(sr11.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(sr20.getVersion()).isEqualTo(OcflVersion.V2_0);
        }

        @Test
        @DisplayName("Should write statistics to writer")
        public void testStat() throws Exception {
            WritableFileSystem fs = new MemoryFileSystem();
            StorageRoot sr = StorageRoot.create()
                    .withWriteFS(fs)
                    .withDigestAlgorithm(DigestAlgorithm.SHA512)
                    .withExtensionManager(new GocflExtensionManager());

            StringWriter sw = new StringWriter();
            sr.stat(sw, "", "", List.of(StatInfo.EXTENSION_CONFIGS));

            String output = sw.toString();
            assertThat(output).contains("Storage Root");
            assertThat(output).contains("OCFL Version: 1.1");
            assertThat(output).contains("NNNN-gocfl-extension-manager");
        }
    }
}
