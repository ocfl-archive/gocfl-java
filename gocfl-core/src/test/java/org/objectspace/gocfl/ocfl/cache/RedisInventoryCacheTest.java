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

package org.objectspace.gocfl.ocfl.cache;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.lock.RedisClientAdapter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RedisInventoryCache Tests")
class RedisInventoryCacheTest {

    private static class InMemoryRedisAdapter implements RedisClientAdapter {
        private final Map<String, String> data = new ConcurrentHashMap<>();

        @Override
        public Object executeCommand(String command, Object... args) throws IOException {
            if ("GET".equalsIgnoreCase(command)) {
                String key = (String) args[0];
                return data.get(key);
            } else if ("SET".equalsIgnoreCase(command)) {
                String key = (String) args[0];
                String val = (String) args[1];
                data.put(key, val);
                return "OK";
            } else if ("DEL".equalsIgnoreCase(command)) {
                String key = (String) args[0];
                data.remove(key);
                return 1L;
            }
            return null;
        }
    }

    private Inventory createSampleInventory(String id, int headVer) {
        Inventory inv = org.objectspace.gocfl.ocfl.inventory.InventoryFactory.forVersion(OcflVersion.V1_1).newInventory(id, DigestAlgorithm.SHA512);
        inv.setHead(VersionNumber.of(headVer));
        return inv;
    }

    @Test
    @DisplayName("Serializes and deserializes inventories via RedisClientAdapter")
    void testRedisCacheOperations() {
        InMemoryRedisAdapter adapter = new InMemoryRedisAdapter();
        InventoryCache cache = RedisInventoryCache.builder()
                .withAdapter(adapter)
                .withKeyPrefix("test:inv:")
                .withTtl(Duration.ofHours(1))
                .build();

        Inventory inv = createSampleInventory("ark:/12345/doc1", 2);
        cache.put(inv);

        // Verify underlying storage holds serialized JSON
        assertThat(adapter.data.containsKey("test:inv:ark:/12345/doc1")).isTrue();
        assertThat(adapter.data.get("test:inv:ark:/12345/doc1")).contains("ark:/12345/doc1");

        // Retrieve from cache
        Optional<Inventory> retrieved = cache.get("ark:/12345/doc1");
        assertThat(retrieved).isPresent();
        assertThat(retrieved.get().getId()).isEqualTo("ark:/12345/doc1");
        assertThat(retrieved.get().getHead()).isEqualTo(VersionNumber.of(2));

        // Invalidate
        cache.invalidate("ark:/12345/doc1");
        assertThat(cache.get("ark:/12345/doc1")).isEmpty();
        assertThat(adapter.data.containsKey("test:inv:ark:/12345/doc1")).isFalse();
    }
}
