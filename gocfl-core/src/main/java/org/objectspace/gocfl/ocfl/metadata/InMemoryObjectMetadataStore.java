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

import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Thread-safe in-memory implementation of {@link ObjectMetadataStore}.
 */
public class InMemoryObjectMetadataStore implements ObjectMetadataStore {

    private final ConcurrentHashMap<String, ObjectMetadata> store = new ConcurrentHashMap<>();

    @Override
    public Optional<ObjectMetadata> getMetadata(String objectId) {
        if (objectId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(objectId));
    }

    @Override
    public void putMetadata(ObjectMetadata metadata) {
        if (metadata != null && metadata.objectId() != null) {
            store.put(metadata.objectId(), metadata);
        }
    }

    @Override
    public void deleteMetadata(String objectId) {
        if (objectId != null) {
            store.remove(objectId);
        }
    }

    @Override
    public boolean containsObject(String objectId) {
        return objectId != null && store.containsKey(objectId);
    }

    @Override
    public Stream<String> streamObjectIds() {
        return store.keySet().stream();
    }

    @Override
    public Stream<ObjectMetadata> streamMetadata() {
        return store.values().stream();
    }

    @Override
    public void clear() {
        store.clear();
    }

    /**
     * Returns the total count of indexed objects.
     *
     * @return number of entries
     */
    public int size() {
        return store.size();
    }
}
