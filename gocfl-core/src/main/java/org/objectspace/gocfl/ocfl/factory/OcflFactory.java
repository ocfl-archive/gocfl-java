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
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Central entry point and facade for creating version-aware OCFL Unified Factories.
 * <p>
 * Corresponds to the top-level factory constructors {@code ocfl.NewFactoryObject} and
 * {@code ocfl.NewFactoryStorageRoot} in the Go {@code gocfl} library.
 *
 * <h2>Usage Examples</h2>
 * <pre>{@code
 * // 1. Create a unified object factory for OCFL 1.1
 * FactoryObject objectFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1);
 * OcflObject object = objectFactory.newObject();
 *
 * // 2. Create a configured storage root factory with custom logger
 * FactoryStorageRoot storageRootFactory = OcflFactory.createStorageRootFactory(
 *     OcflVersion.V1_1,
 *     ExtensionFactory.create(),
 *     myLogger
 * );
 * StorageRoot storageRoot = storageRootFactory.newStorageRoot();
 * }</pre>
 *
 * @see FactoryObject
 * @see FactoryStorageRoot
 */
public final class OcflFactory {

    private OcflFactory() {
        // Utility class
    }

    /**
     * Creates a {@link FactoryObject} for the default OCFL specification version (OCFL 1.1)
     * using the default extension factory and no-op logger.
     *
     * @return unified object factory
     */
    public static FactoryObject createObjectFactory() {
        return createObjectFactory(OcflVersion.DEFAULT);
    }

    /**
     * Creates a {@link FactoryObject} for the specified OCFL specification version
     * using the default extension factory and no-op logger.
     *
     * @param version OCFL specification version (falls back to default if null)
     * @return unified object factory
     */
    public static FactoryObject createObjectFactory(OcflVersion version) {
        return createObjectFactory(version, ExtensionFactory.create(), OcflLogger.nop());
    }

    /**
     * Creates a {@link FactoryObject} for the specified OCFL specification version,
     * extension factory, and logger.
     *
     * @param version OCFL specification version
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     * @return unified object factory
     */
    public static FactoryObject createObjectFactory(OcflVersion version,
                                                   ExtensionFactory extensionFactory,
                                                   OcflLogger logger) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> new FactoryObjectV10(extensionFactory, logger);
            case V1_1 -> new FactoryObjectV11(extensionFactory, logger);
            case V2_0 -> new FactoryObjectV20(extensionFactory, logger);
            default -> new FactoryObjectV11(extensionFactory, logger);
        };
    }

    /**
     * Creates a {@link FactoryStorageRoot} for the default OCFL specification version (OCFL 1.1)
     * using the default extension factory and no-op logger.
     *
     * @return unified storage root factory
     */
    public static FactoryStorageRoot createStorageRootFactory() {
        return createStorageRootFactory(OcflVersion.DEFAULT);
    }

    /**
     * Creates a {@link FactoryStorageRoot} for the specified OCFL specification version
     * using the default extension factory and no-op logger.
     *
     * @param version OCFL specification version (falls back to default if null)
     * @return unified storage root factory
     */
    public static FactoryStorageRoot createStorageRootFactory(OcflVersion version) {
        return createStorageRootFactory(version, ExtensionFactory.create(), OcflLogger.nop());
    }

    /**
     * Creates a {@link FactoryStorageRoot} for the specified OCFL specification version,
     * extension factory, and logger.
     *
     * @param version OCFL specification version
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     * @return unified storage root factory
     */
    public static FactoryStorageRoot createStorageRootFactory(OcflVersion version,
                                                             ExtensionFactory extensionFactory,
                                                             OcflLogger logger) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> new FactoryStorageRootV10(extensionFactory, logger);
            case V1_1 -> new FactoryStorageRootV11(extensionFactory, logger);
            case V2_0 -> new FactoryStorageRootV20(extensionFactory, logger);
            default -> new FactoryStorageRootV11(extensionFactory, logger);
        };
    }

    /**
     * Convenience method to create a new uninitialized {@link OcflObject} targeting the default OCFL version (1.1).
     *
     * @return new OCFL object instance
     */
    public static OcflObject createObject() {
        return createObjectFactory().newObject();
    }

    /**
     * Convenience method to create a new uninitialized {@link OcflObject} targeting the specified OCFL version.
     *
     * @param version OCFL version
     * @return new OCFL object instance
     */
    public static OcflObject createObject(OcflVersion version) {
        return createObjectFactory(version).newObject();
    }

    /**
     * Convenience method to create a new uninitialized {@link StorageRoot} targeting the default OCFL version (1.1).
     *
     * @return new storage root instance
     */
    public static StorageRoot createStorageRoot() {
        return createStorageRootFactory().newStorageRoot();
    }

    /**
     * Convenience method to create a new uninitialized {@link StorageRoot} targeting the specified OCFL version.
     *
     * @param version OCFL version
     * @return new storage root instance
     */
    public static StorageRoot createStorageRoot(OcflVersion version) {
        return createStorageRootFactory(version).newStorageRoot();
    }
}
