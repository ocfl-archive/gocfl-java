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
package org.objectspace.gocfl.ocfl.factory;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.factory.impl.v10.FactoryObjectV10;
import org.objectspace.gocfl.ocfl.factory.impl.v10.FactoryStorageRootV10;
import org.objectspace.gocfl.ocfl.factory.impl.v11.FactoryObjectV11;
import org.objectspace.gocfl.ocfl.factory.impl.v11.FactoryStorageRootV11;
import org.objectspace.gocfl.ocfl.factory.impl.v20.FactoryObjectV20;
import org.objectspace.gocfl.ocfl.factory.impl.v20.FactoryStorageRootV20;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.User;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.object.VersionFsMap;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OcflFactory Tests")
public class OcflFactoryTest {

    @Nested
    @DisplayName("Object Factory Tests")
    public class ObjectFactoryTests {

        @Test
        @DisplayName("Should create default FactoryObject targeting OCFL 1.1")
        public void testDefaultFactoryObject() {
            FactoryObject factory = OcflFactory.createObjectFactory();
            assertThat(factory).isInstanceOf(FactoryObjectV11.class);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(factory.getSpec()).isEqualTo(InventorySpec.SPEC_1_1);
            assertThat(factory.getExtensionFactory()).isNotNull();
            assertThat(factory.getLogger()).isNotNull();
        }

        @ParameterizedTest
        @EnumSource(OcflVersion.class)
        @DisplayName("Should create version-specific FactoryObject for all OCFL versions")
        public void testVersionedFactoryObject(OcflVersion version) {
            FactoryObject factory = OcflFactory.createObjectFactory(version);
            assertThat(factory.getVersion()).isEqualTo(version);

            switch (version) {
                case V1_0 -> {
                    assertThat(factory).isInstanceOf(FactoryObjectV10.class);
                    assertThat(factory.getSpec()).isEqualTo(InventorySpec.SPEC_1_0);
                }
                case V1_1 -> {
                    assertThat(factory).isInstanceOf(FactoryObjectV11.class);
                    assertThat(factory.getSpec()).isEqualTo(InventorySpec.SPEC_1_1);
                }
                case V2_0 -> {
                    assertThat(factory).isInstanceOf(FactoryObjectV20.class);
                    assertThat(factory.getSpec()).isEqualTo(InventorySpec.SPEC_2_0);
                }
            }
        }

        @Test
        @DisplayName("Should create all object and inventory sub-components")
        public void testSubComponentCreation() {
            FactoryObject factory = OcflFactory.createObjectFactory(OcflVersion.V1_1);

            OcflObject object = factory.newObject();
            assertThat(object).isNotNull();
            assertThat(object.getVersion()).isEqualTo(OcflVersion.V1_1);

            Loader loader = factory.newLoader();
            assertThat(loader).isNotNull();

            Initializer initializer = factory.newInitializer();
            assertThat(initializer).isNotNull();

            Validator validator = factory.newValidator();
            assertThat(validator).isNotNull();

            Extractor extractor = factory.newExtractor();
            assertThat(extractor).isNotNull();

            VersionWriter writer = factory.newVersionWriter();
            assertThat(writer).isNotNull();

            VersionFsMap fsMap = factory.newVersionFsMap();
            assertThat(fsMap).isNotNull();

            Inventory inventory = factory.newInventory("ark:/12345/bcd987", DigestAlgorithm.SHA512);
            assertThat(inventory).isNotNull();
            assertThat(inventory.getId()).isEqualTo("ark:/12345/bcd987");
            assertThat(inventory.getDigestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);

            Versions versions = factory.newVersions();
            assertThat(versions).isNotNull();

            Version version = factory.newVersion(VersionNumber.V1);
            assertThat(version).isNotNull();
            assertThat(version.getVersionNumber()).isEqualTo(VersionNumber.V1);

            State state = factory.newState();
            assertThat(state).isNotNull();

            User user = factory.newUser("Alice", "mailto:alice@example.org");
            assertThat(user).isNotNull();
            assertThat(user.getName()).isEqualTo("Alice");
            assertThat(user.getAddress()).isEqualTo("mailto:alice@example.org");

            Manifest manifest = factory.newManifest();
            assertThat(manifest).isNotNull();

            Fixity fixity = factory.newFixity();
            assertThat(fixity).isNotNull();
        }

        @Test
        @DisplayName("Should configure and clone FactoryObject")
        public void testConfigAndCopy() {
            FactoryObject factory = OcflFactory.createObjectFactory(OcflVersion.V1_1)
                    .withConfig("custom.option", "enabled")
                    .withConfig(Map.of("opt1", 123, "opt2", true))
                    .withLogger(OcflLogger.nop());

            assertThat(factory.getConfig()).containsEntry("opt1", 123);
            assertThat(factory.getConfig()).containsEntry("opt2", true);

            FactoryObject copy = factory.copy();
            assertThat(copy).isNotNull();
            assertThat(copy).isNotSameAs(factory);
            assertThat(copy.getVersion()).isEqualTo(factory.getVersion());
            assertThat(copy.getConfig()).isEqualTo(factory.getConfig());
        }
    }

    @Nested
    @DisplayName("Storage Root Factory Tests")
    public class StorageRootFactoryTests {

        @Test
        @DisplayName("Should create default FactoryStorageRoot targeting OCFL 1.1")
        public void testDefaultFactoryStorageRoot() {
            FactoryStorageRoot factory = OcflFactory.createStorageRootFactory();
            assertThat(factory).isInstanceOf(FactoryStorageRootV11.class);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V1_1);
            assertThat(factory.getExtensionFactory()).isNotNull();
            assertThat(factory.getLogger()).isNotNull();
        }

        @ParameterizedTest
        @EnumSource(OcflVersion.class)
        @DisplayName("Should create version-specific FactoryStorageRoot for all OCFL versions")
        public void testVersionedFactoryStorageRoot(OcflVersion version) {
            FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(version);
            assertThat(factory.getVersion()).isEqualTo(version);

            switch (version) {
                case V1_0 -> assertThat(factory).isInstanceOf(FactoryStorageRootV10.class);
                case V1_1 -> assertThat(factory).isInstanceOf(FactoryStorageRootV11.class);
                case V2_0 -> assertThat(factory).isInstanceOf(FactoryStorageRootV20.class);
            }
        }

        @Test
        @DisplayName("Should create storage root sub-components")
        public void testStorageRootSubComponents() {
            FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1);

            StorageRoot storageRoot = factory.newStorageRoot();
            assertThat(storageRoot).isNotNull();
            assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_1);

            StorageRootLoader loader = factory.newStorageRootLoader();
            assertThat(loader).isNotNull();

            StorageRootInitializer initializer = factory.newStorageRootInitializer();
            assertThat(initializer).isNotNull();
        }

        @Test
        @DisplayName("Should configure and clone FactoryStorageRoot")
        public void testConfigAndCopy() {
            FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1)
                    .withConfig("storage.layout", "pairtree")
                    .withLogger(OcflLogger.nop());

            assertThat(factory.getConfig()).containsEntry("storage.layout", "pairtree");

            FactoryStorageRoot copy = factory.copy();
            assertThat(copy).isNotNull();
            assertThat(copy).isNotSameAs(factory);
            assertThat(copy.getVersion()).isEqualTo(factory.getVersion());
            assertThat(copy.getConfig()).isEqualTo(factory.getConfig());
        }
    }

    @Nested
    @DisplayName("Convenience Helpers")
    public class ConvenienceHelperTests {

        @Test
        @DisplayName("Should instantiate objects directly via facade")
        public void testDirectCreation() {
            OcflObject defaultObj = OcflFactory.createObject();
            assertThat(defaultObj).isNotNull();
            assertThat(defaultObj.getVersion()).isEqualTo(OcflVersion.V1_1);

            OcflObject v10Obj = OcflFactory.createObject(OcflVersion.V1_0);
            assertThat(v10Obj.getVersion()).isEqualTo(OcflVersion.V1_0);

            StorageRoot defaultRoot = OcflFactory.createStorageRoot();
            assertThat(defaultRoot).isNotNull();
            assertThat(defaultRoot.getVersion()).isEqualTo(OcflVersion.V1_1);

            StorageRoot v20Root = OcflFactory.createStorageRoot(OcflVersion.V2_0);
            assertThat(v20Root.getVersion()).isEqualTo(OcflVersion.V2_0);
        }
    }
}
