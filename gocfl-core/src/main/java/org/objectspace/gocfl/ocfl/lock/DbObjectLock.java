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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.net.InetAddress;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Enterprise distributed database lock for clustered multi-node OCFL deployments.
 * <p>
 * Coordinates write locks across multiple application nodes or containers using a central SQL database table
 * (supporting PostgreSQL, MariaDB/MySQL, H2, SQLite, Oracle, and MS SQL Server).
 * <p>
 * Key features:
 * <ul>
 *   <li><b>Lease expiration:</b> Locks have a configurable lease duration, preventing deadlocks if a cluster node terminates abruptly.</li>
 *   <li><b>Heartbeat renewal:</b> Automatically extends active locks in the background during long-running write operations.</li>
 *   <li><b>Thread reentrancy:</b> Transparently supports nested lock acquisitions on the same thread without redundant database queries.</li>
 *   <li><b>Virtual Thread friendliness:</b> Non-blocking backoff polling during lock contention.</li>
 *   <li><b>Auto-schema creation:</b> Automatically creates the lock table if it does not yet exist.</li>
 * </ul>
 */
public class DbObjectLock implements ObjectLock, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(DbObjectLock.class);

    private static final String DEFAULT_TABLE_NAME = "ocfl_object_lock";
    private static final Duration DEFAULT_LEASE_DURATION = Duration.ofSeconds(60);
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration DEFAULT_POLL_INTERVAL = Duration.ofMillis(50);

    private final DataSource dataSource;
    private final String tableName;
    private final String lockOwner;
    private final Duration leaseDuration;
    private final Duration defaultWaitTimeout;
    private final Duration pollInterval;
    private final boolean autoCreateTable;
    private final boolean enableHeartbeat;

    private final ScheduledExecutorService heartbeatScheduler;
    private final boolean ownsScheduler;
    private final ConcurrentHashMap<String, ScheduledFuture<?>> activeHeartbeats = new ConcurrentHashMap<>();
    private final ThreadLocal<Map<String, ReentrantCounter>> threadReentrancy = ThreadLocal.withInitial(HashMap::new);
    private final AtomicBoolean tableInitialized = new AtomicBoolean(false);

    private DbObjectLock(Builder builder) {
        this.dataSource = Objects.requireNonNull(builder.dataSource, "dataSource must not be null");
        this.tableName = sanitizeTableName(builder.tableName != null ? builder.tableName : DEFAULT_TABLE_NAME);
        this.lockOwner = builder.lockOwner != null ? builder.lockOwner : defaultLockOwner();
        this.leaseDuration = builder.leaseDuration != null ? builder.leaseDuration : DEFAULT_LEASE_DURATION;
        this.defaultWaitTimeout = builder.defaultWaitTimeout != null ? builder.defaultWaitTimeout : DEFAULT_WAIT_TIMEOUT;
        this.pollInterval = builder.pollInterval != null ? builder.pollInterval : DEFAULT_POLL_INTERVAL;
        this.autoCreateTable = builder.autoCreateTable;
        this.enableHeartbeat = builder.enableHeartbeat;

        if (this.enableHeartbeat) {
            this.heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "ocfl-db-lock-heartbeat-" + tableName);
                t.setDaemon(true);
                return t;
            });
            this.ownsScheduler = true;
        } else {
            this.heartbeatScheduler = null;
            this.ownsScheduler = false;
        }

        if (this.autoCreateTable) {
            initTableIfNeeded();
        }
    }

    public static DbObjectLock of(DataSource dataSource) {
        return builder().dataSource(dataSource).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public LockHandle lockWrite(String objectId) throws IOException {
        return lockWrite(objectId, defaultWaitTimeout);
    }

    @Override
    public LockHandle lockWrite(String objectId, Duration timeout) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Duration effectiveTimeout = timeout != null ? timeout : defaultWaitTimeout;

        Map<String, ReentrantCounter> reentrantMap = threadReentrancy.get();
        ReentrantCounter counter = reentrantMap.get(objectId);
        if (counter != null) {
            counter.count++;
            LOG.trace("Reentrant lock acquisition for object '{}' by owner '{}' (depth: {})", objectId, lockOwner, counter.count);
            return () -> releaseReentrant(objectId);
        }

        initTableIfNeeded();

        long startTime = System.nanoTime();
        long maxWaitNanos = effectiveTimeout.toNanos();

        while (true) {
            if (tryAcquire(objectId)) {
                reentrantMap.put(objectId, new ReentrantCounter(1));
                startHeartbeatIfNeeded(objectId);
                LOG.debug("Acquired DB lock for object '{}' by owner '{}'", objectId, lockOwner);
                return () -> releaseLock(objectId);
            }

            long elapsedNanos = System.nanoTime() - startTime;
            if (elapsedNanos >= maxWaitNanos) {
                throw new LockTimeoutException(objectId, effectiveTimeout);
            }

            try {
                long sleepMillis = Math.min(pollInterval.toMillis(), TimeUnit.NANOSECONDS.toMillis(maxWaitNanos - elapsedNanos));
                if (sleepMillis > 0) {
                    Thread.sleep(sleepMillis);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new LockException("Interrupted while waiting for DB lock on object: " + objectId, e);
            }
        }
    }

    private boolean tryAcquire(String objectId) throws IOException {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(leaseDuration);

        // 1. Try updating an expired lock or lock already owned by this owner
        String updateSql = "UPDATE " + tableName +
                " SET lock_owner = ?, acquired_at = ?, expires_at = ?" +
                " WHERE object_id = ? AND (expires_at < ? OR lock_owner = ?)";

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(true);
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, lockOwner);
                ps.setTimestamp(2, Timestamp.from(now));
                ps.setTimestamp(3, Timestamp.from(expiresAt));
                ps.setString(4, objectId);
                ps.setTimestamp(5, Timestamp.from(now));
                ps.setString(6, lockOwner);

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    return true;
                }
            }

            // 2. Try inserting a new lock row
            String insertSql = "INSERT INTO " + tableName + " (object_id, lock_owner, acquired_at, expires_at) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, objectId);
                ps.setString(2, lockOwner);
                ps.setTimestamp(3, Timestamp.from(now));
                ps.setTimestamp(4, Timestamp.from(expiresAt));

                ps.executeUpdate();
                return true;
            } catch (SQLException e) {
                // Primary key / constraint violation -> lock held by another active node
                LOG.trace("Failed to insert lock row for '{}' (likely held by another node): {}", objectId, e.getMessage());
                return false;
            }
        } catch (SQLException e) {
            throw new LockException("Database error attempting to acquire lock on object: " + objectId, e);
        }
    }

    private void releaseReentrant(String objectId) {
        Map<String, ReentrantCounter> map = threadReentrancy.get();
        ReentrantCounter counter = map.get(objectId);
        if (counter != null) {
            counter.count--;
            if (counter.count <= 0) {
                map.remove(objectId);
            }
        }
    }

    private void releaseLock(String objectId) throws IOException {
        releaseReentrant(objectId);
        stopHeartbeat(objectId);

        String deleteSql = "DELETE FROM " + tableName + " WHERE object_id = ? AND lock_owner = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(deleteSql)) {
            conn.setAutoCommit(true);
            ps.setString(1, objectId);
            ps.setString(2, lockOwner);
            int rows = ps.executeUpdate();
            LOG.debug("Released DB lock for object '{}' by owner '{}' (rows deleted: {})", objectId, lockOwner, rows);
        } catch (SQLException e) {
            throw new LockException("Failed to release DB lock for object: " + objectId, e);
        }
    }

    private void startHeartbeatIfNeeded(String objectId) {
        if (!enableHeartbeat || heartbeatScheduler == null) {
            return;
        }

        long heartbeatIntervalMillis = Math.max(50, leaseDuration.toMillis() / 3);
        ScheduledFuture<?> future = heartbeatScheduler.scheduleAtFixedRate(() -> {
            try {
                renewLease(objectId);
            } catch (Exception e) {
                LOG.warn("Failed to renew lease for object '{}' (owner '{}'): {}", objectId, lockOwner, e.getMessage());
            }
        }, heartbeatIntervalMillis, heartbeatIntervalMillis, TimeUnit.MILLISECONDS);

        ScheduledFuture<?> old = activeHeartbeats.put(objectId, future);
        if (old != null) {
            old.cancel(false);
        }
    }

    private void stopHeartbeat(String objectId) {
        ScheduledFuture<?> future = activeHeartbeats.remove(objectId);
        if (future != null) {
            future.cancel(false);
        }
    }

    private void renewLease(String objectId) throws SQLException {
        Instant newExpiry = Instant.now().plus(leaseDuration);
        String sql = "UPDATE " + tableName + " SET expires_at = ? WHERE object_id = ? AND lock_owner = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(true);
            ps.setTimestamp(1, Timestamp.from(newExpiry));
            ps.setString(2, objectId);
            ps.setString(3, lockOwner);
            int updated = ps.executeUpdate();
            LOG.trace("Renewed lock lease for object '{}' (updated rows: {})", objectId, updated);
        }
    }

    private void initTableIfNeeded() {
        if (tableInitialized.get()) {
            return;
        }

        synchronized (tableInitialized) {
            if (tableInitialized.get()) {
                return;
            }

            try (Connection conn = dataSource.getConnection()) {
                conn.setAutoCommit(true);
                DatabaseMetaData meta = conn.getMetaData();
                boolean tableExists = false;

                try (ResultSet rs = meta.getTables(null, null, tableName.toUpperCase(), null)) {
                    if (rs.next()) {
                        tableExists = true;
                    }
                }
                if (!tableExists) {
                    try (ResultSet rs = meta.getTables(null, null, tableName.toLowerCase(), null)) {
                        if (rs.next()) {
                            tableExists = true;
                        }
                    }
                }
                if (!tableExists) {
                    try (ResultSet rs = meta.getTables(null, null, tableName, null)) {
                        if (rs.next()) {
                            tableExists = true;
                        }
                    }
                }

                if (!tableExists) {
                    String createSql = "CREATE TABLE " + tableName + " (" +
                            "object_id VARCHAR(255) NOT NULL PRIMARY KEY, " +
                            "lock_owner VARCHAR(255) NOT NULL, " +
                            "acquired_at TIMESTAMP NOT NULL, " +
                            "expires_at TIMESTAMP NOT NULL" +
                            ")";
                    try (Statement stmt = conn.createStatement()) {
                        stmt.execute(createSql);
                        LOG.info("Created OCFL object lock table '{}'", tableName);
                    } catch (SQLException e) {
                        // Might have been created concurrently by another node
                        LOG.debug("Table creation statement threw exception (possibly created concurrently): {}", e.getMessage());
                    }
                }
                tableInitialized.set(true);
            } catch (SQLException e) {
                LOG.warn("Failed to verify or initialize lock table '{}': {}", tableName, e.getMessage());
            }
        }
    }

    @Override
    public void close() {
        activeHeartbeats.values().forEach(f -> f.cancel(true));
        activeHeartbeats.clear();
        if (ownsScheduler && heartbeatScheduler != null) {
            heartbeatScheduler.shutdownNow();
        }
    }

    public String getTableName() {
        return tableName;
    }

    public String getLockOwner() {
        return lockOwner;
    }

    public Duration getLeaseDuration() {
        return leaseDuration;
    }

    private static String defaultLockOwner() {
        String host = "unknown-host";
        try {
            host = InetAddress.getLocalHost().getHostName();
        } catch (Exception ignored) {
        }
        long pid = ProcessHandle.current().pid();
        return host + ":" + pid + ":" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String sanitizeTableName(String name) {
        if (!name.matches("^[a-zA-Z0-9_]+$")) {
            throw new IllegalArgumentException("Invalid table name: " + name);
        }
        return name;
    }

    private static final class ReentrantCounter {
        private int count;

        private ReentrantCounter(int count) {
            this.count = count;
        }
    }

    /**
     * Fluent Builder for {@link DbObjectLock}.
     */
    public static class Builder {
        private DataSource dataSource;
        private String tableName = DEFAULT_TABLE_NAME;
        private String lockOwner;
        private Duration leaseDuration = DEFAULT_LEASE_DURATION;
        private Duration defaultWaitTimeout = DEFAULT_WAIT_TIMEOUT;
        private Duration pollInterval = DEFAULT_POLL_INTERVAL;
        private boolean autoCreateTable = true;
        private boolean enableHeartbeat = true;

        public Builder dataSource(DataSource dataSource) {
            this.dataSource = dataSource;
            return this;
        }

        public Builder tableName(String tableName) {
            this.tableName = tableName;
            return this;
        }

        public Builder lockOwner(String lockOwner) {
            this.lockOwner = lockOwner;
            return this;
        }

        public Builder leaseDuration(Duration leaseDuration) {
            this.leaseDuration = leaseDuration;
            return this;
        }

        public Builder waitTimeout(Duration waitTimeout) {
            this.defaultWaitTimeout = waitTimeout;
            return this;
        }

        public Builder pollInterval(Duration pollInterval) {
            this.pollInterval = pollInterval;
            return this;
        }

        public Builder autoCreateTable(boolean autoCreateTable) {
            this.autoCreateTable = autoCreateTable;
            return this;
        }

        public Builder enableHeartbeat(boolean enableHeartbeat) {
            this.enableHeartbeat = enableHeartbeat;
            return this;
        }

        public DbObjectLock build() {
            return new DbObjectLock(this);
        }
    }
}
