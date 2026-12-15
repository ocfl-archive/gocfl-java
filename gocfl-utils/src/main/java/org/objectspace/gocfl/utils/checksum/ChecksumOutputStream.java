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
package org.objectspace.gocfl.utils.checksum;

import org.objectspace.gocfl.utils.concurrentwriter.ConcurrentOutputStream;
import org.objectspace.gocfl.utils.concurrentwriter.WriterRunner;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * High-performance concurrent stream-oriented cryptographic digest calculation output stream.
 * <p>
 * Multiplexes incoming bytes written via {@link OutputStream#write} across multiple background
 * {@link WriterRunnerChecksum} workers in virtual threads, computing multiple hash digests (e.g. SHA-512,
 * SHA-256, MD5, Blake2b) in parallel while simultaneously streaming data to zero or more target
 * {@link OutputStream} instances.
 */
public class ChecksumOutputStream extends OutputStream implements AutoCloseable {

    private final ConcurrentOutputStream concurrentOutputStream;
    private final List<WriterRunnerChecksum> checksumRunners;
    private final Map<DigestAlgorithm, WriterRunnerChecksum> enumLookup;
    private final Map<String, WriterRunnerChecksum> nameLookup;

    /**
     * Constructs a ChecksumOutputStream for the requested algorithms and direct outputs.
     *
     * @param algorithms    list of digest algorithms to compute
     * @param directOutputs direct destination output streams
     * @throws IOException if initialization fails
     */
    public ChecksumOutputStream(List<DigestAlgorithm> algorithms, OutputStream... directOutputs) throws IOException {
        this(algorithms, directOutputs != null ? List.of(directOutputs) : Collections.emptyList(), ConcurrentOutputStream.DEFAULT_PIPE_BUFFER_SIZE);
    }

    /**
     * Constructs a ChecksumOutputStream with full parameter control.
     *
     * @param algorithms    list of digest algorithms
     * @param directOutputs list of direct output streams
     * @param bufferSize    pipe buffer size
     * @throws IOException if initialization fails
     */
    public ChecksumOutputStream(List<DigestAlgorithm> algorithms, List<OutputStream> directOutputs, int bufferSize) throws IOException {
        Objects.requireNonNull(algorithms, "algorithms must not be null");

        // De-duplicate algorithms while preserving insertion order
        Set<DigestAlgorithm> uniqueAlgs = new LinkedHashSet<>(algorithms);
        this.checksumRunners = new ArrayList<>(uniqueAlgs.size());
        this.enumLookup = new LinkedHashMap<>(uniqueAlgs.size());
        this.nameLookup = new LinkedHashMap<>(uniqueAlgs.size());

        List<WriterRunner> runners = new ArrayList<>(uniqueAlgs.size());
        for (DigestAlgorithm alg : uniqueAlgs) {
            WriterRunnerChecksum runner = new WriterRunnerChecksum(alg);
            checksumRunners.add(runner);
            runners.add(runner);
            enumLookup.put(alg, runner);
            nameLookup.put(alg.getIdentifier(), runner);
        }

        this.concurrentOutputStream = new ConcurrentOutputStream(
                runners,
                directOutputs != null ? directOutputs : Collections.emptyList(),
                bufferSize,
                false
        );
    }

    @Override
    public void write(int b) throws IOException {
        concurrentOutputStream.write(b);
    }

    @Override
    public void write(byte[] b) throws IOException {
        concurrentOutputStream.write(b);
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        concurrentOutputStream.write(b, off, len);
    }

    @Override
    public void flush() throws IOException {
        concurrentOutputStream.flush();
    }

    @Override
    public void close() throws IOException {
        concurrentOutputStream.close();
    }

    /**
     * Returns a map of all calculated hexadecimal digests keyed by {@link DigestAlgorithm}.
     * <p>
     * Note: {@link #close()} must be called prior to invoking this method.
     *
     * @return map of algorithm to hex digest string
     * @throws IllegalStateException if the stream is not yet closed
     */
    public Map<DigestAlgorithm, String> getChecksums() {
        Map<DigestAlgorithm, String> results = new LinkedHashMap<>(checksumRunners.size());
        for (WriterRunnerChecksum runner : checksumRunners) {
            if (runner.getEffectiveAlgorithm() != null) {
                results.put(runner.getEffectiveAlgorithm(), runner.getDigestHex());
            }
        }
        return Collections.unmodifiableMap(results);
    }

    /**
     * Returns a map of all calculated hexadecimal digests keyed by string algorithm identifier.
     *
     * @return map of identifier to hex digest string
     */
    public Map<String, String> getChecksumsByName() {
        Map<String, String> results = new LinkedHashMap<>(checksumRunners.size());
        for (WriterRunnerChecksum runner : checksumRunners) {
            results.put(runner.getAlgorithmName(), runner.getDigestHex());
        }
        return Collections.unmodifiableMap(results);
    }

    /**
     * Returns the computed hex digest for a specific {@link DigestAlgorithm}.
     *
     * @param algorithm target algorithm
     * @return hex digest string
     * @throws IllegalArgumentException if the algorithm was not requested
     */
    public String getChecksum(DigestAlgorithm algorithm) {
        WriterRunnerChecksum runner = enumLookup.get(algorithm);
        if (runner == null) {
            throw new IllegalArgumentException("Algorithm '" + algorithm + "' was not configured for this ChecksumOutputStream");
        }
        return runner.getDigestHex();
    }

    /**
     * Returns the computed hex digest for a specific algorithm name.
     *
     * @param algorithmName target algorithm identifier
     * @return hex digest string
     * @throws IllegalArgumentException if the algorithm was not requested
     */
    public String getChecksum(String algorithmName) {
        if (algorithmName == null) {
            throw new IllegalArgumentException("algorithmName must not be null");
        }
        WriterRunnerChecksum runner = nameLookup.get(algorithmName.toLowerCase());
        if (runner == null) {
            throw new IllegalArgumentException("Algorithm '" + algorithmName + "' was not configured for this ChecksumOutputStream");
        }
        return runner.getDigestHex();
    }

    /**
     * Checks if this stream is closed.
     *
     * @return {@code true} if closed
     */
    public boolean isClosed() {
        return concurrentOutputStream.isClosed();
    }

    // =========================================================================
    // Static Factories & Builder
    // =========================================================================

    /**
     * Creates a {@link ChecksumOutputStream} for the given algorithms and direct destination streams.
     *
     * @param algorithms    algorithms to compute
     * @param directOutputs direct destination streams
     * @return initialized stream
     * @throws IOException if initialization fails
     */
    public static ChecksumOutputStream of(List<DigestAlgorithm> algorithms, OutputStream... directOutputs) throws IOException {
        return new ChecksumOutputStream(algorithms, directOutputs);
    }

    /**
     * Returns a new {@link Builder} to construct a {@link ChecksumOutputStream}.
     *
     * @return builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Fluent builder for {@link ChecksumOutputStream}.
     */
    public static class Builder {
        private final List<DigestAlgorithm> algorithms = new ArrayList<>();
        private final List<OutputStream> directOutputs = new ArrayList<>();
        private int bufferSize = ConcurrentOutputStream.DEFAULT_PIPE_BUFFER_SIZE;

        public Builder addAlgorithm(DigestAlgorithm algorithm) {
            if (algorithm != null) {
                this.algorithms.add(algorithm);
            }
            return this;
        }

        public Builder addAlgorithms(DigestAlgorithm... algorithms) {
            if (algorithms != null) {
                Collections.addAll(this.algorithms, algorithms);
            }
            return this;
        }

        public Builder addAlgorithms(List<DigestAlgorithm> algorithms) {
            if (algorithms != null) {
                this.algorithms.addAll(algorithms);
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

        public ChecksumOutputStream build() throws IOException {
            return new ChecksumOutputStream(algorithms, directOutputs, bufferSize);
        }
    }
}
