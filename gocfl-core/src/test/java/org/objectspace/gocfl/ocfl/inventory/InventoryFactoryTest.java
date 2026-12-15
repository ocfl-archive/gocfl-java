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
package org.objectspace.gocfl.ocfl.inventory;

import org.objectspace.gocfl.ocfl.inventory.impl.v10.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.*;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Inventory Version Classes & Factory Tests")
public class InventoryFactoryTest {

    @Nested
    @DisplayName("OCFL 1.0 Components (impl.v10)")
    public class V10Tests {

        @Test
        @DisplayName("Should create all OCFL 1.0 components via factory")
        public void testV10Factory() {
            InventoryFactory factory = InventoryFactory.forVersion(OcflVersion.V1_0);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V1_0);

            Inventory inv = factory.newInventory("urn:test:obj10", DigestAlgorithm.SHA512);
            assertThat(inv).isInstanceOf(InventoryV10.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_1_0);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V1_0);

            Versions versions = factory.newVersions();
            assertThat(versions).isInstanceOf(VersionsV10.class);

            Version version = factory.newVersion(VersionNumber.V1);
            assertThat(version).isInstanceOf(VersionV10.class);

            Manifest manifest = factory.newManifest();
            assertThat(manifest).isInstanceOf(ManifestV10.class);

            State state = factory.newState();
            assertThat(state).isInstanceOf(StateV10.class);

            Fixity fixity = factory.newFixity();
            assertThat(fixity).isInstanceOf(FixityV10.class);

            User user = factory.newUser("Author 1.0", "mailto:author@example.com");
            assertThat(user).isInstanceOf(UserV10.class);
            assertThat(user.getName()).isEqualTo("Author 1.0");
        }
    }

    @Nested
    @DisplayName("OCFL 1.1 Components (impl.v11)")
    public class V11Tests {

        @Test
        @DisplayName("Should create all OCFL 1.1 components via factory")
        public void testV11Factory() {
            InventoryFactory factory = InventoryFactory.forVersion(OcflVersion.V1_1);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V1_1);

            Inventory inv = factory.newInventory("urn:test:obj11", DigestAlgorithm.SHA512);
            assertThat(inv).isInstanceOf(InventoryV11.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_1_1);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V1_1);

            Versions versions = factory.newVersions();
            assertThat(versions).isInstanceOf(VersionsV11.class);

            Version version = factory.newVersion(VersionNumber.V1);
            assertThat(version).isInstanceOf(VersionV11.class);

            Manifest manifest = factory.newManifest();
            assertThat(manifest).isInstanceOf(ManifestV11.class);

            State state = factory.newState();
            assertThat(state).isInstanceOf(StateV11.class);

            Fixity fixity = factory.newFixity();
            assertThat(fixity).isInstanceOf(FixityV11.class);

            User user = factory.newUser("Author 1.1", "mailto:author@example.com");
            assertThat(user).isInstanceOf(UserV11.class);
        }
    }

    @Nested
    @DisplayName("OCFL 2.0 Components (impl.v20)")
    public class V20Tests {

        @Test
        @DisplayName("Should create all OCFL 2.0 components via factory")
        public void testV20Factory() {
            InventoryFactory factory = InventoryFactory.forVersion(OcflVersion.V2_0);
            assertThat(factory.getVersion()).isEqualTo(OcflVersion.V2_0);

            Inventory inv = factory.newInventory("urn:test:obj20", DigestAlgorithm.SHA512);
            assertThat(inv).isInstanceOf(InventoryV20.class);
            assertThat(inv.getSpec()).isEqualTo(InventorySpec.SPEC_2_0);
            assertThat(inv.getVersion()).isEqualTo(OcflVersion.V2_0);

            Versions versions = factory.newVersions();
            assertThat(versions).isInstanceOf(VersionsV20.class);

            Version version = factory.newVersion(VersionNumber.V1);
            assertThat(version).isInstanceOf(VersionV20.class);

            Manifest manifest = factory.newManifest();
            assertThat(manifest).isInstanceOf(ManifestV20.class);

            State state = factory.newState();
            assertThat(state).isInstanceOf(StateV20.class);

            Fixity fixity = factory.newFixity();
            assertThat(fixity).isInstanceOf(FixityV20.class);

            User user = factory.newUser("Author 2.0", "mailto:author@example.com");
            assertThat(user).isInstanceOf(UserV20.class);
        }
    }
}
