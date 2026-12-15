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
package org.objectspace.gocfl.ocfl.inventory.impl.v11;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.InventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for creating OCFL 1.1 inventory components.
 */
public class InventoryFactoryV11 implements InventoryFactory {

    public static final InventoryFactoryV11 INSTANCE = new InventoryFactoryV11();

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V1_1;
    }

    @Override
    public InventoryV11 newInventory() {
        return new InventoryV11();
    }

    @Override
    public InventoryV11 newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return new InventoryV11(id, digestAlgorithm);
    }

    @Override
    public VersionsV11 newVersions() {
        return new VersionsV11();
    }

    @Override
    public VersionV11 newVersion() {
        return new VersionV11();
    }

    @Override
    public VersionV11 newVersion(VersionNumber versionNumber) {
        return new VersionV11(versionNumber);
    }

    @Override
    public StateV11 newState() {
        return new StateV11();
    }

    @Override
    public UserV11 newUser(String name, String address) {
        return new UserV11(name, address);
    }

    @Override
    public ManifestV11 newManifest() {
        return new ManifestV11();
    }

    @Override
    public FixityV11 newFixity() {
        return new FixityV11();
    }
}
