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
package org.objectspace.gocfl.ocfl.inventory.impl.v20;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.InventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for creating OCFL 2.0 inventory components.
 */
public class InventoryFactoryV20 implements InventoryFactory {

    public static final InventoryFactoryV20 INSTANCE = new InventoryFactoryV20();

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V2_0;
    }

    @Override
    public InventoryV20 newInventory() {
        return new InventoryV20();
    }

    @Override
    public InventoryV20 newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return new InventoryV20(id, digestAlgorithm);
    }

    @Override
    public VersionsV20 newVersions() {
        return new VersionsV20();
    }

    @Override
    public VersionV20 newVersion() {
        return new VersionV20();
    }

    @Override
    public VersionV20 newVersion(VersionNumber versionNumber) {
        return new VersionV20(versionNumber);
    }

    @Override
    public StateV20 newState() {
        return new StateV20();
    }

    @Override
    public UserV20 newUser(String name, String address) {
        return new UserV20(name, address);
    }

    @Override
    public ManifestV20 newManifest() {
        return new ManifestV20();
    }

    @Override
    public FixityV20 newFixity() {
        return new FixityV20();
    }
}
