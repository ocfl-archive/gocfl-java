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

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * High-performance, Virtual-Thread-safe in-memory cache for parsed OCFL {@link Inventory} instances.
 * <p>
 * Supports configurable maximum capacity with LRU eviction and time-to-live (TTL) expiration.
 */
public class InMemoryInventoryCache implements InventoryCache {

    private static final long DEFAULT_MAX_SIZE = 10_000;
    private static final Duration DEFAULT_EXPIRE_AFTER_WRITE = Duration.ofMinutes(30);

    private final long maxSize;
    private final Duration expireAfterWrite;
    private final ConcurrentHashMap<String, CacheEntry> entries = new ConcurrentHashMap<>();

    private record CacheEntry(
            Inventory inventory,
            Instant createdAt,
            AtomicLong lastAccessTime
    ) {
        boolean isExpired(Duration ttl, Instant now) {
            if (ttl == null || ttl.isZero() || ttl.isNegative()) {
                return false;
            }
            return createdAt.plus(ttl).isBefore(now);
        }

        void touch() {
            lastAccessTime.set(System.nanoTime());
        }
    }

    /**
     * Constructs an in-memory cache with default settings (10,000 entries, 30 min TTL).
     */
    public InMemoryInventoryCache() {
        this(DEFAULT_MAX_SIZE, DEFAULT_EXPIRE_AFTER_WRITE);
    }

    /**
     * Constructs an in-memory cache with custom capacity and expiration.
     *
     * @param maxSize          maximum number of cached inventories
     * @param expireAfterWrite TTL duration after write
     */
    public InMemoryInventoryCache(long maxSize, Duration expireAfterWrite) {
        this.maxSize = maxSize > 0 ? maxSize : DEFAULT_MAX_SIZE;
        this.expireAfterWrite = expireAfterWrite != null ? expireAfterWrite : DEFAULT_EXPIRE_AFTER_WRITE;
    }

    @Override
    public Optional<Inventory> get(String objectId) {
        if (objectId == null) {
            return Optional.empty();
        }

        CacheEntry entry = entries.get(objectId);
        if (entry == null) {
            return Optional.empty();
        }

        if (entry.isExpired(expireAfterWrite, Instant.now())) {
            entries.remove(objectId, entry);
            return Optional.empty();
        }

        entry.touch();
        return Optional.of(entry.inventory());
    }

    @Override
    public Optional<Inventory> get(String objectId, VersionNumber version) {
        if (objectId == null) {
            return Optional.empty();
        }
        String key = version != null ? objectId + "@" + version : objectId;
        CacheEntry entry = entries.get(key);
        if (entry == null && version == null) {
            entry = entries.get(objectId);
        }

        if (entry == null) {
            return Optional.empty();
        }

        if (entry.isExpired(expireAfterWrite, Instant.now())) {
            entries.remove(key, entry);
            return Optional.empty();
        }

        entry.touch();
        return Optional.of(entry.inventory());
    }

    @Override
    public void put(Inventory inventory) {
        if (inventory == null || inventory.getId() == null) {
            return;
        }

        String objectId = inventory.getId();
        CacheEntry entry = new CacheEntry(
                inventory,
                Instant.now(),
                new AtomicLong(System.nanoTime())
        );

        entries.put(objectId, entry);
        if (inventory.getHead() != null) {
            entries.put(objectId + "@" + inventory.getHead(), entry);
        }

        evictIfNeeded();
    }

    @Override
    public void invalidate(String objectId) {
        if (objectId == null) {
            return;
        }
        entries.remove(objectId);
        entries.keySet().removeIf(k -> k.startsWith(objectId + "@"));
    }

    @Override
    public void invalidateAll() {
        entries.clear();
    }

    /**
     * Returns the current number of cached items.
     *
     * @return current cache size
     */
    public int size() {
        return entries.size();
    }

    private void evictIfNeeded() {
        // Clean expired entries first
        Instant now = Instant.now();
        entries.entrySet().removeIf(e -> e.getValue().isExpired(expireAfterWrite, now));

        // If over capacity, evict oldest entries
        if (entries.size() > maxSize) {
            int toRemove = (int) (entries.size() - maxSize);
            entries.entrySet().stream()
                    .sorted(Comparator.comparingLong(e -> e.getValue().lastAccessTime().get()))
                    .limit(toRemove)
                    .forEach(e -> entries.remove(e.getKey(), e.getValue()));
        }
    }
}
