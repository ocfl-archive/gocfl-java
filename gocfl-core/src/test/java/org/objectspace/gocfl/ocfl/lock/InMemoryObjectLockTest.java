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

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryObjectLockTest {

    @Test
    @DisplayName("doInWriteLock executes action and returns callable value")
    void testBasicLockExecution() throws IOException {
        InMemoryObjectLock lock = new InMemoryObjectLock();

        AtomicBoolean executed = new AtomicBoolean(false);
        lock.doInWriteLock("obj-1", () -> executed.set(true));
        assertThat(executed).isTrue();

        String result = lock.doInWriteLock("obj-1", () -> "computed-result");
        assertThat(result).isEqualTo("computed-result");
        assertThat(lock.activeLockCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("doInWriteLock is reentrant on the same thread")
    void testReentrancyOnSameThread() throws IOException {
        InMemoryObjectLock lock = new InMemoryObjectLock();

        AtomicInteger depth = new AtomicInteger(0);
        lock.doInWriteLock("obj-1", () -> {
            depth.incrementAndGet();
            lock.doInWriteLock("obj-1", () -> {
                depth.incrementAndGet();
                lock.doInWriteLock("obj-1", depth::incrementAndGet);
            });
        });

        assertThat(depth.get()).isEqualTo(3);
        assertThat(lock.activeLockCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("Guarantees mutual exclusion between concurrent threads")
    void testMutualExclusion() throws Exception {
        InMemoryObjectLock lock = new InMemoryObjectLock();
        int threadCount = 10;
        int incrementsPerThread = 50;
        AtomicInteger counter = new AtomicInteger(0);
        List<Integer> observedValues = new ArrayList<>();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch readyLatch = new CountDownLatch(threadCount);
            CountDownLatch startLatch = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    try {
                        startLatch.await();
                        for (int j = 0; j < incrementsPerThread; j++) {
                            lock.doInWriteLock("shared-obj", () -> {
                                int val = counter.incrementAndGet();
                                synchronized (observedValues) {
                                    observedValues.add(val);
                                }
                                try {
                                    Thread.sleep(1);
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
                f.get(10, TimeUnit.SECONDS);
            }
        }

        assertThat(counter.get()).isEqualTo(threadCount * incrementsPerThread);
        assertThat(observedValues).hasSize(threadCount * incrementsPerThread);
        assertThat(lock.activeLockCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("Throws LockTimeoutException when lock cannot be acquired within timeout")
    void testLockTimeout() throws Exception {
        InMemoryObjectLock lock = new InMemoryObjectLock(Duration.ofMillis(200));

        CountDownLatch lockHeldLatch = new CountDownLatch(1);
        CountDownLatch releaseLatch = new CountDownLatch(1);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<?> holder = executor.submit(() -> {
                try {
                    lock.doInWriteLock("contended-obj", () -> {
                        lockHeldLatch.countDown();
                        try {
                            releaseLatch.await(5, TimeUnit.SECONDS);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException(e);
                        }
                    });
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });

            lockHeldLatch.await(5, TimeUnit.SECONDS);

            assertThatThrownBy(() -> lock.doInWriteLock("contended-obj", Duration.ofMillis(100), () -> {}))
                    .isInstanceOf(LockTimeoutException.class)
                    .hasMessageContaining("contended-obj");

            releaseLatch.countDown();
            holder.get(5, TimeUnit.SECONDS);
        }

        assertThat(lock.activeLockCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("NoOpObjectLock executes actions directly")
    void testNoOpObjectLock() throws IOException {
        ObjectLock lock = ObjectLock.none();
        AtomicBoolean flag = new AtomicBoolean(false);

        lock.doInWriteLock("any-id", () -> flag.set(true));
        assertThat(flag).isTrue();

        String val = lock.doInWriteLock("any-id", () -> "hello");
        assertThat(val).isEqualTo("hello");
    }
}
