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

import org.objectspace.gocfl.ocfl.inventory.impl.DefaultInventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryFactoryV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryFactoryV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.InventoryFactoryV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory interface for instantiating version-specific OCFL inventory components.
 * <p>
 * Corresponds to {@code inventory.Factory} in the Go {@code gocfl} implementation.
 * Implementations of this factory create {@link Inventory}, {@link Versions}, {@link Version},
 * {@link State}, {@link Manifest}, {@link Fixity}, and {@link User} instances tailored to a
 * specific OCFL specification version (OCFL 1.0, 1.1, or 2.0).
 *
 * @see #forVersion(OcflVersion)
 * @see #defaultFactory()
 */
public interface InventoryFactory {

    /**
     * Returns the target OCFL specification version produced by this factory.
     *
     * @return the OCFL version
     */
    OcflVersion getVersion();

    /**
     * Creates a new empty {@link Inventory} instance for the target OCFL version.
     *
     * @return a new inventory instance
     */
    Inventory newInventory();

    /**
     * Creates a new {@link Inventory} instance with the specified object ID and digest algorithm.
     *
     * @param id unique object identifier
     * @param digestAlgorithm primary digest algorithm
     * @return a new inventory instance
     */
    Inventory newInventory(String id, DigestAlgorithm digestAlgorithm);

    /**
     * Creates a new empty {@link Versions} collection instance for the target OCFL version.
     *
     * @return a new versions collection
     */
    Versions newVersions();

    /**
     * Creates a new empty {@link Version} instance.
     *
     * @return a new version instance
     */
    Version newVersion();

    /**
     * Creates a new {@link Version} instance initialized with the specified version number.
     *
     * @param versionNumber version number
     * @return a new version instance
     */
    Version newVersion(VersionNumber versionNumber);

    /**
     * Creates a new empty {@link State} instance for the target OCFL version.
     *
     * @return a new state instance
     */
    State newState();

    /**
     * Creates a new {@link User} instance with author metadata.
     *
     * @param name author name
     * @param address author email or URI address (e.g. {@code "mailto:alice@example.org"})
     * @return a new user instance
     */
    User newUser(String name, String address);

    /**
     * Creates a new empty {@link Manifest} instance for the target OCFL version.
     *
     * @return a new manifest instance
     */
    Manifest newManifest();

    /**
     * Creates a new empty {@link Fixity} instance for the target OCFL version.
     *
     * @return a new fixity instance
     */
    Fixity newFixity();

    /**
     * Returns an {@link InventoryFactory} singleton for the specified {@link OcflVersion}.
     *
     * @param version target OCFL specification version (defaults to {@link OcflVersion#DEFAULT} if null)
     * @return the corresponding inventory factory
     */
    static InventoryFactory forVersion(OcflVersion version) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> InventoryFactoryV10.INSTANCE;
            case V1_1 -> InventoryFactoryV11.INSTANCE;
            case V2_0 -> InventoryFactoryV20.INSTANCE;
        };
    }

    /**
     * Returns the default {@link InventoryFactory} targeting OCFL 1.1.
     *
     * @return the default inventory factory
     */
    static InventoryFactory defaultFactory() {
        return InventoryFactoryV11.INSTANCE;
    }
}
