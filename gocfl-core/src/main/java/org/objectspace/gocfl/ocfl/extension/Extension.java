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
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Core interface that all OCFL extensions must implement.
 * <p>
 * Provides lifecycle management, configuration persistence, parameter setting,
 * and structured logging integration.
 */
public interface Extension extends AutoCloseable {

    /**
     * Returns the unique name of this extension (e.g. {@code "initial"} or {@code "NNNN-gocfl-extension-manager"}).
     *
     * @return unique extension name
     */
    String getName();

    /**
     * Returns the current configuration object for this extension.
     *
     * @return configuration object or map
     */
    Object getConfig();

    /**
     * Returns the list of external parameters accepted by this extension for CLI / configuration integration.
     *
     * @return list of external parameters
     */
    default List<ExternalParam> getExternalParams() {
        return List.of();
    }

    /**
     * Initializes the extension with the provided configuration data and filesystem access.
     *
     * @param data  parsed JSON configuration node
     * @param extFS virtual file system scoped to the extension directory
     * @throws IOException if configuration or filesystem access fails
     */
    void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException;

    /**
     * Sets external CLI/environment parameters for this extension.
     *
     * @param params key-value parameter map
     * @throws IllegalArgumentException or IOException if parameter validation fails
     */
    default void setParams(Map<String, String> params) {
    }

    /**
     * Persists the extension's configuration to the provided virtual file system.
     *
     * @param fsys target virtual file system
     * @throws IOException if writing fails
     */
    void writeConfig(WritableFileSystem fsys) throws IOException;

    /**
     * Checks whether this extension is properly registered in the system.
     *
     * @return {@code true} if registered, {@code false} otherwise
     */
    boolean isRegistered();

    /**
     * Performs any necessary cleanup or resource termination when the extension is no longer needed.
     *
     * @throws IOException if cleanup fails
     */
    void terminate() throws IOException;

    /**
     * Alias for {@link #terminate()} to support {@code try-with-resources}.
     */
    @Override
    default void close() throws IOException {
        terminate();
    }

    /**
     * Returns a new or updated instance of this extension configured with the given logger.
     *
     * @param logger OCFL logger instance
     * @return extension instance with updated logger
     */
    Extension withLogger(OcflLogger logger);

    /**
     * Returns the current logger configured for this extension.
     *
     * @return OCFL logger
     */
    OcflLogger getLogger();
}
