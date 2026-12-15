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

package org.objectspace.gocfl.ocfl.lock;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

/**
 * High-performance, JVM-local in-memory object lock supporting Virtual Threads.
 * <p>
 * Uses per-object-ID reentrant locks with automatic reference counting and cleanup,
 * ensuring zero memory leaks when locks are released.
 */
public class InMemoryObjectLock implements ObjectLock {

    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofMinutes(2);

    private final ConcurrentHashMap<String, LockEntry> locks = new ConcurrentHashMap<>();
    private final Duration defaultTimeout;

    public InMemoryObjectLock() {
        this(DEFAULT_WAIT_TIMEOUT);
    }

    public InMemoryObjectLock(Duration defaultTimeout) {
        this.defaultTimeout = Objects.requireNonNull(defaultTimeout, "defaultTimeout must not be null");
    }

    @Override
    public LockHandle lockWrite(String objectId) throws IOException {
        return lockWrite(objectId, defaultTimeout);
    }

    @Override
    public LockHandle lockWrite(String objectId, Duration timeout) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Duration effectiveTimeout = timeout != null ? timeout : defaultTimeout;

        LockEntry entry = locks.compute(objectId, (k, v) -> {
            if (v == null) {
                v = new LockEntry(new ReentrantLock(true));
            }
            v.refCount.incrementAndGet();
            return v;
        });

        boolean acquired = false;
        try {
            acquired = entry.lock.tryLock(effectiveTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            releaseRef(objectId, entry);
            throw new LockException("Interrupted while acquiring lock for object: " + objectId, e);
        }

        if (!acquired) {
            releaseRef(objectId, entry);
            throw new LockTimeoutException(objectId, effectiveTimeout);
        }

        return () -> {
            try {
                entry.lock.unlock();
            } finally {
                releaseRef(objectId, entry);
            }
        };
    }

    private void releaseRef(String objectId, LockEntry entry) {
        locks.computeIfPresent(objectId, (k, v) -> {
            if (v.refCount.decrementAndGet() <= 0) {
                return null;
            }
            return v;
        });
    }

    /**
     * Returns the number of currently tracked object locks in memory (for diagnostics and testing).
     */
    public int activeLockCount() {
        return locks.size();
    }

    private static final class LockEntry {
        private final ReentrantLock lock;
        private final AtomicInteger refCount = new AtomicInteger(0);

        private LockEntry(ReentrantLock lock) {
            this.lock = lock;
        }
    }
}
