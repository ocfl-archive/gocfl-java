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

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DbObjectLockTest {

    private DataSource dataSource;
    private String tableName;

    @BeforeEach
    void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:ocfl_lock_test_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        this.dataSource = ds;
        this.tableName = "ocfl_locks_test";
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS " + tableName);
        }
    }

    private int queryLockCount(String objectId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + tableName + " WHERE object_id = ?")) {
            ps.setString(1, objectId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return 0;
    }

    private Timestamp queryExpiresAt(String objectId) {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT expires_at FROM " + tableName + " WHERE object_id = ?")) {
            ps.setString(1, objectId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getTimestamp(1);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
        return null;
    }

    @Test
    @DisplayName("Creates table and executes action while holding DB lock, then releases row")
    void testBasicDbLock() throws Exception {
        try (DbObjectLock lock = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-alpha")
                .build()) {

            AtomicBoolean insideLock = new AtomicBoolean(false);

            lock.doInWriteLock("ark:/12345/item1", () -> {
                insideLock.set(true);
                try {
                    assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(1);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            assertThat(insideLock).isTrue();
            assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(0);
        }
    }

    @Test
    @DisplayName("Supports thread reentrancy for the same node without creating duplicate rows")
    void testReentrancy() throws Exception {
        try (DbObjectLock lock = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-alpha")
                .build()) {

            AtomicInteger depth = new AtomicInteger(0);

            lock.doInWriteLock("ark:/12345/item1", () -> {
                depth.incrementAndGet();
                assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(1);

                lock.doInWriteLock("ark:/12345/item1", () -> {
                    depth.incrementAndGet();
                    assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(1);

                    lock.doInWriteLock("ark:/12345/item1", () -> {
                        depth.incrementAndGet();
                        assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(1);
                    });
                });
            });

            assertThat(depth.get()).isEqualTo(3);
            assertThat(queryLockCount("ark:/12345/item1")).isEqualTo(0);
        }
    }

    @Test
    @DisplayName("Blocks second node and times out if lock is held by first node")
    void testCrossNodeMutualExclusionAndTimeout() throws Exception {
        try (DbObjectLock node1 = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-1")
                .build();
             DbObjectLock node2 = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-2")
                .build()) {

            CountDownLatch node1Held = new CountDownLatch(1);
            CountDownLatch node1Release = new CountDownLatch(1);

            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                Future<?> node1Task = executor.submit(() -> {
                    try {
                        node1.doInWriteLock("ark:/shared/001", () -> {
                            node1Held.countDown();
                            try {
                                node1Release.await(5, TimeUnit.SECONDS);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                                throw new RuntimeException(e);
                            }
                        });
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                node1Held.await(5, TimeUnit.SECONDS);

                // Node 2 must fail with timeout while Node 1 holds lock
                assertThatThrownBy(() -> node2.doInWriteLock("ark:/shared/001", Duration.ofMillis(150), () -> {}))
                        .isInstanceOf(LockTimeoutException.class)
                        .hasMessageContaining("ark:/shared/001");

                // Release Node 1
                node1Release.countDown();
                node1Task.get(5, TimeUnit.SECONDS);

                // Now Node 2 must be able to acquire lock
                AtomicBoolean node2Executed = new AtomicBoolean(false);
                node2.doInWriteLock("ark:/shared/001", Duration.ofSeconds(1), () -> node2Executed.set(true));
                assertThat(node2Executed).isTrue();
            }
        }
    }

    @Test
    @DisplayName("Takes over expired lock when lease duration elapses")
    void testExpiredLeaseTakeover() throws Exception {
        try (DbObjectLock node1 = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-crashed")
                .leaseDuration(Duration.ofMillis(100))
                .enableHeartbeat(false)
                .build();
             DbObjectLock node2 = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-survivor")
                .leaseDuration(Duration.ofSeconds(10))
                .build()) {

            // Simulate crashed node: acquires lock without releasing
            LockHandle handle = node1.lockWrite("ark:/crashed/obj");
            assertThat(queryLockCount("ark:/crashed/obj")).isEqualTo(1);
            // Do NOT call handle.close() to simulate sudden crash

            // Wait for lease to expire
            Thread.sleep(200);

            // Node 2 must succeed in acquiring the abandoned/expired lock
            AtomicBoolean survivorRan = new AtomicBoolean(false);
            node2.doInWriteLock("ark:/crashed/obj", Duration.ofMillis(500), () -> survivorRan.set(true));

            assertThat(survivorRan).isTrue();
            assertThat(queryLockCount("ark:/crashed/obj")).isEqualTo(0);
        }
    }

    @Test
    @DisplayName("Heartbeat automatically extends lock lease during long operations")
    void testHeartbeatRenewal() throws Exception {
        try (DbObjectLock lock = DbObjectLock.builder()
                .dataSource(dataSource)
                .tableName(tableName)
                .lockOwner("node-worker")
                .leaseDuration(Duration.ofMillis(600))
                .enableHeartbeat(true)
                .build()) {

            lock.doInWriteLock("ark:/long/job", () -> {
                try {
                    Timestamp initialExpiry = queryExpiresAt("ark:/long/job");
                    assertThat(initialExpiry).isNotNull();

                    // Sleep for 450ms (heartbeat runs every leaseDuration/3 = 200ms)
                    Thread.sleep(450);

                    Timestamp renewedExpiry = queryExpiresAt("ark:/long/job");
                    assertThat(renewedExpiry).isNotNull();
                    assertThat(renewedExpiry).isAfter(initialExpiry);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            assertThat(queryLockCount("ark:/long/job")).isEqualTo(0);
        }
    }

    @Test
    @DisplayName("Multiple virtual threads from simulated cluster nodes concurrently update shared resources safely")
    void testMultiNodeVirtualThreadStress() throws Exception {
        int nodeCount = 5;
        int updatesPerNode = 20;
        AtomicInteger counter = new AtomicInteger(0);

        List<DbObjectLock> nodes = new ArrayList<>();
        for (int i = 0; i < nodeCount; i++) {
            nodes.add(DbObjectLock.builder()
                    .dataSource(dataSource)
                    .tableName(tableName)
                    .lockOwner("node-" + i)
                    .leaseDuration(Duration.ofSeconds(30))
                    .waitTimeout(Duration.ofSeconds(15))
                    .pollInterval(Duration.ofMillis(10))
                    .build());
        }

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch readyLatch = new CountDownLatch(nodeCount);
            CountDownLatch startLatch = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < nodeCount; i++) {
                final DbObjectLock nodeLock = nodes.get(i);
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    try {
                        startLatch.await();
                        for (int j = 0; j < updatesPerNode; j++) {
                            nodeLock.doInWriteLock("ark:/cluster/shared-counter", () -> {
                                counter.incrementAndGet();
                                try {
                                    Thread.sleep(2);
                                } catch (InterruptedException e) {
                                    Thread.currentThread().interrupt();
                                    throw new RuntimeException(e);
                                }
                            });
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }));
            }

            readyLatch.await(5, TimeUnit.SECONDS);
            startLatch.countDown();

            for (Future<?> f : futures) {
                f.get(30, TimeUnit.SECONDS);
            }
        } finally {
            for (DbObjectLock lock : nodes) {
                lock.close();
            }
        }

        assertThat(counter.get()).isEqualTo(nodeCount * updatesPerNode);
        assertThat(queryLockCount("ark:/cluster/shared-counter")).isEqualTo(0);
    }
}
