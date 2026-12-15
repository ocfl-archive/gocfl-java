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
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Distributed cluster-wide Redis inventory cache for OCFL repositories.
 * <p>
 * Stores serialized JSON representations of {@link Inventory} instances in Redis, enabling
 * instant cache warm-ups across clustered application nodes and web services.
 */
public class RedisInventoryCache implements InventoryCache, AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(RedisInventoryCache.class);

    private static final String DEFAULT_KEY_PREFIX = "ocfl:cache:inv:";
    private static final Duration DEFAULT_TTL = Duration.ofHours(2);

    private final RedisClientAdapter adapter;
    private final String keyPrefix;
    private final Duration ttl;

    private RedisInventoryCache(Builder builder) {
        this.adapter = Objects.requireNonNull(builder.adapter, "Redis client adapter must not be null");
        this.keyPrefix = builder.keyPrefix != null ? builder.keyPrefix : DEFAULT_KEY_PREFIX;
        this.ttl = builder.ttl != null ? builder.ttl : DEFAULT_TTL;
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public Optional<Inventory> get(String objectId) {
        if (objectId == null) {
            return Optional.empty();
        }
        try {
            String key = keyPrefix + objectId;
            Object result = adapter.executeCommand("GET", key);
            if (result instanceof String json && !json.isBlank()) {
                return Optional.of(Inventory.deserialize(json));
            }
        } catch (Exception e) {
            LOG.warn("Failed to retrieve inventory from Redis for objectId '{}': {}", objectId, e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<Inventory> get(String objectId, VersionNumber version) {
        if (objectId == null) {
            return Optional.empty();
        }
        if (version == null) {
            return get(objectId);
        }
        try {
            String key = keyPrefix + objectId + "@" + version;
            Object result = adapter.executeCommand("GET", key);
            if (result instanceof String json && !json.isBlank()) {
                return Optional.of(Inventory.deserialize(json));
            }
        } catch (Exception e) {
            LOG.warn("Failed to retrieve versioned inventory from Redis for objectId '{}@{}': {}", objectId, version, e.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public void put(Inventory inventory) {
        if (inventory == null || inventory.getId() == null) {
            return;
        }

        try {
            String objectId = inventory.getId();
            String key = keyPrefix + objectId;
            String json = inventory.serialize();
            long seconds = Math.max(1, ttl.toSeconds());

            adapter.executeCommand("SET", key, json, "EX", String.valueOf(seconds));

            if (inventory.getHead() != null) {
                String vKey = keyPrefix + objectId + "@" + inventory.getHead();
                adapter.executeCommand("SET", vKey, json, "EX", String.valueOf(seconds));
            }
        } catch (Exception e) {
            LOG.warn("Failed to store inventory in Redis for objectId '{}': {}", inventory.getId(), e.getMessage());
        }
    }

    @Override
    public void invalidate(String objectId) {
        if (objectId == null) {
            return;
        }
        try {
            String key = keyPrefix + objectId;
            adapter.executeCommand("DEL", key);
        } catch (Exception e) {
            LOG.warn("Failed to invalidate inventory in Redis for objectId '{}': {}", objectId, e.getMessage());
        }
    }

    @Override
    public void invalidateAll() {
        // Safe clear is intentionally non-destructive across shared Redis databases
    }

    @Override
    public void close() {
        if (adapter instanceof Closeable closeable) {
            try {
                closeable.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static class Builder {
        private RedisClientAdapter adapter;
        private String keyPrefix = DEFAULT_KEY_PREFIX;
        private Duration ttl = DEFAULT_TTL;

        private String host;
        private int port = 6379;
        private String password;
        private boolean useTls = false;
        private Duration timeout = Duration.ofSeconds(5);

        public Builder withAdapter(RedisClientAdapter adapter) {
            this.adapter = adapter;
            return this;
        }

        public Builder withKeyPrefix(String keyPrefix) {
            this.keyPrefix = keyPrefix;
            return this;
        }

        public Builder withTtl(Duration ttl) {
            this.ttl = ttl;
            return this;
        }

        public Builder withHost(String host) {
            this.host = host;
            return this;
        }

        public Builder withPort(int port) {
            this.port = port;
            return this;
        }

        public Builder withPassword(String password) {
            this.password = password;
            return this;
        }

        public Builder withTls(boolean useTls) {
            this.useTls = useTls;
            return this;
        }

        public Builder withTimeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public RedisInventoryCache build() {
            if (this.adapter == null) {
                if (this.host == null || this.host.isBlank()) {
                    throw new IllegalStateException("Either RedisClientAdapter or Redis host must be configured");
                }
                this.adapter = new SimpleRedisSocketClient(host, port, password, useTls, timeout);
            }
            return new RedisInventoryCache(this);
        }
    }

    private static class SimpleRedisSocketClient implements RedisClientAdapter, Closeable {
        private final String host;
        private final int port;
        private final String password;
        private final boolean useTls;
        private final int timeoutMillis;

        private Socket socket;
        private InputStream in;
        private OutputStream out;

        SimpleRedisSocketClient(String host, int port, String password, boolean useTls, Duration timeout) {
            this.host = host;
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
            } finally {
                socket = null;
                in = null;
                out = null;
            }
        }

        @Override
        public synchronized void close() throws IOException {
            closeSocketQuietly();
        }
    }
}
