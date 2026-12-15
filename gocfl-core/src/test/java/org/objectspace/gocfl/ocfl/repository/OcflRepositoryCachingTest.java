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

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.cache.InMemoryInventoryCache;
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.metadata.InMemoryObjectMetadataStore;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadata;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadataStore;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("OcflRepository Caching and Metadata Store Integration Tests")
class OcflRepositoryCachingTest {

    @Test
    @DisplayName("Integrates InventoryCache and ObjectMetadataStore with automatic population and invalidation")
    void testRepositoryWithCacheAndMetadataStore(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("cached-repo");
        StorageRoot storageRoot = Ocfl.initStorageRoot(repoPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        InMemoryInventoryCache cache = (InMemoryInventoryCache) InventoryCache.inMemory();
        InMemoryObjectMetadataStore metaStore = (InMemoryObjectMetadataStore) ObjectMetadataStore.inMemory();

        try (OcflRepository repo = OcflRepository.builder()
                .withStorageRoot(storageRoot)
                .withInventoryCache(cache)
                .withMetadataStore(metaStore)
                .build()) {

            assertThat(repo.getInventoryCache()).isSameAs(cache);
            assertThat(repo.getMetadataStore()).isSameAs(metaStore);

            String objId = "item-cached-001";

            // 1. Initial Ingest
            repo.updateObject(objId, VersionInfo.of("v1 initial", "Alice", "alice@example.org"), updater -> {
                updater.addData("Cached Hello World v1", "data/hello.txt");
            });

            // Cache and MetaStore should be automatically populated on write
            assertThat(cache.get(objId)).isPresent();
            assertThat(metaStore.containsObject(objId)).isTrue();
            assertThat(metaStore.getMetadata(objId).get().headVersion()).isEqualTo(VersionNumber.of(1));

            // 2. Fast Describe via Cache
            ObjectDetails details = repo.describeObject(objId);
            assertThat(details.headVersion()).isEqualTo(VersionNumber.of(1));
            assertThat(details.hasFile("data/hello.txt")).isTrue();

            // 3. Update Object to v2
            repo.updateObject(objId, VersionInfo.of("v2 update", "Bob", "bob@example.org"), updater -> {
                updater.addData("Cached Hello World v2", "data/hello.txt");
                updater.addData("Second file", "data/extra.txt");
            });

            // Cache and MetaStore should reflect v2
            assertThat(cache.get(objId)).isPresent();
            assertThat(cache.get(objId).get().getHead()).isEqualTo(VersionNumber.of(2));
            assertThat(metaStore.getMetadata(objId).get().headVersion()).isEqualTo(VersionNumber.of(2));

            ObjectDetails detailsV2 = repo.describeObject(objId);
            assertThat(detailsV2.headVersion()).isEqualTo(VersionNumber.of(2));
            assertThat(detailsV2.hasFile("data/extra.txt")).isTrue();

            // 4. Stream Object IDs from Metadata Store
            List<String> ids = repo.streamObjectIds().toList();
            assertThat(ids).containsExactly(objId);

            // 5. Purge Object
            repo.purgeObject(objId);

            // Cache and MetaStore should be invalidated immediately
            assertThat(cache.get(objId)).isEmpty();
            assertThat(metaStore.containsObject(objId)).isFalse();
            assertThat(repo.containsObject(objId)).isFalse();
        }
    }
}
