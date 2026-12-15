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
package org.objectspace.gocfl.utils.concurrentwriter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Concurrent fan-out stream dispatcher for Java 21+.
 * <p>
 * Duplicates an incoming byte stream written via {@link OutputStream#write} and distributes it
 * concurrently across multiple asynchronous {@link WriterRunner} instances via virtual-thread-backed pipes,
 * while simultaneously passing data synchronously to zero or more direct {@link OutputStream} destinations.
 *
 * <h2>Architecture &amp; Concurrency:</h2>
 * <ul>
 *     <li>Each {@link WriterRunner} is executed in a dedicated Java 21 Virtual Thread.</li>
 *     <li>Non-blocking, high-throughput circular pipes (default 64 KB buffer) decouple consumers.</li>
 *     <li>Panic and exception resilience: Runner failures are safely captured and aggregated on {@link #close()}.</li>
 * </ul>
 */
public class ConcurrentOutputStream extends OutputStream implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(ConcurrentOutputStream.class);
    public static final int DEFAULT_PIPE_BUFFER_SIZE = 64 * 1024; // 64 KB

    private final List<WriterRunner> runners;
    private final List<OutputStream> directOutputs;
    private final List<RunnerPipe> runnerPipes;
    private final Map<String, Throwable> runnerErrors;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final boolean closeDirectOutputs;

    private static class RunnerPipe {
        final WriterRunner runner;
        final PipedInputStream reader;
        final PipedOutputStream writer;
        final CompletableFuture<Void> future;

        RunnerPipe(WriterRunner runner, PipedInputStream reader, PipedOutputStream writer, CompletableFuture<Void> future) {
            this.runner = runner;
            this.reader = reader;
            this.writer = writer;
            this.future = future;
        }
    }

    /**
     * Initializes and starts a new ConcurrentOutputStream.
     *
     * @param runners            list of asynchronous stream runners
     * @param directOutputs      list of direct synchronous output streams
     * @param bufferSize         pipe buffer size in bytes
     * @param closeDirectOutputs whether to close direct output streams when this stream is closed
     * @throws IOException if pipe initialization fails
     */
    public ConcurrentOutputStream(List<WriterRunner> runners,
                                  List<OutputStream> directOutputs,
                                  int bufferSize,
                                  boolean closeDirectOutputs) throws IOException {
        this.runners = runners != null ? new ArrayList<>(runners) : Collections.emptyList();
        this.directOutputs = directOutputs != null ? new ArrayList<>(directOutputs) : Collections.emptyList();
        this.runnerPipes = new ArrayList<>(this.runners.size());
        this.runnerErrors = new ConcurrentHashMap<>();
        this.closeDirectOutputs = closeDirectOutputs;

        startPipes(bufferSize);
    }

    private void startPipes(int bufferSize) throws IOException {
        for (int i = 0; i < runners.size(); i++) {
            WriterRunner runner = runners.get(i);
            String threadName = "concurrent-runner-" + runner.getName() + "-" + i;

            PipedOutputStream pipeOut = new PipedOutputStream();
            PipedInputStream pipeIn = new PipedInputStream(pipeOut, Math.max(1024, bufferSize));

            CompletableFuture<Void> future = new CompletableFuture<>();

            Thread.ofVirtual().name(threadName).start(() -> {
                try {
                    runner.run(pipeIn);
                    future.complete(null);
                } catch (Throwable t) {
                    log.error("Stream runner '{}' failed during execution: {}", runner.getName(), t.getMessage(), t);
                    runnerErrors.put(runner.getName(), t);
                    future.completeExceptionally(t);
                } finally {
                    try {
                        pipeIn.close();
                    } catch (IOException ignored) {
                    }
                }
            });

            runnerPipes.add(new RunnerPipe(runner, pipeIn, pipeOut, future));
        }
    }

    @Override
    public synchronized void write(int b) throws IOException {
        checkNotClosed();
        for (OutputStream direct : directOutputs) {
            direct.write(b);
        }
        for (RunnerPipe rp : runnerPipes) {
            try {
                rp.writer.write(b);
            } catch (IOException e) {
                // Runner may have terminated early due to exception
                handlePipeWriteError(rp, e);
            }
        }
    }

    @Override
    public synchronized void write(byte[] b, int off, int len) throws IOException {
        checkNotClosed();
        Objects.checkFromIndexSize(off, len, b.length);

        for (OutputStream direct : directOutputs) {
            direct.write(b, off, len);
        }
        for (RunnerPipe rp : runnerPipes) {
            try {
                rp.writer.write(b, off, len);
            } catch (IOException e) {
                handlePipeWriteError(rp, e);
            }
        }
    }

    private void handlePipeWriteError(RunnerPipe rp, IOException e) throws IOException {
        if (!runnerErrors.containsKey(rp.runner.getName())) {
            runnerErrors.put(rp.runner.getName(), e);
        }
    }

    private void checkNotClosed() throws IOException {
        if (closed.get()) {
            throw new IOException("ConcurrentOutputStream is closed");
        }
    }

    @Override
    public synchronized void flush() throws IOException {
        checkNotClosed();
        for (OutputStream direct : directOutputs) {
            direct.flush();
        }
        for (RunnerPipe rp : runnerPipes) {
            try {
                rp.writer.flush();
            } catch (IOException e) {
                handlePipeWriteError(rp, e);
            }
        }
    }

    @Override
    public synchronized void close() throws IOException {
        if (!closed.compareAndSet(false, true)) {
            // Already closed: subsequent close returns immediately or throws
            return;
        }

        // 1. Close all pipe writers to send EOF (-1) to all background readers
        for (RunnerPipe rp : runnerPipes) {
            try {
                rp.writer.close();
            } catch (IOException e) {
                runnerErrors.putIfAbsent(rp.runner.getName(), e);
            }
        }

        // 2. Wait for all runner virtual threads to finish processing
        for (RunnerPipe rp : runnerPipes) {
            try {
                rp.future.join();
            } catch (Throwable t) {
                // Extracted from CompletableFuture; runnerErrors already contains root cause
            }
        }

        // 3. Flush or close direct outputs
        for (OutputStream direct : directOutputs) {
            try {
                direct.flush();
                if (closeDirectOutputs) {
                    direct.close();
                }
            } catch (IOException e) {
                runnerErrors.putIfAbsent("directOutput", e);
            }
        }

        // 4. If any runner failed, aggregate and throw ConcurrentStreamException
        if (!runnerErrors.isEmpty()) {
            throw new ConcurrentStreamException(runnerErrors);
        }
    }

    /**
     * Returns an unmodifiable list of all registered {@link WriterRunner} instances.
     *
     * @return runners list
     */
    public List<WriterRunner> getRunners() {
        return Collections.unmodifiableList(runners);
    }

    /**
     * Returns any runner exceptions captured during processing.
     *
     * @return map of runner failures
     */
    public Map<String, Throwable> getRunnerErrors() {
        return Collections.unmodifiableMap(runnerErrors);
    }

    /**
     * Checks if this stream is closed.
     *
     * @return {@code true} if closed
     */
    public boolean isClosed() {
        return closed.get();
    }

    // =========================================================================
    // Static Factories & Builder
    // =========================================================================

    /**
     * Creates a new {@link ConcurrentOutputStream} with runners and direct destinations.
     *
     * @param runners       asynchronous runners
     * @param directOutputs direct synchronous output streams
     * @return initialized ConcurrentOutputStream
     * @throws IOException if pipe initialization fails
     */
    public static ConcurrentOutputStream of(List<WriterRunner> runners, OutputStream... directOutputs) throws IOException {
        return new ConcurrentOutputStream(
                runners,
                directOutputs != null ? List.of(directOutputs) : Collections.emptyList(),
                DEFAULT_PIPE_BUFFER_SIZE,
                false
        );
    }

    /**
     * Returns a new {@link Builder} to construct a {@link ConcurrentOutputStream}.
     *
     * @return builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Fluent builder for {@link ConcurrentOutputStream}.
     */
    public static class Builder {
        private final List<WriterRunner> runners = new ArrayList<>();
        private final List<OutputStream> directOutputs = new ArrayList<>();
        private int bufferSize = DEFAULT_PIPE_BUFFER_SIZE;
        private boolean closeDirectOutputs = false;

        public Builder addRunner(WriterRunner runner) {
            if (runner != null) {
                this.runners.add(runner);
            }
            return this;
        }

        public Builder addRunners(List<WriterRunner> runners) {
            if (runners != null) {
                this.runners.addAll(runners);
            }
            return this;
        }

        public Builder addDirectOutput(OutputStream output) {
            if (output != null) {
                this.directOutputs.add(output);
            }
            return this;
        }

        public Builder bufferSize(int bufferSize) {
            this.bufferSize = bufferSize;
            return this;
        }

        public Builder closeDirectOutputs(boolean closeDirectOutputs) {
            this.closeDirectOutputs = closeDirectOutputs;
            return this;
        }

        public ConcurrentOutputStream build() throws IOException {
            return new ConcurrentOutputStream(runners, directOutputs, bufferSize, closeDirectOutputs);
        }
    }
}
