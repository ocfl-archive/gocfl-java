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
import org.objectspace.gocfl.ocfl.inventory.InventoryFactory;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.ObjectFactory;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Map;

/**
 * Unified factory interface for OCFL Objects.
 * <p>
 * Combines the capabilities of {@link ObjectFactory} (for object lifecycle components such as
 * loaders, initializers, validators, extractors, and version writers) and {@link InventoryFactory}
 * (for inventory documents, manifests, versions, states, fixity blocks, and users).
 * <p>
 * Corresponds to {@code factory.Object} in the Go {@code gocfl} implementation.
 *
 * @see ObjectFactory
 * @see InventoryFactory
 * @see OcflFactory
 */
public interface FactoryObject extends ObjectFactory, InventoryFactory {

    /**
     * Returns the OCFL specification version associated with this unified factory.
     *
     * @return OCFL version
     */
    @Override
    OcflVersion getVersion();

    /**
     * Returns the {@link InventorySpec} definition matching the factory's OCFL version.
     *
     * @return inventory specification
     */
    InventorySpec getSpec();

    /**
     * Returns the {@link ExtensionFactory} configured on this factory.
     *
     * @return extension factory
     */
    ExtensionFactory getExtensionFactory();

    /**
     * Returns the {@link OcflLogger} configured on this factory.
     *
     * @return OCFL logger
     */
    OcflLogger getLogger();

    /**
     * Returns the configuration parameters map for sub-component creation.
     *
     * @return immutable copy or view of the configuration map
     */
    Map<String, Object> getConfig();

    /**
     * Sets the configuration parameters for this factory.
     *
     * @param config configuration map
     * @return this factory (or a new configured instance) for chaining
     */
    FactoryObject withConfig(Map<String, Object> config);

    /**
     * Adds or overrides a single configuration parameter.
     *
     * @param key configuration parameter key
     * @param value configuration parameter value
     * @return this factory for chaining
     */
    FactoryObject withConfig(String key, Object value);

    /**
     * Sets the logger to be used by all components created by this factory.
     *
     * @param logger target logger
     * @return this factory for chaining
     */
    FactoryObject withLogger(OcflLogger logger);

    /**
     * Sets the extension factory to be used by all components created by this factory.
     *
     * @param extensionFactory extension factory
     * @return this factory for chaining
     */
    FactoryObject withExtensionFactory(ExtensionFactory extensionFactory);

    /**
     * Creates a deep copy of this factory with identical configuration and dependencies.
     *
     * @return a cloned factory instance
     */
    FactoryObject copy();
}
