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
package org.objectspace.gocfl.ocfl.inventory.impl;

import org.objectspace.gocfl.ocfl.inventory.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.*;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Objects;

/**
 * Standard factory implementation for creating OCFL inventory components version-specifically.
 */
public class DefaultInventoryFactory implements InventoryFactory {

    /**
     * Default factory singleton for standard OCFL 1.1.
     */
    public static final DefaultInventoryFactory DEFAULT = new DefaultInventoryFactory(OcflVersion.DEFAULT);

    /**
     * Factory singleton for OCFL 1.0.
     */
    public static final DefaultInventoryFactory V1_0 = new DefaultInventoryFactory(OcflVersion.V1_0);

    /**
     * Factory singleton for OCFL 1.1.
     */
    public static final DefaultInventoryFactory V1_1 = new DefaultInventoryFactory(OcflVersion.V1_1);

    /**
     * Factory singleton for OCFL 2.0.
     */
    public static final DefaultInventoryFactory V2_0 = new DefaultInventoryFactory(OcflVersion.V2_0);

    private final OcflVersion ocflVersion;

    /**
     * Constructs a factory targeting the specified OCFL specification version.
     *
     * @param ocflVersion target OCFL version
     */
    public DefaultInventoryFactory(OcflVersion ocflVersion) {
        this.ocflVersion = Objects.requireNonNull(ocflVersion, "ocflVersion must not be null");
    }

    @Override
    public OcflVersion getVersion() {
        return ocflVersion;
    }

    @Override
    public Inventory newInventory() {
        return switch (ocflVersion) {
            case V1_0 -> new InventoryV10();
            case V1_1 -> new InventoryV11();
            case V2_0 -> new InventoryV20();
        };
    }

    @Override
    public Inventory newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return switch (ocflVersion) {
            case V1_0 -> new InventoryV10(id, digestAlgorithm);
            case V1_1 -> new InventoryV11(id, digestAlgorithm);
            case V2_0 -> new InventoryV20(id, digestAlgorithm);
        };
    }

    @Override
    public Versions newVersions() {
        return switch (ocflVersion) {
            case V1_0 -> new VersionsV10();
            case V1_1 -> new VersionsV11();
            case V2_0 -> new VersionsV20();
        };
    }

    @Override
    public Version newVersion() {
        return switch (ocflVersion) {
            case V1_0 -> new VersionV10();
            case V1_1 -> new VersionV11();
            case V2_0 -> new VersionV20();
        };
    }

    @Override
    public Version newVersion(VersionNumber versionNumber) {
        return switch (ocflVersion) {
            case V1_0 -> new VersionV10(versionNumber);
            case V1_1 -> new VersionV11(versionNumber);
            case V2_0 -> new VersionV20(versionNumber);
        };
    }

    @Override
    public State newState() {
        return switch (ocflVersion) {
            case V1_0 -> new StateV10();
            case V1_1 -> new StateV11();
            case V2_0 -> new StateV20();
        };
    }

    @Override
    public User newUser(String name, String address) {
        return switch (ocflVersion) {
            case V1_0 -> new UserV10(name, address);
            case V1_1 -> new UserV11(name, address);
            case V2_0 -> new UserV20(name, address);
        };
    }

    @Override
    public Manifest newManifest() {
        return switch (ocflVersion) {
            case V1_0 -> new ManifestV10();
            case V1_1 -> new ManifestV11();
            case V2_0 -> new ManifestV20();
        };
    }

    @Override
    public Fixity newFixity() {
        return switch (ocflVersion) {
            case V1_0 -> new FixityV10();
            case V1_1 -> new FixityV11();
            case V2_0 -> new FixityV20();
        };
    }
}
