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

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Character-stream adapter for {@link ChecksumOutputStream}.
 * <p>
 * Computes multiple cryptographic digests concurrently over character data written via {@link Writer#write}.
 */
public class ChecksumWriter extends Writer implements AutoCloseable {

    private final ChecksumOutputStream checksumOutputStream;
    private final Writer delegate;

    /**
     * Constructs a ChecksumWriter with UTF-8 character encoding.
     *
     * @param checksumOutputStream underlying checksum output stream
     */
    public ChecksumWriter(ChecksumOutputStream checksumOutputStream) {
        this(checksumOutputStream, StandardCharsets.UTF_8);
    }

    /**
     * Constructs a ChecksumWriter with custom character encoding.
     *
     * @param checksumOutputStream underlying checksum output stream
     * @param charset              character set
     */
    public ChecksumWriter(ChecksumOutputStream checksumOutputStream, Charset charset) {
        this.checksumOutputStream = Objects.requireNonNull(checksumOutputStream, "checksumOutputStream must not be null");
        this.delegate = new BufferedWriter(new OutputStreamWriter(checksumOutputStream, charset != null ? charset : StandardCharsets.UTF_8));
    }

    @Override
    public void write(char[] cbuf, int off, int len) throws IOException {
        delegate.write(cbuf, off, len);
    }

    @Override
    public void flush() throws IOException {
        delegate.flush();
    }

    @Override
    public void close() throws IOException {
        delegate.flush();
        checksumOutputStream.close();
    }

    /**
     * Returns a map of all calculated hexadecimal digests.
     *
     * @return map of digests
     */
    public Map<DigestAlgorithm, String> getChecksums() {
        return checksumOutputStream.getChecksums();
    }

    /**
     * Returns the computed hex digest for a specific algorithm.
     *
     * @param algorithm target algorithm
     * @return hex digest string
     */
    public String getChecksum(DigestAlgorithm algorithm) {
        return checksumOutputStream.getChecksum(algorithm);
    }

    /**
     * Creates a new ChecksumWriter from a list of algorithms.
     *
     * @param algorithms requested algorithms
     * @return initialized ChecksumWriter
     * @throws IOException if initialization fails
     */
    public static ChecksumWriter of(List<DigestAlgorithm> algorithms) throws IOException {
        return new ChecksumWriter(ChecksumOutputStream.of(algorithms));
    }
}
