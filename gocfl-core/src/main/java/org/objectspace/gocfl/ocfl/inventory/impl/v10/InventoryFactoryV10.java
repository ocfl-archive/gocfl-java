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
package org.objectspace.gocfl.ocfl.inventory.impl.v10;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.InventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for creating OCFL 1.0 inventory components.
 */
public class InventoryFactoryV10 implements InventoryFactory {

    public static final InventoryFactoryV10 INSTANCE = new InventoryFactoryV10();

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V1_0;
    }

    @Override
    public InventoryV10 newInventory() {
        return new InventoryV10();
    }

    @Override
    public InventoryV10 newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return new InventoryV10(id, digestAlgorithm);
    }

    @Override
    public VersionsV10 newVersions() {
        return new VersionsV10();
    }

    @Override
    public VersionV10 newVersion() {
        return new VersionV10();
    }

    @Override
    public VersionV10 newVersion(VersionNumber versionNumber) {
        return new VersionV10(versionNumber);
    }

    @Override
    public StateV10 newState() {
        return new StateV10();
    }

    @Override
    public UserV10 newUser(String name, String address) {
        return new UserV10(name, address);
    }

    @Override
    public ManifestV10 newManifest() {
        return new ManifestV10();
    }

    @Override
    public FixityV10 newFixity() {
        return new FixityV10();
    }
}
