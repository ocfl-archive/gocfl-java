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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.lock.ObjectLock;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadataStore;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * High-Level Repository Abstraction for Oxford Common File Layout (OCFL) Storage Roots.
 * <p>
 * Provides a unified, developer-friendly facade for managing OCFL objects without requiring
 * manual orchestration of inventories, sidecars, version numbering, or layout hierarchies.
 * <p>
 * Typical usage:
 * <pre>{@code
 * OcflRepository repo = OcflRepository.of(Path.of("/data/storage-root"));
 *
 * // 1. Put an entire directory as a new object or new version
 * repo.putObject("urn:item:001", Path.of("/data/ingest"), VersionInfo.of("Initial ingest", "Alice", "alice@example.org"));
 *
 * // 2. Perform granular updates via a builder callback
 * repo.updateObject("urn:item:001", VersionInfo.of("Add report", "Bob", "bob@example.org"), updater -> {
 *     updater.addData("Some new content", "reports/summary.txt");
 *     updater.removeFile("draft.txt");
 * });
 *
 * // 3. Retrieve object contents or streams
 * try (InputStream in = repo.openFile("urn:item:001", "reports/summary.txt")) {
 *     // Read file
 * }
 * }</pre>
 */
public interface OcflRepository extends Closeable {

    /**
     * Checks whether an object with the given ID exists within this repository.
     *
     * @param objectId unique object identifier
     * @return true if the object exists
     * @throws IOException if storage inspection fails
     */
    boolean containsObject(String objectId) throws IOException;

    /**
     * Looks up high-level details and version history of the given object.
     *
     * @param objectId unique object identifier
     * @return optional containing the object descriptor if found, or empty if it does not exist
     * @throws IOException if metadata cannot be read
     */
    Optional<ObjectDetails> findObject(String objectId) throws IOException;

    /**
     * Returns high-level details and version history of the given object.
     *
     * @param objectId unique object identifier
     * @return object descriptor with version history and manifest info
     * @throws OcflObjectNotFoundException if the object does not exist
     * @throws IOException if metadata cannot be read
     */
    default ObjectDetails describeObject(String objectId) throws IOException {
        return findObject(objectId).orElseThrow(() -> new OcflObjectNotFoundException(objectId));
    }

    /**
     * Commits all files from a local directory into the specified object.
     * If the object does not exist, it is initialized automatically.
     * If the object already exists, a new version is created containing the directory content.
     *
     * @param objectId    unique object identifier
     * @param sourceDir   directory containing files to ingest
     * @param versionInfo metadata for the new version
     * @throws IOException if ingest fails
     */
    void putObject(String objectId, Path sourceDir, VersionInfo versionInfo) throws IOException;

    /**
     * Commits all files from a virtual filesystem into the specified object.
     *
     * @param objectId    unique object identifier
     * @param sourceFS    virtual filesystem containing files to ingest
     * @param versionInfo metadata for the new version
     * @throws IOException if ingest fails
     */
    void putObject(String objectId, ReadOnlyFileSystem sourceFS, VersionInfo versionInfo) throws IOException;

    /**
     * Modifies an object by applying granular file additions, modifications, or deletions
     * within a transaction-like update session.
     *
     * @param objectId      unique object identifier
     * @param versionInfo   metadata for the new version
     * @param updaterAction callback staging mutations via {@link ObjectUpdater}
     * @throws IOException if update fails
     */
    void updateObject(String objectId, VersionInfo versionInfo, ObjectUpdaterAction updaterAction) throws IOException;

    /**
     * Extracts the HEAD version of an object into the specified target directory.
     *
     * @param objectId             unique object identifier
     * @param destinationDirectory target directory path
     * @throws IOException if extraction fails
     */
    default void getObject(String objectId, Path destinationDirectory) throws IOException {
        getObject(objectId, (VersionNumber) null, destinationDirectory);
    }

    /**
     * Extracts a specific version (or HEAD if version is null) of an object into a target directory.
     *
     * @param objectId             unique object identifier
     * @param version              specific version to export (or null for HEAD)
     * @param destinationDirectory target directory path
     * @throws IOException if extraction fails
     */
    void getObject(String objectId, VersionNumber version, Path destinationDirectory) throws IOException;

    /**
     * Extracts the HEAD version of an object into the specified target virtual filesystem.
     *
     * @param objectId unique object identifier
     * @param destFS   target virtual filesystem
     * @throws IOException if extraction fails
     */
    default void getObject(String objectId, WritableFileSystem destFS) throws IOException {
        getObject(objectId, (VersionNumber) null, destFS);
    }

    /**
     * Extracts a specific version of an object into the target virtual filesystem.
     *
     * @param objectId unique object identifier
     * @param version  specific version to export (or null for HEAD)
     * @param destFS   target virtual filesystem
     * @throws IOException if extraction fails
     */
    void getObject(String objectId, VersionNumber version, WritableFileSystem destFS) throws IOException;

    /**
     * Opens an {@link InputStream} for reading a file in the object's HEAD state.
     *
     * @param objectId    unique object identifier
     * @param logicalPath relative logical file path inside the object
     * @return readable input stream (caller must close)
     * @throws IOException if the file or object does not exist
     */
    default InputStream openFile(String objectId, String logicalPath) throws IOException {
        return openFile(objectId, null, logicalPath);
    }

    /**
     * Opens an {@link InputStream} for reading a file in a specific version of the object.
     *
     * @param objectId    unique object identifier
     * @param version     target version number (or null for HEAD)
     * @param logicalPath relative logical file path inside the object
     * @return readable input stream (caller must close)
     * @throws IOException if the file, version, or object does not exist
     */
    InputStream openFile(String objectId, VersionNumber version, String logicalPath) throws IOException;

    /**
     * Functional interface for reading an input stream safely and producing a result.
     *
     * @param <T> input stream type
     * @param <R> return type
     */
    @FunctionalInterface
    interface InputStreamFunction<T extends InputStream, R> {
        R apply(T stream) throws IOException;
    }

    /**
     * Reads and processes a file from the object's HEAD state using a scoped reader function.
     * Ensures the {@link InputStream} is safely closed after processing.
     *
     * @param objectId    unique object identifier
     * @param logicalPath relative logical file path inside the object
     * @param reader      function processing the input stream
     * @param <T>         result type
     * @return result produced by the reader function
     * @throws IOException if reading fails
     */
    default <T> T readFile(String objectId, String logicalPath, InputStreamFunction<InputStream, T> reader) throws IOException {
        return readFile(objectId, null, logicalPath, reader);
    }

    /**
     * Reads and processes a file from a specific version of the object using a scoped reader function.
     * Ensures the {@link InputStream} is safely closed after processing.
     *
     * @param objectId    unique object identifier
     * @param version     target version number (or null for HEAD)
     * @param logicalPath relative logical file path inside the object
     * @param reader      function processing the input stream
     * @param <T>         result type
     * @return result produced by the reader function
     * @throws IOException if reading fails
     */
    default <T> T readFile(String objectId, VersionNumber version, String logicalPath, InputStreamFunction<InputStream, T> reader) throws IOException {
        try (InputStream in = openFile(objectId, version, logicalPath)) {
            return reader.apply(in);
        }
    }

    /**
     * Reads the entire content of a file in the object's HEAD state as a UTF-8 string.
     *
     * @param objectId    unique object identifier
     * @param logicalPath relative logical file path inside the object
     * @return file content as string
     * @throws IOException if reading fails
     */
    default String readString(String objectId, String logicalPath) throws IOException {
        return readString(objectId, null, logicalPath, StandardCharsets.UTF_8);
    }

    /**
     * Reads the entire content of a file in a specific version of the object as a string with the specified charset.
     *
     * @param objectId    unique object identifier
     * @param version     target version number (or null for HEAD)
     * @param logicalPath relative logical file path inside the object
     * @param charset     character encoding
     * @return file content as string
     * @throws IOException if reading fails
     */
    default String readString(String objectId, VersionNumber version, String logicalPath, Charset charset) throws IOException {
        return readFile(objectId, version, logicalPath, in -> new String(in.readAllBytes(), charset));
    }

    /**
     * Reads the entire content of a file in a specific version of the object as a UTF-8 string.
     *
     * @param objectId    unique object identifier
     * @param version     target version number (or null for HEAD)
     * @param logicalPath relative logical file path inside the object
     * @return file content as string
     * @throws IOException if reading fails
     */
    default String readString(String objectId, VersionNumber version, String logicalPath) throws IOException {
        return readString(objectId, version, logicalPath, StandardCharsets.UTF_8);
    }

    /**
     * Reads the entire content of a file in the object's HEAD state as a byte array.
     *
     * @param objectId    unique object identifier
     * @param logicalPath relative logical file path inside the object
     * @return byte array
     * @throws IOException if reading fails
     */
    default byte[] readBytes(String objectId, String logicalPath) throws IOException {
        return readBytes(objectId, null, logicalPath);
    }

    /**
     * Reads the entire content of a file in a specific version of the object as a byte array.
     *
     * @param objectId    unique object identifier
     * @param version     target version number (or null for HEAD)
     * @param logicalPath relative logical file path inside the object
     * @return byte array
     * @throws IOException if reading fails
     */
    default byte[] readBytes(String objectId, VersionNumber version, String logicalPath) throws IOException {
        return readFile(objectId, version, logicalPath, InputStream::readAllBytes);
    }

    /**
     * Returns a lazy {@link Stream} of all object IDs currently stored in this repository.
     *
     * @return stream of object IDs
     * @throws IOException if repository scanning fails
     */
    Stream<String> streamObjectIds() throws IOException;

    /**
     * Returns a list of all object IDs currently stored in this repository.
     *
     * @return list of object IDs
     * @throws IOException if repository scanning fails
     */
    default List<String> listObjectIds() throws IOException {
        try (Stream<String> stream = streamObjectIds()) {
            return stream.toList();
        }
    }

    /**
     * Validates an individual object against the OCFL specification.
     *
     * @param objectId unique object identifier
     * @return validation report
     * @throws IOException if validation cannot be executed
     */
    ValidationStatus validateObject(String objectId) throws IOException;

    /**
     * Validates the repository's storage root conformance and layout.
     *
     * @return validation report
     * @throws IOException if validation fails
     */
    ValidationStatus validateRepository() throws IOException;

    /**
     * Purges (permanently deletes) an object and its entire directory from the repository.
     *
     * @param objectId unique object identifier
     * @throws IOException if deletion fails
     */
    void purgeObject(String objectId) throws IOException;

    /**
     * Returns whether existing objects are automatically upgraded to the repository's default OCFL specification version on write.
     *
     * @return true if upgrade on write is enabled
     */
    default boolean isUpgradeObjectsOnWrite() {
        return false;
    }

    /**
     * Returns the underlying {@link StorageRoot} managed by this repository.
     *
     * @return storage root instance
     */
    StorageRoot getStorageRoot();

    /**
     * Returns the {@link ObjectLock} coordinating concurrent writes in this repository.
     *
     * @return object lock instance
     */
    ObjectLock getObjectLock();

    /**
     * Returns the {@link InventoryCache} used by this repository.
     *
     * @return inventory cache
     */
    default InventoryCache getInventoryCache() {
        return InventoryCache.noop();
    }

    /**
     * Returns the {@link ObjectMetadataStore} index used by this repository.
     *
     * @return object metadata store
     */
    default ObjectMetadataStore getMetadataStore() {
        return ObjectMetadataStore.noop();
    }

    /**
     * Returns a builder to construct an {@link OcflRepository}.
     *
     * @return repository builder
     */
    static Builder builder() {
        return new DefaultOcflRepository.Builder();
    }

    /**
     * Creates an {@link OcflRepository} wrapping an existing {@link StorageRoot}.
     *
     * @param storageRoot storage root instance
     * @return repository instance
     */
    static OcflRepository of(StorageRoot storageRoot) {
        return builder().withStorageRoot(storageRoot).build();
    }

    /**
     * Loads an existing {@link OcflRepository} located at the given filesystem path.
     *
     * @param path storage root directory path
     * @return repository instance
     * @throws IOException if loading fails
     */
    static OcflRepository of(Path path) throws IOException {
        return builder().withPath(path).build();
    }

    /**
     * Builder for constructing customized {@link OcflRepository} instances.
     */
    interface Builder {
        Builder withStorageRoot(StorageRoot storageRoot);
        Builder withPath(Path path) throws IOException;
        Builder withFileSystem(WritableFileSystem fs) throws IOException;
        Builder withDefaultVersion(OcflVersion version);
        Builder withDefaultDigestAlgorithm(DigestAlgorithm algorithm);
        Builder withLogger(OcflLogger logger);
        Builder withObjectLock(ObjectLock objectLock);
        Builder withUpgradeObjectsOnWrite(boolean upgradeObjectsOnWrite);
        Builder withInventoryCache(InventoryCache inventoryCache);
        Builder withMetadataStore(ObjectMetadataStore metadataStore);

        /**
         * Fluent alias for {@link #withUpgradeObjectsOnWrite(boolean)}.
         *
         * @param upgradeObjectsOnWrite true to automatically upgrade objects to defaultVersion when writing new versions
         * @return this builder
         */
        default Builder upgradeObjectsOnWrite(boolean upgradeObjectsOnWrite) {
            return withUpgradeObjectsOnWrite(upgradeObjectsOnWrite);
        }

        /**
         * Fluent alias for {@link #withInventoryCache(InventoryCache)}.
         *
         * @param inventoryCache inventory cache
         * @return this builder
         */
        default Builder inventoryCache(InventoryCache inventoryCache) {
            return withInventoryCache(inventoryCache);
        }

        /**
         * Fluent alias for {@link #withMetadataStore(ObjectMetadataStore)}.
         *
         * @param metadataStore object metadata store
         * @return this builder
         */
        default Builder metadataStore(ObjectMetadataStore metadataStore) {
            return withMetadataStore(metadataStore);
        }

        OcflRepository build();
    }
}
