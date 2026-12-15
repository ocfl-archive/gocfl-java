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
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Stateless no-op implementation of {@link ObjectMetadataStore}.
 */
public final class NoOpObjectMetadataStore implements ObjectMetadataStore {

    public static final NoOpObjectMetadataStore INSTANCE = new NoOpObjectMetadataStore();

    private NoOpObjectMetadataStore() {
    }

    @Override
    public Optional<ObjectMetadata> getMetadata(String objectId) {
        return Optional.empty();
    }

    @Override
    public void putMetadata(ObjectMetadata metadata) {
        // No-op
    }

    @Override
    public void deleteMetadata(String objectId) {
        // No-op
    }

    @Override
    public boolean containsObject(String objectId) {
        return false;
    }

    @Override
    public Stream<String> streamObjectIds() {
        return Stream.empty();
    }

    @Override
    public Stream<ObjectMetadata> streamMetadata() {
        return Stream.empty();
    }

    @Override
    public void clear() {
        // No-op
    }
}
