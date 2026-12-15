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
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InMemoryInventoryCache Tests")
class InMemoryInventoryCacheTest {

    private Inventory createSampleInventory(String id, int headVer) {
        Inventory inv = org.objectspace.gocfl.ocfl.inventory.InventoryFactory.forVersion(OcflVersion.V1_1).newInventory(id, DigestAlgorithm.SHA512);
        inv.setHead(VersionNumber.of(headVer));
        return inv;
    }

    @Test
    @DisplayName("Stores, retrieves, and invalidates inventory instances")
    void testBasicPutGetInvalidate() {
        InMemoryInventoryCache cache = new InMemoryInventoryCache(100, Duration.ofMinutes(10));
        Inventory inv1 = createSampleInventory("item-001", 1);
        Inventory inv2 = createSampleInventory("item-002", 2);

        cache.put(inv1);
        cache.put(inv2);

        assertThat(cache.get("item-001")).isPresent();
        assertThat(cache.get("item-001").get().getId()).isEqualTo("item-001");
        assertThat(cache.get("item-001").get().getHead()).isEqualTo(VersionNumber.of(1));

        assertThat(cache.get("item-002")).isPresent();
        assertThat(cache.get("item-002").get().getId()).isEqualTo("item-002");
        assertThat(cache.get("item-002").get().getHead()).isEqualTo(VersionNumber.of(2));

        assertThat(cache.get("item-003")).isEmpty();

        // Invalidate item-001
        cache.invalidate("item-001");
        assertThat(cache.get("item-001")).isEmpty();
        assertThat(cache.get("item-002")).isPresent();

        // Invalidate all
        cache.invalidateAll();
        assertThat(cache.get("item-002")).isEmpty();
        assertThat(cache.size()).isEqualTo(0);
    }

    @Test
    @DisplayName("Atomically computes and caches inventory on miss")
    void testComputeIfAbsent() {
        InMemoryInventoryCache cache = new InMemoryInventoryCache(100, Duration.ofMinutes(10));
        AtomicInteger loadCounter = new AtomicInteger(0);

        Inventory inv = cache.computeIfAbsent("item-lazy", () -> {
            loadCounter.incrementAndGet();
            return createSampleInventory("item-lazy", 1);
        });

        assertThat(inv).isNotNull();
        assertThat(inv.getId()).isEqualTo("item-lazy");
        assertThat(loadCounter.get()).isEqualTo(1);

        // Second call should hit cache without calling supplier
        Inventory cached = cache.computeIfAbsent("item-lazy", () -> {
            loadCounter.incrementAndGet();
            return createSampleInventory("item-lazy", 1);
        });

        assertThat(cached).isNotNull();
        assertThat(loadCounter.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("Evicts expired entries based on TTL")
    void testExpirationTtl() throws InterruptedException {
        // Cache with 20ms TTL
        InMemoryInventoryCache cache = new InMemoryInventoryCache(100, Duration.ofMillis(20));
        Inventory inv = createSampleInventory("item-short-lived", 1);
        cache.put(inv);

        assertThat(cache.get("item-short-lived")).isPresent();

        Thread.sleep(50);

        assertThat(cache.get("item-short-lived")).isEmpty();
    }

    @Test
    @DisplayName("Evicts LRU entries when exceeding maximum capacity")
    void testCapacityEviction() {
        InMemoryInventoryCache cache = new InMemoryInventoryCache(5, Duration.ofMinutes(10));

        for (int i = 1; i <= 10; i++) {
            cache.put(createSampleInventory("item-" + i, 1));
        }

        // Cache size should not exceed capacity
        assertThat(cache.size()).isLessThanOrEqualTo(5);
        // Latest items should be present
        assertThat(cache.get("item-10")).isPresent();
        assertThat(cache.get("item-9")).isPresent();
    }
}
