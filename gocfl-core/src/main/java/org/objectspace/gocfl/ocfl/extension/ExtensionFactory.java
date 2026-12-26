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
package org.objectspace.gocfl.ocfl.extension;

import com.fasterxml.jackson.databind.JsonNode;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.impl.DefaultExtensionFactory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Factory and registry interface for discovering, instantiating, and loading OCFL extensions and managers.
 */
public interface ExtensionFactory {

    String PARAM_STRICT_EXTENSION_CONFIG = "strict-extension-config";
    String PARAM_VALIDATE_EXTENSION_CONFIG = "ext-validate-extension-config";

    /**
     * Functional interface for creating an extension from raw JSON data and virtual filesystem.
     */
    @FunctionalInterface
    interface ExtensionCreator {
        Extension create(JsonNode data, ReadOnlyFileSystem extFS) throws IOException;
    }

    /**
     * Enables or disables strict extension configuration validation.
     *
     * @param strict {@code true} to fail on unknown config properties
     * @return this factory instance
     */
    ExtensionFactory withStrictExtensionConfig(boolean strict);

    /**
     * Checks whether strict extension config validation is enabled.
     *
     * @return {@code true} if strict mode is active
     */
    boolean isStrictExtensionConfig();

    /**
     * Registers a builder supplier for a given extension name.
     *
     * @param name          extension name
     * @param builder       supplier creating a new extension instance
     * @param documentation optional markdown documentation
     */
    void registerExtension(String name, Supplier<Extension> builder, String documentation);

    /**
     * Registers a builder supplier and explicit external parameters for a given extension name.
     *
     * @param name           extension name
     * @param builder        supplier creating a new extension instance
     * @param externalParams list of external parameters
     * @param documentation  optional markdown documentation
     */
    void registerExtension(String name, Supplier<Extension> builder, List<ExternalParam> externalParams, String documentation);

    /**
     * Registers a creator function for a given extension name.
     *
     * @param name          extension name
     * @param creator       creator function
     * @param documentation optional markdown documentation
     */
    default void addCreator(String name, ExtensionCreator creator, String documentation) {
        addCreator(name, creator, List.of(), documentation);
    }

    /**
     * Registers a creator function and explicit external parameters for a given extension name.
     *
     * @param name           extension name
     * @param creator        creator function
     * @param externalParams list of external parameters
     * @param documentation  optional markdown documentation
     */
    void addCreator(String name, ExtensionCreator creator, List<ExternalParam> externalParams, String documentation);

    /**
     * Returns an unmodifiable list of all registered external parameters across all extensions.
     *
     * @return list of external parameters
     */
    List<ExternalParam> getExternalParams();

    /**
     * Returns an unmodifiable list of external parameters applicable to the given command/function.
     *
     * @param function command name (e.g. "add", "create", "extract")
     * @return filtered list of external parameters
     */
    List<ExternalParam> getExternalParams(String function);

    /**
     * Adds a default extension for storage roots.
     *
     * @param ext default extension instance
     */
    void addStorageRootDefaultExtension(Extension ext);

    /**
     * Adds a default extension for objects.
     *
     * @param ext default extension instance
     */
    void addObjectDefaultExtension(Extension ext);

    /**
     * Loads an extension by reading {@code config.json} from the provided virtual file system.
     *
     * @param fsys virtual file system of the extension directory
     * @return loaded extension instance
     * @throws IOException if reading or initialization fails
     */
    Extension loadExtensionFile(ReadOnlyFileSystem fsys) throws IOException;

    /**
     * Loads an extension from parsed JSON configuration data.
     *
     * @param data  JSON configuration node
     * @param extFS virtual file system scoped to the extension directory (or null)
     * @return loaded extension instance
     * @throws IOException if initialization fails
     */
    Extension loadExtensionData(JsonNode data, ReadOnlyFileSystem extFS) throws IOException;

    /**
     * Loads an extension from a JSON configuration string.
     *
     * @param jsonString raw JSON string
     * @param extFS      virtual file system scoped to the extension directory (or null)
     * @return loaded extension instance
     * @throws IOException if initialization fails
     */
    Extension loadExtensionData(String jsonString, ReadOnlyFileSystem extFS) throws IOException;

    /**
     * Loads and initializes an {@link ExtensionManager} by inspecting the {@code extensions/} directory
     * in the provided virtual file system.
     *
     * @param fsys virtual file system of the object or storage root extensions folder
     * @return configured and finalized extension manager
     * @throws IOException if loading fails
     */
    ExtensionManager loadExtensionManager(ReadOnlyFileSystem fsys) throws IOException;

    /**
     * Creates an initialized {@link ExtensionManager} for storage roots containing default storage root extensions.
     *
     * @return storage root extension manager
     * @throws IOException if initialization fails
     */
    ExtensionManager createStorageRootExtensionManager() throws IOException;

    /**
     * Creates an initialized {@link ExtensionManager} for objects containing default object extensions.
     *
     * @return object extension manager
     * @throws IOException if initialization fails
     */
    ExtensionManager createObjectExtensionManager() throws IOException;

    /**
     * Returns an unmodifiable map of registered extension names to their documentation.
     *
     * @return documentation map
     */
    Map<String, String> getExtensionDocs();

    /**
     * Returns all registered extensions instantiated in sorted name order with the given logger applied.
     * Extensions registered only via a raw {@link ExtensionCreator} (without a no-arg builder supplier)
     * are skipped.
     *
     * @param logger optional OCFL logger bound to each instantiated extension
     * @return sorted list of registered extension entries
     */
    default List<RegisteredExtension> getRegisteredExtensions(OcflLogger logger) {
        return List.of();
    }

    // =========================================================================
    // Static Factories
    // =========================================================================

    /**
     * Creates a new default {@link ExtensionFactory} with standard registered extensions.
     *
     * @return new extension factory
     */
    static ExtensionFactory create() {
        return create(Map.of(), OcflLogger.nop());
    }

    /**
     * Creates a new default {@link ExtensionFactory} configured with external parameters and logger.
     *
     * @param params external parameters map
     * @param logger OCFL logger
     * @return new extension factory
     */
    static ExtensionFactory create(Map<String, String> params, OcflLogger logger) {
        return new DefaultExtensionFactory(params, logger);
    }
}
