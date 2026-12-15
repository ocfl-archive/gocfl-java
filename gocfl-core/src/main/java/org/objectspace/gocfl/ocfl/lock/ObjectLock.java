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

import javax.sql.DataSource;
import java.io.IOException;
import java.time.Duration;

/**
 * High-level lock abstraction for coordinating concurrent write access to OCFL objects.
 * <p>
 * Implementations provide either JVM-local in-memory locking ({@link InMemoryObjectLock}),
 * cluster-wide distributed database locking ({@link DbObjectLock}), or a no-op implementation
 * ({@link NoOpObjectLock}) for single-threaded or caller-managed environments.
 */
public interface ObjectLock {

    /**
     * Executes the given action while holding a write lock for the specified object ID.
     *
     * @param objectId the OCFL object identifier to lock
     * @param action the action to execute within the write lock
     * @throws IOException if an error occurs during lock acquisition, execution, or release
     */
    default void doInWriteLock(String objectId, LockAction action) throws IOException {
        try (LockHandle ignored = lockWrite(objectId)) {
            action.run();
        }
    }

    /**
     * Executes the given callable while holding a write lock for the specified object ID and returns its result.
     *
     * @param objectId the OCFL object identifier to lock
     * @param callable the task to execute within the write lock
     * @param <T> the return type
     * @return the result of the callable
     * @throws IOException if an error occurs during lock acquisition, execution, or release
     */
    default <T> T doInWriteLock(String objectId, LockCallable<T> callable) throws IOException {
        try (LockHandle ignored = lockWrite(objectId)) {
            return callable.call();
        }
    }

    /**
     * Executes the given action while holding a write lock, with an explicit acquisition timeout.
     *
     * @param objectId the OCFL object identifier to lock
     * @param timeout the maximum time to wait for the lock
     * @param action the action to execute within the write lock
     * @throws IOException if an error occurs during lock acquisition, execution, or release
     */
    default void doInWriteLock(String objectId, Duration timeout, LockAction action) throws IOException {
        try (LockHandle ignored = lockWrite(objectId, timeout)) {
            action.run();
        }
    }

    /**
     * Executes the given callable while holding a write lock, with an explicit acquisition timeout.
     *
     * @param objectId the OCFL object identifier to lock
     * @param timeout the maximum time to wait for the lock
     * @param callable the task to execute within the write lock
     * @param <T> the return type
     * @return the result of the callable
     * @throws IOException if an error occurs during lock acquisition, execution, or release
     */
    default <T> T doInWriteLock(String objectId, Duration timeout, LockCallable<T> callable) throws IOException {
        try (LockHandle ignored = lockWrite(objectId, timeout)) {
            return callable.call();
        }
    }

    /**
     * Acquires a write lock for the specified object ID, returning a {@link LockHandle} for try-with-resources usage.
     *
     * @param objectId the OCFL object identifier to lock
     * @return an auto-closeable handle that releases the lock when closed
     * @throws IOException if the lock cannot be acquired or timed out
     */
    LockHandle lockWrite(String objectId) throws IOException;

    /**
     * Acquires a write lock for the specified object ID with a timeout.
     *
     * @param objectId the OCFL object identifier to lock
     * @param timeout the maximum time to wait for the lock
     * @return an auto-closeable handle that releases the lock when closed
     * @throws IOException if the lock cannot be acquired or timed out
     */
    LockHandle lockWrite(String objectId, Duration timeout) throws IOException;

    /**
     * Creates a new in-memory object lock suitable for single-node / JVM-local concurrency.
     *
     * @return an in-memory {@link ObjectLock}
     */
    static ObjectLock inMemory() {
        return new InMemoryObjectLock();
    }

    /**
     * Returns a no-op object lock that does not perform any locking.
     *
     * @return a no-op {@link ObjectLock}
     */
    static ObjectLock none() {
        return NoOpObjectLock.INSTANCE;
    }

    /**
     * Creates a builder for a database-backed distributed object lock.
     *
     * @param dataSource the SQL DataSource
     * @return a {@link DbObjectLock.Builder}
     */
    static DbObjectLock.Builder db(DataSource dataSource) {
        return DbObjectLock.builder().dataSource(dataSource);
    }

    /**
     * Creates a database-backed distributed object lock with default settings.
     *
     * @param dataSource the SQL DataSource
     * @return a {@link DbObjectLock}
     */
    static DbObjectLock database(DataSource dataSource) {
        return DbObjectLock.of(dataSource);
    }

    /**
     * Creates a builder for a Redis distributed object lock.
     *
     * @param host Redis server hostname
     * @param port Redis server port
     * @return a {@link RedisObjectLock.Builder}
     */
    static RedisObjectLock.Builder redis(String host, int port) {
        return RedisObjectLock.builder().host(host).port(port);
    }

    /**
     * Creates a builder for a Redis distributed object lock using a custom client adapter.
     *
     * @param adapter modular Redis client adapter
     * @return a {@link RedisObjectLock.Builder}
     */
    static RedisObjectLock.Builder redis(RedisClientAdapter adapter) {
        return RedisObjectLock.builder().clientAdapter(adapter);
    }
}
