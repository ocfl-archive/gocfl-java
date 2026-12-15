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

package org.objectspace.gocfl.ocfl.metadata;

import javax.sql.DataSource;
import java.io.IOException;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Metadata index and consistency store for OCFL repositories.
 * <p>
 * Provides O(1) object existence checks, fast HEAD version lookups, and scalable object ID streaming
 * without requiring expensive recursive S3 bucket listings or filesystem traversals.
 */
public interface ObjectMetadataStore {

    /**
     * Looks up stored metadata for the given object ID.
     *
     * @param objectId unique object identifier
     * @return optional containing the object metadata if found, or empty
     * @throws IOException if store access fails
     */
    Optional<ObjectMetadata> getMetadata(String objectId) throws IOException;

    /**
     * Inserts or updates metadata for an object.
     *
     * @param metadata metadata record to store
     * @throws IOException if store write fails
     */
    void putMetadata(ObjectMetadata metadata) throws IOException;

    /**
     * Removes an object's metadata from the store (e.g. on purge).
     *
     * @param objectId unique object identifier
     * @throws IOException if store update fails
     */
    void deleteMetadata(String objectId) throws IOException;

    /**
     * Checks if the store contains an entry for the specified object ID.
     *
     * @param objectId unique object identifier
     * @return true if the object is tracked in the index
     * @throws IOException if store access fails
     */
    default boolean containsObject(String objectId) throws IOException {
        return getMetadata(objectId).isPresent();
    }

    /**
     * Returns a lazy stream of all indexed object IDs.
     *
     * @return stream of object IDs
     * @throws IOException if index scan fails
     */
    Stream<String> streamObjectIds() throws IOException;

    /**
     * Returns a lazy stream of all indexed object metadata records.
     *
     * @return stream of object metadata records
     * @throws IOException if index scan fails
     */
    Stream<ObjectMetadata> streamMetadata() throws IOException;

    /**
     * Clears all stored metadata entries.
     *
     * @throws IOException if clear operation fails
     */
    void clear() throws IOException;

    /**
     * Returns a stateless no-op metadata store.
     *
     * @return no-op store
     */
    static ObjectMetadataStore noop() {
        return NoOpObjectMetadataStore.INSTANCE;
    }

    /**
     * Creates an in-memory metadata store.
     *
     * @return in-memory metadata store
     */
    static ObjectMetadataStore inMemory() {
        return new InMemoryObjectMetadataStore();
    }

    /**
     * Creates a relational database-backed metadata store using the specified DataSource.
     *
     * @param dataSource SQL DataSource
     * @return database metadata store
     */
    static ObjectMetadataStore database(DataSource dataSource) {
        return DbObjectMetadataStore.of(dataSource);
    }
}
