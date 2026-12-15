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

import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Distributed Redis lock adapter for clustered multi-node OCFL deployments.
 * <p>
 * Uses Redis atomic {@code SET key owner NX PX leaseTime} along with Lua scripts for
 * safe ownership release and lease heartbeat extensions.
 * <p>
 * Can be used out-of-the-box via the built-in zero-dependency socket client (supporting
 * standalone Redis, Valkey, KeyDB, passwords, and TLS) or integrated with existing client
 * frameworks (Jedis, Lettuce, Redisson, Quarkus, Spring) via {@link RedisClientAdapter}.
 */
public class RedisObjectLock implements ObjectLock, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(RedisObjectLock.class);

    private static final String DEFAULT_KEY_PREFIX = "ocfl:lock:";
    private static final Duration DEFAULT_LEASE_DURATION = Duration.ofSeconds(30);
    private static final Duration DEFAULT_WAIT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration DEFAULT_POLL_INTERVAL = Duration.ofMillis(20);

    private static final String RELEASE_LUA_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "return redis.call('del', KEYS[1]) " +
            "else " +
            "return 0 " +
            "end";

    private static final String RENEW_LUA_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "return redis.call('pexpire', KEYS[1], ARGV[2]) " +
            "else " +
            "return 0 " +
            "end";

    private final RedisClientAdapter adapter;
    private final String keyPrefix;
    private final String lockOwner;
    private final Duration leaseDuration;
    private final Duration defaultWaitTimeout;
    private final Duration pollInterval;
    private final boolean enableHeartbeat;

    private final ScheduledExecutorService heartbeatScheduler;
    private final boolean ownsScheduler;
    private final ConcurrentHashMap<String, ScheduledFuture<?>> activeHeartbeats = new ConcurrentHashMap<>();
    private final ThreadLocal<Map<String, ReentrantCounter>> threadReentrancy = ThreadLocal.withInitial(HashMap::new);

    private RedisObjectLock(Builder builder) {
        this.adapter = Objects.requireNonNull(builder.adapter, "Redis client adapter must not be null");
        this.keyPrefix = builder.keyPrefix != null ? builder.keyPrefix : DEFAULT_KEY_PREFIX;
        this.lockOwner = builder.lockOwner != null ? builder.lockOwner : defaultLockOwner();
        this.leaseDuration = builder.leaseDuration != null ? builder.leaseDuration : DEFAULT_LEASE_DURATION;
        this.defaultWaitTimeout = builder.defaultWaitTimeout != null ? builder.defaultWaitTimeout : DEFAULT_WAIT_TIMEOUT;
        this.pollInterval = builder.pollInterval != null ? builder.pollInterval : DEFAULT_POLL_INTERVAL;
        this.enableHeartbeat = builder.enableHeartbeat;

        if (this.enableHeartbeat) {
            this.heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "ocfl-redis-lock-heartbeat");
                t.setDaemon(true);
                return t;
            });
            this.ownsScheduler = true;
        } else {
            this.heartbeatScheduler = null;
            this.ownsScheduler = false;
        }
    }

    public static RedisObjectLock of(String host, int port) {
        return builder().host(host).port(port).build();
    }

    public static RedisObjectLock of(RedisClientAdapter adapter) {
        return builder().clientAdapter(adapter).build();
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
            LOG.trace("Reentrant Redis lock acquisition for object '{}' by owner '{}' (depth: {})", objectId, lockOwner, counter.count);
            return () -> releaseReentrant(objectId);
        }

        String redisKey = keyPrefix + objectId;
        long leaseMillis = leaseDuration.toMillis();
        long startTime = System.nanoTime();
        long maxWaitNanos = effectiveTimeout.toNanos();

        while (true) {
            if (tryAcquire(redisKey, leaseMillis)) {
                reentrantMap.put(objectId, new ReentrantCounter(1));
                startHeartbeatIfNeeded(objectId, redisKey);
                LOG.debug("Acquired Redis lock for object '{}' (key '{}') by owner '{}'", objectId, redisKey, lockOwner);
                return () -> releaseLock(objectId, redisKey);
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
                throw new LockException("Interrupted while waiting for Redis lock on object: " + objectId, e);
            }
        }
    }

    private boolean tryAcquire(String redisKey, long leaseMillis) throws IOException {
        // SET key owner NX PX leaseMillis
        Object result = adapter.executeCommand("SET", redisKey, lockOwner, "NX", "PX", String.valueOf(leaseMillis));
        return result != null && "OK".equalsIgnoreCase(result.toString());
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

    private void releaseLock(String objectId, String redisKey) throws IOException {
        releaseReentrant(objectId);
        stopHeartbeat(objectId);

        // Run Lua script to delete only if we are still the lock owner
        Object result = adapter.executeCommand("EVAL", RELEASE_LUA_SCRIPT, "1", redisKey, lockOwner);
        LOG.debug("Released Redis lock for object '{}' (result: {})", objectId, result);
    }

    private void startHeartbeatIfNeeded(String objectId, String redisKey) {
        if (!enableHeartbeat || heartbeatScheduler == null) {
            return;
        }

        long heartbeatIntervalMillis = Math.max(50, leaseDuration.toMillis() / 3);
        long leaseMillis = leaseDuration.toMillis();

        ScheduledFuture<?> future = heartbeatScheduler.scheduleAtFixedRate(() -> {
            try {
                renewLease(redisKey, leaseMillis);
            } catch (Exception e) {
                LOG.warn("Failed to renew Redis lock lease for key '{}': {}", redisKey, e.getMessage());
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

    private void renewLease(String redisKey, long leaseMillis) throws IOException {
        adapter.executeCommand("EVAL", RENEW_LUA_SCRIPT, "1", redisKey, lockOwner, String.valueOf(leaseMillis));
    }

    @Override
    public void close() throws IOException {
        activeHeartbeats.values().forEach(f -> f.cancel(true));
        activeHeartbeats.clear();
        if (ownsScheduler && heartbeatScheduler != null) {
            heartbeatScheduler.shutdownNow();
        }
        if (adapter instanceof Closeable closeable) {
            closeable.close();
        }
    }

    public String getKeyPrefix() {
        return keyPrefix;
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

    private static final class ReentrantCounter {
        private int count;

        private ReentrantCounter(int count) {
            this.count = count;
        }
    }

    /**
     * Built-in lightweight RESP protocol socket adapter.
     */
    public static final class RespSocketAdapter implements RedisClientAdapter, Closeable {
        private final String host;
        private final int port;
        private final String password;
        private final boolean useTls;
        private final int timeoutMillis;

        private Socket socket;
        private InputStream in;
        private OutputStream out;

        public RespSocketAdapter(String host, int port, String password, boolean useTls, Duration timeout) {
            this.host = host != null ? host : "localhost";
            this.port = port > 0 ? port : 6379;
            this.password = password;
            this.useTls = useTls;
            this.timeoutMillis = (int) (timeout != null ? timeout.toMillis() : 5000);
        }

        private synchronized void ensureConnected() throws IOException {
            if (socket != null && !socket.isClosed() && socket.isConnected()) {
                return;
            }

            if (useTls) {
                socket = SSLSocketFactory.getDefault().createSocket(host, port);
            } else {
                socket = new Socket(host, port);
            }
            socket.setSoTimeout(timeoutMillis);
            socket.setTcpNoDelay(true);

            in = new BufferedInputStream(socket.getInputStream());
            out = new BufferedOutputStream(socket.getOutputStream());

            if (password != null && !password.isEmpty()) {
                executeCommandInternal("AUTH", password);
            }
        }

        @Override
        public synchronized Object executeCommand(String command, Object... args) throws IOException {
            ensureConnected();
            try {
                return executeCommandInternal(command, args);
            } catch (IOException e) {
                // Connection might be stale, retry once
                closeSocketQuietly();
                ensureConnected();
                return executeCommandInternal(command, args);
            }
        }

        private Object executeCommandInternal(String command, Object... args) throws IOException {
            int totalArgs = 1 + (args != null ? args.length : 0);
            out.write(('*' + String.valueOf(totalArgs) + "\r\n").getBytes(StandardCharsets.US_ASCII));

            writeBulkString(command);
            if (args != null) {
                for (Object arg : args) {
                    writeBulkString(String.valueOf(arg));
                }
            }
            out.flush();

            return readRespResponse();
        }

        private void writeBulkString(String str) throws IOException {
            byte[] bytes = str.getBytes(StandardCharsets.UTF_8);
            out.write(('$' + String.valueOf(bytes.length) + "\r\n").getBytes(StandardCharsets.US_ASCII));
            out.write(bytes);
            out.write("\r\n".getBytes(StandardCharsets.US_ASCII));
        }

        private Object readRespResponse() throws IOException {
            int prefix = in.read();
            if (prefix == -1) {
                throw new IOException("Unexpected end of stream from Redis server");
            }

            return switch ((char) prefix) {
                case '+' -> readLine();
                case '-' -> {
                    String err = readLine();
                    throw new IOException("Redis error: " + err);
                }
                case ':' -> Long.parseLong(readLine());
                case '$' -> {
                    int len = Integer.parseInt(readLine());
                    if (len == -1) {
                        yield null;
                    }
                    byte[] data = in.readNBytes(len);
                    in.read(); // '\r'
                    in.read(); // '\n'
                    yield new String(data, StandardCharsets.UTF_8);
                }
                case '*' -> {
                    int numItems = Integer.parseInt(readLine());
                    if (numItems == -1) {
                        yield null;
                    }
                    Object[] arr = new Object[numItems];
                    for (int i = 0; i < numItems; i++) {
                        arr[i] = readRespResponse();
                    }
                    yield arr;
                }
                default -> throw new IOException("Unknown RESP response type prefix: " + (char) prefix);
            };
        }

        private String readLine() throws IOException {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            int c;
            while ((c = in.read()) != -1) {
                if (c == '\r') {
                    int next = in.read();
                    if (next == '\n') {
                        break;
                    }
                    buf.write(c);
                    if (next != -1) buf.write(next);
                } else {
                    buf.write(c);
                }
            }
            return buf.toString(StandardCharsets.UTF_8);
        }

        private void closeSocketQuietly() {
            try {
                if (socket != null) {
                    socket.close();
                }
            } catch (Exception ignored) {
            }
            socket = null;
            in = null;
            out = null;
        }

        @Override
        public synchronized void close() {
            closeSocketQuietly();
        }
    }

    /**
     * Fluent Builder for {@link RedisObjectLock}.
     */
    public static class Builder {
        private RedisClientAdapter adapter;
        private String host = "localhost";
        private int port = 6379;
        private String password;
        private boolean useTls = false;
        private String keyPrefix = DEFAULT_KEY_PREFIX;
        private String lockOwner;
        private Duration leaseDuration = DEFAULT_LEASE_DURATION;
        private Duration defaultWaitTimeout = DEFAULT_WAIT_TIMEOUT;
        private Duration pollInterval = DEFAULT_POLL_INTERVAL;
        private boolean enableHeartbeat = true;

        public Builder clientAdapter(RedisClientAdapter adapter) {
            this.adapter = adapter;
            return this;
        }

        public Builder host(String host) {
            this.host = host;
            return this;
        }

        public Builder port(int port) {
            this.port = port;
            return this;
        }

        public Builder password(String password) {
            this.password = password;
            return this;
        }

        public Builder useTls(boolean useTls) {
            this.useTls = useTls;
            return this;
        }

        public Builder uri(String uriString) {
            return uri(URI.create(uriString));
        }

        public Builder uri(URI uri) {
            if (uri.getHost() != null) {
                this.host = uri.getHost();
            }
            if (uri.getPort() > 0) {
                this.port = uri.getPort();
            }
            if (uri.getUserInfo() != null) {
                String userInfo = uri.getUserInfo();
                int idx = userInfo.indexOf(':');
                this.password = idx >= 0 ? userInfo.substring(idx + 1) : userInfo;
            }
            if ("rediss".equalsIgnoreCase(uri.getScheme())) {
                this.useTls = true;
            }
            return this;
        }

        public Builder keyPrefix(String keyPrefix) {
            this.keyPrefix = keyPrefix;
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

        public Builder enableHeartbeat(boolean enableHeartbeat) {
            this.enableHeartbeat = enableHeartbeat;
            return this;
        }

        public RedisObjectLock build() {
            if (adapter == null) {
                adapter = new RespSocketAdapter(host, port, password, useTls, defaultWaitTimeout);
            }
            return new RedisObjectLock(this);
        }
    }
}
