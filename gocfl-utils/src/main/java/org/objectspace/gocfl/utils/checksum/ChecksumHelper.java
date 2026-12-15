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

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * High-level utility methods for streaming copy, single digest calculation,
 * and timing-attack-safe constant-time checksum verification.
 */
public final class ChecksumHelper {

    private static final int BUFFER_SIZE = 32 * 1024; // 32 KB

    private ChecksumHelper() {
    }

    /**
     * Reads all bytes from {@code src} until EOF and writes them concurrently to all {@code dst} streams
     * while simultaneously calculating the requested cryptographic checksums in parallel.
     *
     * @param checksums list of algorithms to compute
     * @param src       input stream source
     * @param dst       zero or more target output streams
     * @return map of calculated hex digests keyed by algorithm
     * @throws IOException if I/O or checksum calculation fails
     */
    public static Map<DigestAlgorithm, String> copy(List<DigestAlgorithm> checksums,
                                                   InputStream src,
                                                   OutputStream... dst) throws IOException {
        Objects.requireNonNull(checksums, "checksums list must not be null");
        Objects.requireNonNull(src, "source InputStream must not be null");

        ChecksumOutputStream cw = ChecksumOutputStream.of(checksums, dst);
        try {
            src.transferTo(cw);
            cw.flush();
        } finally {
            cw.close();
        }
        return cw.getChecksums();
    }

    /**
     * Computes the hexadecimal digest of an {@link InputStream} for the given algorithm.
     *
     * @param src       input stream
     * @param algorithm digest algorithm
     * @return lowercase hexadecimal digest string (or decimal string for SIZE)
     * @throws IOException if stream reading fails
     */
    public static String checksum(InputStream src, DigestAlgorithm algorithm) throws IOException {
        Objects.requireNonNull(src, "src must not be null");
        Objects.requireNonNull(algorithm, "algorithm must not be null");

        try {
            MessageDigest digest = DigestRegistry.getDigest(algorithm);
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = src.read(buffer)) != -1) {
                if (read > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            byte[] result = digest.digest();
            if (algorithm == DigestAlgorithm.SIZE) {
                return new String(result, StandardCharsets.UTF_8);
            }
            return HexFormat.of().formatHex(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("Unsupported digest algorithm: " + algorithm, e);
        }
    }

    /**
     * Computes the hexadecimal digest of a byte array for the given algorithm.
     *
     * @param data      byte array
     * @param algorithm digest algorithm
     * @return lowercase hexadecimal digest string
     * @throws IOException if algorithm lookup fails
     */
    public static String checksumBytes(byte[] data, DigestAlgorithm algorithm) throws IOException {
        Objects.requireNonNull(data, "data must not be null");
        Objects.requireNonNull(algorithm, "algorithm must not be null");

        try {
            MessageDigest digest = DigestRegistry.getDigest(algorithm);
            digest.update(data);
            byte[] result = digest.digest();
            if (algorithm == DigestAlgorithm.SIZE) {
                return new String(result, StandardCharsets.UTF_8);
            }
            return HexFormat.of().formatHex(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("Unsupported digest algorithm: " + algorithm, e);
        }
    }

    /**
     * Computes the hexadecimal digest of a UTF-8 string for the given algorithm.
     *
     * @param text      string content
     * @param algorithm digest algorithm
     * @return lowercase hexadecimal digest string
     * @throws IOException if algorithm lookup fails
     */
    public static String checksumString(String text, DigestAlgorithm algorithm) throws IOException {
        Objects.requireNonNull(text, "text must not be null");
        return checksumBytes(text.getBytes(StandardCharsets.UTF_8), algorithm);
    }

    /**
     * Verifies that the checksum of an {@link InputStream} matches the expected digest.
     * Uses {@link MessageDigest#isEqual} for constant-time comparison against timing attacks.
     *
     * @param src            input stream
     * @param algorithm      digest algorithm
     * @param expectedDigest expected hexadecimal digest
     * @return {@code true} if digests match
     * @throws IOException if stream reading fails
     */
    public static boolean verify(InputStream src, DigestAlgorithm algorithm, String expectedDigest) throws IOException {
        if (expectedDigest == null) {
            return false;
        }
        String actual = checksum(src, algorithm);
        return constantTimeEquals(actual, expectedDigest);
    }

    /**
     * Verifies that the checksum of a byte array matches the expected digest.
     *
     * @param data           byte array
     * @param algorithm      digest algorithm
     * @param expectedDigest expected hexadecimal digest
     * @return {@code true} if digests match
     * @throws IOException if algorithm lookup fails
     */
    public static boolean verifyBytes(byte[] data, DigestAlgorithm algorithm, String expectedDigest) throws IOException {
        if (expectedDigest == null) {
            return false;
        }
        String actual = checksumBytes(data, algorithm);
        return constantTimeEquals(actual, expectedDigest);
    }

    /**
     * Verifies that the checksum of a UTF-8 string matches the expected digest.
     *
     * @param text           string content
     * @param algorithm      digest algorithm
     * @param expectedDigest expected hexadecimal digest
     * @return {@code true} if digests match
     * @throws IOException if algorithm lookup fails
     */
    public static boolean verifyString(String text, DigestAlgorithm algorithm, String expectedDigest) throws IOException {
        Objects.requireNonNull(text, "text must not be null");
        return verifyBytes(text.getBytes(StandardCharsets.UTF_8), algorithm, expectedDigest);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        String cleanA = a.trim().toLowerCase(Locale.ROOT);
        String cleanB = b.trim().toLowerCase(Locale.ROOT);
        return MessageDigest.isEqual(cleanA.getBytes(StandardCharsets.UTF_8), cleanB.getBytes(StandardCharsets.UTF_8));
    }
}
