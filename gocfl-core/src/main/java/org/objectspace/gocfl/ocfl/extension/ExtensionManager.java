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

import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.IOException;
import java.util.List;

/**
 * Base interface for an OCFL extension manager that orchestrates, sorts, and excludes active extensions.
 */
public interface ExtensionManager extends Extension {

    /**
     * Returns an unmodifiable list of all extensions managed by this manager.
     *
     * @return list of active extensions
     */
    List<Extension> getExtensions();

    /**
     * Adds an extension to be managed.
     *
     * @param extension the extension to add
     * @throws IllegalArgumentException or IOException if the extension cannot be added
     */
    void add(Extension extension);

    /**
     * Checks if an extension with the given name is managed.
     *
     * @param name extension name
     * @return {@code true} if present
     */
    default boolean hasExtension(String name) {
        return getExtensions().stream().anyMatch(e -> e.getName().equals(name));
    }

    /**
     * Organizes and finalizes all registered extensions according to configured sort and exclusion rules.
     */
    void finalizeManager();

    /**
     * Returns the configuration for a specific extension by name.
     *
     * @param extensionName unique extension name
     * @return configuration object
     * @throws IllegalArgumentException if the extension is not active
     */
    Object getConfigName(String extensionName);

    /**
     * Sets the initial extension associated with this manager.
     *
     * @param initial initial extension instance
     */
    void setInitial(InitialExtension initial);

    /**
     * Returns the initial extension associated with this manager.
     *
     * @return initial extension instance or {@code null}
     */
    InitialExtension getInitial();

    /**
     * Writes the storage root layout configurations for all active layout extensions.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void storeRootLayout(ExtensionFileSystem fsys) throws IOException;

    /**
     * Writes the top-level {@code ocfl_layout.json} configuration.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void writeLayout(ExtensionFileSystem fsys) throws IOException;

    /**
     * Builds the storage root folder path for the given object ID.
     *
     * @param storageRoot storage root instance
     * @param id          object ID
     * @return storage path string
     * @throws IOException if calculation fails
     */
    default String buildStorageRootPath(Object storageRoot, String id) throws IOException {
        return id;
    }

    /**
     * Builds the logical state path for a file in an object version.
     *
     * @param ocflObject OCFL object instance
     * @param version    version number
     * @param path       file path
     * @param area       area name
     * @return logical state path
     * @throws IOException if calculation fails
     */
    default String buildObjectStatePath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        return path;
    }

    /**
     * Builds the physical content path for a file in an object version.
     *
     * @param ocflObject OCFL object instance
     * @param version    version number
     * @param path       file path
     * @param area       area name
     * @return physical manifest content path
     * @throws IOException if calculation fails
     */
    default String buildObjectContentPath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        return (version != null ? version.toString() : "v1") + "/content/" + path;
    }

    /**
     * Builds the extract path for a file in an object version.
     *
     * @param ocflObject OCFL object instance
     * @param version    version number
     * @param path       file path
     * @param area       area name
     * @return logical or transformed extract path
     * @throws IOException if calculation fails
     */
    default String buildObjectExtractPath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        return path;
    }

    /**
     * Notifies extensions that a new version has been initialized.
     *
     * @param version new version number
     * @throws IOException if hook execution fails
     */
    default void newVersion(org.objectspace.gocfl.ocfl.inventory.VersionNumber version) throws IOException {
    }

    default void addFileBefore(String path, String area) throws IOException {}
    default void addFileAfter(String path, String area) throws IOException {}
    default void updateFileBefore(String path, String area) throws IOException {}
    default void updateFileAfter(String path, String area) throws IOException {}
    default void deleteFileBefore(String path, String area) throws IOException {}
    default void deleteFileAfter(String path, String area) throws IOException {}
    default void updateObjectBefore() throws IOException {}
    default void updateObjectBefore(Object versionWriter) throws IOException {
        updateObjectBefore();
    }
    default void updateObjectAfter() throws IOException {}
    default void updateObjectAfter(Object versionWriter) throws IOException {
        updateObjectAfter();
    }

    /**
     * Returns fixity digest algorithms required by active extensions.
     *
     * @return list of digest algorithms
     */
    default List<org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm> getFixityDigests() {
        return java.util.Collections.emptyList();
    }

    /**
     * Terminates all managed extensions and cleans up any open resources.
     *
     * @throws IOException if termination fails
     */
    default void terminate() throws IOException {
    }
}
