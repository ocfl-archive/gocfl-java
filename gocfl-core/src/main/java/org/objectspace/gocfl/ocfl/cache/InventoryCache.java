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

import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.lock.RedisClientAdapter;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Cache abstraction for parsed OCFL inventories and object manifests.
 * <p>
 * Drastically reduces S3/storage roundtrips and JSON deserialization overhead during read-heavy
 * workloads (such as {@code describeObject}, {@code openFile}, and metadata queries).
 * <p>
 * <b>Architectural Notice:</b> In digital preservation workflows and production archival environments,
 * relying on an ad-hoc or standalone inventory cache is <b>not recommended</b>. Instead, tasks such as
 * object lookups, metadata management, existence checks, and state coordination should be integrated
 * directly with the authoritative Archival Information System (<i>Archivsystem</i>) or preservation
 * repository catalog. Stateless operations (via {@link NoOpInventoryCache}) or direct archival catalog
 * integration are preferred to prevent cache coherence and staleness issues.
 * <p>
 * Supported implementations:
 * <ul>
 *   <li>{@link NoOpInventoryCache}: Default stateless no-op implementation.</li>
 *   <li>{@link InMemoryInventoryCache}: High-throughput, Virtual-Thread-safe LRU/TTL in-memory cache.</li>
 *   <li>{@link RedisInventoryCache}: Distributed cluster-wide Redis/Valkey cache.</li>
 * </ul>
 */
public interface InventoryCache {

    /**
     * Retrieves the cached HEAD inventory for the specified object ID.
     *
     * @param objectId unique object identifier
     * @return optional containing the parsed Inventory if present in cache, or empty
     */
    Optional<Inventory> get(String objectId);

    /**
     * Retrieves a specific historical version of the inventory from the cache, if supported.
     *
     * @param objectId unique object identifier
     * @param version  specific version number
     * @return optional containing the parsed Inventory version if present, or empty
     */
    default Optional<Inventory> get(String objectId, VersionNumber version) {
        return get(objectId);
    }

    /**
     * Stores an inventory document in the cache.
     *
     * @param inventory parsed inventory instance
     */
    void put(Inventory inventory);

    /**
     * Atomically computes and caches an inventory if not already present.
     *
     * @param objectId unique object identifier
     * @param loader   supplier to load/parse the inventory on cache miss
     * @return cached or newly computed inventory instance
     */
    default Inventory computeIfAbsent(String objectId, Supplier<Inventory> loader) {
        Optional<Inventory> existing = get(objectId);
        if (existing.isPresent()) {
            return existing.get();
        }
        Inventory computed = loader.get();
        if (computed != null) {
            put(computed);
        }
        return computed;
    }

    /**
     * Invalidates all cached entries for the specified object ID.
     *
     * @param objectId unique object identifier
     */
    void invalidate(String objectId);

    /**
     * Clears the entire cache.
     */
    void invalidateAll();

    /**
     * Returns a stateless no-op inventory cache.
     *
     * @return no-op cache instance
     */
    static InventoryCache noop() {
        return NoOpInventoryCache.INSTANCE;
    }

    /**
     * Creates an in-memory inventory cache with default capacity (10,000 entries) and 30-minute expiration.
     *
     * @return in-memory inventory cache
     */
    static InventoryCache inMemory() {
        return new InMemoryInventoryCache();
    }

    /**
     * Creates an in-memory inventory cache with configurable maximum size and write expiration.
     *
     * @param maxSize            maximum number of inventories to retain before LRU eviction
     * @param expireAfterWrite   duration after which an entry is considered expired
     * @return in-memory inventory cache
     */
    static InventoryCache inMemory(long maxSize, Duration expireAfterWrite) {
        return new InMemoryInventoryCache(maxSize, expireAfterWrite);
    }

    /**
     * Creates a distributed Redis inventory cache using the given client adapter.
     *
     * @param adapter Redis client adapter
     * @return Redis inventory cache
     */
    static InventoryCache redis(RedisClientAdapter adapter) {
        return RedisInventoryCache.builder().withAdapter(adapter).build();
    }

    /**
     * Creates a distributed Redis inventory cache using direct socket communication.
     *
     * @param host Redis host
     * @param port Redis port
     * @return Redis inventory cache
     */
    static InventoryCache redis(String host, int port) {
        return RedisInventoryCache.builder().withHost(host).withPort(port).build();
    }
}
