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
package org.objectspace.gocfl.ocfl.storageroot;

import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.StatInfo;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Closeable;
import java.io.IOException;
import java.io.Writer;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.List;

/**
 * Main interface representing an Oxford Common File Layout (OCFL) Storage Root.
 * <p>
 * A storage root is the top-level directory in an OCFL filesystem hierarchy, containing
 * root conformance declarations (e.g. {@code 0=ocfl_1.1}), root extensions, layout definitions
 * (e.g. {@code ocfl_layout.json}), and the directory tree of OCFL objects.
 */
public interface StorageRoot extends Closeable {

    /**
     * Checks if the storage root is writable (has a writeable filesystem attached).
     *
     * @return {@code true} if writable
     */
    boolean isWriteable();

    /**
     * Returns a {@link StorageRootLoader} for this storage root.
     *
     * @return loader instance
     */
    StorageRootLoader getLoader();

    /**
     * Returns a {@link StorageRootInitializer} for this storage root.
     *
     * @return initializer instance
     */
    StorageRootInitializer getInitializer();

    /**
     * Sets the read-only virtual filesystem for the storage root.
     *
     * @param sourceFS source virtual filesystem
     * @return this storage root instance for chaining
     */
    StorageRoot withReadFS(ExtensionFileSystem sourceFS);

    /**
     * Sets the read-only filesystem from a standard Java NIO.2 {@link Path}.
     *
     * @param path source directory path
     * @return this storage root instance for chaining
     */
    default StorageRoot withReadPath(java.nio.file.Path path) {
        return withReadFS(ExtensionFileSystem.of(path));
    }

    /**
     * Sets the read-only filesystem from a standard Java NIO.2 {@link java.nio.file.FileSystem}.
     *
     * @param fileSystem source filesystem
     * @return this storage root instance for chaining
     */
    default StorageRoot withReadFS(java.nio.file.FileSystem fileSystem) {
        return withReadFS(ExtensionFileSystem.of(fileSystem));
    }

    /**
     * Returns the read-only virtual filesystem.
     *
     * @return virtual filesystem
     */
    ExtensionFileSystem getReadFS();

    /**
     * Sets the writable virtual filesystem for the storage root.
     *
     * @param appendFS writable virtual filesystem
     * @return this storage root instance for chaining
     */
    StorageRoot withWriteFS(ExtensionFileSystem appendFS);

    /**
     * Sets the writable filesystem from a standard Java NIO.2 {@link java.nio.file.Path}.
     *
     * @param path target directory path
     * @return this storage root instance for chaining
     */
    default StorageRoot withWritePath(java.nio.file.Path path) {
        return withWriteFS(ExtensionFileSystem.of(path));
    }

    /**
     * Sets the writable filesystem from a standard Java NIO.2 {@link java.nio.file.FileSystem}.
     *
     * @param fileSystem target filesystem
     * @return this storage root instance for chaining
     */
    default StorageRoot withWriteFS(java.nio.file.FileSystem fileSystem) {
        return withWriteFS(ExtensionFileSystem.of(fileSystem));
    }

    /**
     * Returns the writable virtual filesystem.
     *
     * @return writable virtual filesystem
     */
    ExtensionFileSystem getWriteFS();

    /**
     * Sets the extension manager for the storage root.
     *
     * @param extensionManager extension manager
     * @return this storage root instance for chaining
     */
    StorageRoot withExtensionManager(ExtensionManager extensionManager);

    /**
     * Returns the extension manager of this storage root.
     *
     * @return extension manager
     */
    ExtensionManager getExtensionManager();

    /**
     * Returns the default digest algorithm for the storage root.
     *
     * @return digest algorithm
     */
    DigestAlgorithm getDigest();

    /**
     * Sets the default digest algorithm for the storage root.
     *
     * @param digest digest algorithm
     */
    void setDigest(DigestAlgorithm digest);

    /**
     * Sets the default digest algorithm and returns this storage root.
     *
     * @param digest digest algorithm
     * @return this storage root instance for chaining
     */
    StorageRoot withDigestAlgorithm(DigestAlgorithm digest);

    /**
     * Returns all top-level directory names in the storage root.
     *
     * @return list of directory names
     * @throws IOException if listing fails
     */
    List<String> getFolders() throws IOException;

    /**
     * Returns all folder path hierarchies containing OCFL objects.
     *
     * @return list of object directory paths
     * @throws IOException if scanning fails
     */
    List<String> getObjectFolders() throws IOException;

    /**
     * Checks if an OCFL object with the given ID exists in the storage root.
     *
     * @param id object identifier
     * @return {@code true} if object exists
     * @throws IOException if checking fails
     */
    boolean objectExists(String id) throws IOException;

    /**
     * Performs a validation check on the storage root structure.
     *
     * @throws IOException if validation fails
     */
    void check() throws IOException;

    /**
     * Validates the root directory conformance files and version declaration.
     *
     * @throws IOException if check fails
     */
    void checkDirectory() throws IOException;

    /**
     * Maps an object ID to its storage root folder path using the configured storage layout.
     *
     * @param id object identifier
     * @return relative folder path
     * @throws IOException if path calculation fails
     */
    String idToFolder(String id) throws IOException;

    /**
     * Returns whether the storage root has been modified.
     *
     * @return {@code true} if modified
     */
    boolean isModified();

    /**
     * Marks the storage root as modified.
     */
    void setModified();

    /**
     * Returns the OCFL specification version of the storage root.
     *
     * @return OCFL version
     */
    OcflVersion getVersion();

    /**
     * Writes statistical information about the storage root to the given writer.
     *
     * @param writer   destination writer
     * @param path     optional path filter
     * @param id       optional object id filter
     * @param statInfo list of stat options to include
     * @throws IOException if writing fails
     */
    void stat(Writer writer, String path, String id, List<StatInfo> statInfo) throws IOException;

    /**
     * Creates a new storage root instance for the specified OCFL version.
     *
     * @param version OCFL version
     * @return storage root instance
     */
    static StorageRoot forVersion(OcflVersion version) {
        return StorageRootFactory.forVersion(version).newStorageRoot();
    }

    /**
     * Creates a new storage root instance using the default OCFL version (v1.1).
     *
     * @return storage root instance
     */
    static StorageRoot create() {
        return forVersion(OcflVersion.DEFAULT);
    }
}
