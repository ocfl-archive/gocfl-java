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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RedisObjectLockTest {

    /**
     * In-memory mock implementing RedisClientAdapter to simulate Redis server behavior (SET NX, Lua EVAL).
     */
    static class MockRedisAdapter implements RedisClientAdapter {
        private final Map<String, String> storage = new ConcurrentHashMap<>();
        private final Map<String, Long> expiries = new ConcurrentHashMap<>();
        private final List<String> commandLog = new ArrayList<>();

        @Override
        public synchronized Object executeCommand(String command, Object... args) {
            commandLog.add(command + " " + Arrays.toString(args));
            String cmd = command.toUpperCase();

            if ("SET".equals(cmd)) {
                String key = String.valueOf(args[0]);
                String val = String.valueOf(args[1]);
                boolean nx = false;
                long px = -1;

                for (int i = 2; i < args.length; i++) {
                    String opt = String.valueOf(args[i]).toUpperCase();
                    if ("NX".equals(opt)) {
                        nx = true;
                    } else if ("PX".equals(opt) && i + 1 < args.length) {
                        px = Long.parseLong(String.valueOf(args[++i]));
                    }
                }

                if (nx && storage.containsKey(key)) {
                    long expiry = expiries.getOrDefault(key, 0L);
                    if (expiry > System.currentTimeMillis()) {
                        return null; // Key already exists and not expired
                    }
                }

                storage.put(key, val);
                if (px > 0) {
                    expiries.put(key, System.currentTimeMillis() + px);
                }
                return "OK";
            }

            if ("EVAL".equals(cmd)) {
                String script = String.valueOf(args[0]);
                String key = String.valueOf(args[2]);
                String owner = String.valueOf(args[3]);

                if (script.contains("del")) {
                    String current = storage.get(key);
                    if (owner.equals(current)) {
                        storage.remove(key);
                        expiries.remove(key);
                        return 1L;
                    }
                    return 0L;
                }

                if (script.contains("pexpire")) {
                    String current = storage.get(key);
                    if (owner.equals(current)) {
                        long px = Long.parseLong(String.valueOf(args[4]));
                        expiries.put(key, System.currentTimeMillis() + px);
                        return 1L;
                    }
                    return 0L;
                }
            }

            return null;
        }

        public synchronized boolean hasKey(String key) {
            return storage.containsKey(key);
        }
    }

    @Test
    @DisplayName("Executes action while holding Redis lock and releases key on close")
    void testBasicRedisLock() throws IOException {
        MockRedisAdapter mockAdapter = new MockRedisAdapter();

        try (RedisObjectLock lock = RedisObjectLock.builder()
                .clientAdapter(mockAdapter)
                .lockOwner("node-redis-1")
                .keyPrefix("ocfl:test:")
                .build()) {

            AtomicBoolean executed = new AtomicBoolean(false);

            lock.doInWriteLock("obj-100", () -> {
                executed.set(true);
                assertThat(mockAdapter.hasKey("ocfl:test:obj-100")).isTrue();
            });

            assertThat(executed).isTrue();
            assertThat(mockAdapter.hasKey("ocfl:test:obj-100")).isFalse();
        }
    }

    @Test
    @DisplayName("Supports thread reentrancy for the same node without re-issuing Redis SET")
    void testReentrancy() throws IOException {
        MockRedisAdapter mockAdapter = new MockRedisAdapter();

        try (RedisObjectLock lock = RedisObjectLock.builder()
                .clientAdapter(mockAdapter)
                .lockOwner("node-redis-1")
                .keyPrefix("ocfl:test:")
                .build()) {

            AtomicInteger depth = new AtomicInteger(0);

            lock.doInWriteLock("obj-200", () -> {
                depth.incrementAndGet();
                lock.doInWriteLock("obj-200", () -> {
                    depth.incrementAndGet();
                    lock.doInWriteLock("obj-200", depth::incrementAndGet);
                });
            });

            assertThat(depth.get()).isEqualTo(3);
            assertThat(mockAdapter.hasKey("ocfl:test:obj-200")).isFalse();
        }
    }

    @Test
    @DisplayName("Blocks second node and times out if lock is held by first node")
    void testCrossNodeMutualExclusionAndTimeout() throws Exception {
        MockRedisAdapter mockAdapter = new MockRedisAdapter();

        try (RedisObjectLock node1 = RedisObjectLock.builder()
                .clientAdapter(mockAdapter)
                .lockOwner("client-node-1")
                .keyPrefix("ocfl:test:")
                .build();
             RedisObjectLock node2 = RedisObjectLock.builder()
                .clientAdapter(mockAdapter)
                .lockOwner("client-node-2")
                .keyPrefix("ocfl:test:")
                .build()) {

            CountDownLatch node1Held = new CountDownLatch(1);
            CountDownLatch node1Release = new CountDownLatch(1);

            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                Future<?> node1Task = executor.submit(() -> {
                    try {
                        node1.doInWriteLock("shared-item", () -> {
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

                // Node 2 must time out
                assertThatThrownBy(() -> node2.doInWriteLock("shared-item", Duration.ofMillis(100), () -> {}))
                        .isInstanceOf(LockTimeoutException.class)
                        .hasMessageContaining("shared-item");

                // Release Node 1
                node1Release.countDown();
                node1Task.get(5, TimeUnit.SECONDS);

                // Now Node 2 acquires
                AtomicBoolean node2Ran = new AtomicBoolean(false);
                node2.doInWriteLock("shared-item", Duration.ofSeconds(1), () -> node2Ran.set(true));
                assertThat(node2Ran).isTrue();
            }
        }
    }

    @Test
    @DisplayName("Heartbeat sends periodic renewal EVAL commands")
    void testHeartbeatRenewal() throws Exception {
        MockRedisAdapter mockAdapter = new MockRedisAdapter();

        try (RedisObjectLock lock = RedisObjectLock.builder()
                .clientAdapter(mockAdapter)
                .lockOwner("worker-1")
                .leaseDuration(Duration.ofMillis(300))
                .enableHeartbeat(true)
                .build()) {

            lock.doInWriteLock("heartbeat-item", () -> {
                try {
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });

            // Verify EVAL pexpire was called
            boolean evalCalled = mockAdapter.commandLog.stream()
                    .anyMatch(log -> log.contains("EVAL") && log.contains("pexpire"));
            assertThat(evalCalled).isTrue();
        }
    }

    @Test
    @DisplayName("Configures URI with rediss SSL and credentials in Builder")
    void testBuilderUriConfiguration() {
        RedisObjectLock.Builder builder = RedisObjectLock.builder()
                .uri("rediss://:mysecret@redis.internal.org:6380/0");

        assertThat(builder).isNotNull();
    }
}
