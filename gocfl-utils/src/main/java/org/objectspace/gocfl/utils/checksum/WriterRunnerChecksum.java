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

import org.objectspace.gocfl.utils.concurrentwriter.WriterRunner;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * {@link WriterRunner} implementation that calculates a cryptographic or structural digest
 * over an incoming byte stream asynchronously.
 */
public class WriterRunnerChecksum implements WriterRunner {

    private static final int BUFFER_SIZE = 32 * 1024; // 32 KB chunk buffer

    private final DigestAlgorithm algorithm;
    private final String customAlgorithmName;
    private volatile byte[] digestBytes;
    private volatile String digestHex;
    private volatile Throwable error;

    /**
     * Constructs a new WriterRunnerChecksum for the specified standard {@link DigestAlgorithm}.
     *
     * @param algorithm target algorithm
     */
    public WriterRunnerChecksum(DigestAlgorithm algorithm) {
        this.algorithm = Objects.requireNonNull(algorithm, "algorithm must not be null");
        this.customAlgorithmName = null;
    }

    /**
     * Constructs a new WriterRunnerChecksum for a custom algorithm identifier.
     *
     * @param algorithmName target algorithm name
     */
    public WriterRunnerChecksum(String algorithmName) {
        this.customAlgorithmName = Objects.requireNonNull(algorithmName, "algorithmName must not be null");
        this.algorithm = DigestAlgorithm.from(algorithmName).orElse(null);
    }

    @Override
    public void run(InputStream input) throws Exception {
        try {
            MessageDigest digest = createDigest();
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = input.read(buffer)) != -1) {
                if (read > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            this.digestBytes = digest.digest();
            if (getEffectiveAlgorithm() == DigestAlgorithm.SIZE) {
                // Size returns ASCII decimal string
                this.digestHex = new String(this.digestBytes, StandardCharsets.UTF_8);
            } else {
                this.digestHex = HexFormat.of().formatHex(this.digestBytes);
            }
        } catch (Throwable t) {
            this.error = t;
            throw t;
        }
    }

    private MessageDigest createDigest() throws NoSuchAlgorithmException {
        if (algorithm != null) {
            return DigestRegistry.getDigest(algorithm);
        }
        return DigestRegistry.getDigest(customAlgorithmName);
    }

    @Override
    public String getName() {
        return "WriterRunnerChecksum_" + getAlgorithmName();
    }

    /**
     * Returns the algorithm name.
     *
     * @return algorithm identifier
     */
    public String getAlgorithmName() {
        return algorithm != null ? algorithm.getIdentifier() : customAlgorithmName;
    }

    /**
     * Returns the {@link DigestAlgorithm} or {@code null} if custom.
     *
     * @return algorithm enum
     */
    public DigestAlgorithm getEffectiveAlgorithm() {
        return algorithm;
    }

    /**
     * Returns the computed digest as a lowercase hexadecimal string (or decimal string for SIZE).
     *
     * @return hex digest string
     * @throws IllegalStateException if stream has not finished or failed
     */
    public String getDigestHex() {
        if (error != null) {
            throw new IllegalStateException("Checksum calculation failed: " + error.getMessage(), error);
        }
        if (digestHex == null) {
            throw new IllegalStateException("Checksum calculation has not finished yet (close the stream first)");
        }
        return digestHex;
    }

    /**
     * Returns the raw computed digest bytes.
     *
     * @return digest bytes
     */
    public byte[] getDigestBytes() {
        if (error != null) {
            throw new IllegalStateException("Checksum calculation failed: " + error.getMessage(), error);
        }
        if (digestBytes == null) {
            throw new IllegalStateException("Checksum calculation has not finished yet");
        }
        return digestBytes.clone();
    }

    /**
     * Returns any error encountered during digest calculation.
     *
     * @return error or null
     */
    public Throwable getError() {
        return error;
    }
}
