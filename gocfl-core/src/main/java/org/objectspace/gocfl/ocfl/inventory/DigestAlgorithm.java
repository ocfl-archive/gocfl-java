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
package org.objectspace.gocfl.ocfl.inventory;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Supported cryptographic digest algorithms for OCFL inventories and fixity blocks.
 * <p>
 * Under the OCFL specification:
 * <ul>
 *   <li>{@link #SHA512}: Recommended primary digest algorithm for OCFL object inventories.</li>
 *   <li>{@link #SHA256}: Allowed primary digest algorithm, but discouraged in OCFL 1.1+.</li>
 *   <li>{@link #SHA1}, {@link #MD5}, {@link #BLAKE2B_512}: Allowed for auxiliary fixity blocks.</li>
 * </ul>
 *
 * @see <a href="https://ocfl.io/1.1/spec/#digests">OCFL 1.1 Digest Algorithms</a>
 */
public enum DigestAlgorithm {

    /**
     * SHA-512 (Recommended standard primary digest algorithm for OCFL).
     */
    SHA512("sha512", "SHA-512"),

    /**
     * SHA-256 (Allowed primary digest algorithm, but discouraged in OCFL 1.1).
     */
    SHA256("sha256", "SHA-256"),

    /**
     * SHA-1 (Allowed for fixity blocks only).
     */
    SHA1("sha1", "SHA-1"),

    /**
     * MD5 (Allowed for fixity blocks only).
     */
    MD5("md5", "MD5"),

    /**
     * BLAKE2b-160 (Allowed for fixity blocks).
     */
    BLAKE2B_160("blake2b-160", "BLAKE2b-160"),

    /**
     * BLAKE2b-256 (Allowed for fixity blocks).
     */
    BLAKE2B_256("blake2b-256", "BLAKE2b-256"),

    /**
     * BLAKE2b-384 (Allowed for fixity blocks).
     */
    BLAKE2B_384("blake2b-384", "BLAKE2b-384"),

    /**
     * BLAKE2b-512 (Allowed for fixity blocks).
     */
    BLAKE2B_512("blake2b-512", "BLAKE2b-512"),

    /**
     * Size in bytes (Allowed for fixity blocks).
     */
    SIZE("size", "SIZE");

    private final String identifier;
    private final String standardAlgorithmName;

    DigestAlgorithm(String identifier, String standardAlgorithmName) {
        this.identifier = identifier;
        this.standardAlgorithmName = standardAlgorithmName;
    }

    /**
     * Returns the OCFL identifier of this algorithm (e.g. {@code "sha512"}).
     *
     * @return lowercase algorithm identifier
     */
    @JsonValue
    public String getIdentifier() {
        return identifier;
    }

    public String getValue() {
        return identifier;
    }

    public String getAlgorithmName() {
        return standardAlgorithmName;
    }

    public static DigestAlgorithm fromValue(String value) {
        return fromIdentifier(value);
    }

    /**
     * Resolves a {@link DigestAlgorithm} from its OCFL identifier or standard JCA name.
     *
     * @param identifier algorithm identifier (e.g. {@code "sha512"}, {@code "sha256"}, {@code "md5"})
     * @return matching {@link DigestAlgorithm}
     * @throws IllegalArgumentException if identifier is null, blank, or unsupported
     */
    public static DigestAlgorithm from(String identifier) {
        return fromIdentifier(identifier);
    }

    /**
     * Returns the standard Java Security {@link MessageDigest} algorithm name (e.g. {@code "SHA-512"}).
     *
     * @return standard JCA algorithm name
     */
    public String getStandardAlgorithmName() {
        return standardAlgorithmName;
    }

    /**
     * Checks if this algorithm is allowed as a primary inventory digest algorithm (SHA-512 or SHA-256).
     *
     * @return {@code true} if allowed as primary algorithm
     */
    public boolean isSupportedPrimaryAlgorithm() {
        return this == SHA512 || this == SHA256;
    }

    /**
     * Checks if this algorithm is the recommended primary algorithm in OCFL (SHA-512).
     *
     * @return {@code true} if SHA-512
     */
    public boolean isRecommendedPrimaryAlgorithm() {
        return this == SHA512;
    }

    /**
     * Creates a new standard Java {@link MessageDigest} instance for this algorithm.
     *
     * @return initialized MessageDigest instance
     * @throws IllegalStateException if the algorithm is not available in the current JVM
     */
    public MessageDigest createMessageDigest() {
        try {
            return org.objectspace.gocfl.utils.checksum.DigestRegistry.getDigest(identifier);
        } catch (Exception e) {
            try {
                return MessageDigest.getInstance(standardAlgorithmName);
            } catch (NoSuchAlgorithmException ex) {
                throw new IllegalStateException("Digest algorithm not available in current JVM: " + standardAlgorithmName, ex);
            }
        }
    }

    /**
     * Calculates the lowercase hex-encoded checksum of the given byte array.
     *
     * @param data byte array to hash
     * @return lowercase hex-encoded digest string (or byte count for SIZE)
     */
    public String calculateChecksum(byte[] data) {
        Objects.requireNonNull(data, "data must not be null");
        if (this == SIZE) {
            return String.valueOf(data.length);
        }
        MessageDigest md = createMessageDigest();
        byte[] digest = md.digest(data);
        return HexFormat.of().formatHex(digest);
    }

    /**
     * Checks if this algorithm is an OCFL standard primary algorithm (SHA-512 or SHA-256).
     *
     * @return {@code true} if SHA-512 or SHA-256
     */
    public boolean isOcflStandard() {
        return isSupportedPrimaryAlgorithm();
    }

    /**
     * Calculates the lowercase hex-encoded checksum of data from the given input stream.
     *
     * @param in input stream to read
     * @return lowercase hex-encoded digest string (or byte count for SIZE)
     * @throws RuntimeException if an I/O error occurs
     */
    public String calculateChecksum(InputStream in) {
        Objects.requireNonNull(in, "in must not be null");
        try {
            MessageDigest md = createMessageDigest();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                md.update(buffer, 0, read);
            }
            byte[] digest = md.digest();
            if (this == SIZE) {
                return new String(digest, StandardCharsets.UTF_8);
            }
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new RuntimeException("Failed to calculate checksum: " + e.getMessage(), e);
        }
    }

    /**
     * Calculates the lowercase hex-encoded checksum of the file at the given path.
     *
     * @param path file path to hash
     * @return lowercase hex-encoded digest string
     * @throws RuntimeException if an I/O error occurs
     */
    public String calculateChecksum(Path path) {
        Objects.requireNonNull(path, "path must not be null");
        try (InputStream in = Files.newInputStream(path)) {
            return calculateChecksum(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to calculate checksum for path " + path + ": " + e.getMessage(), e);
        }
    }

    /**
     * Resolves a {@link DigestAlgorithm} from its OCFL identifier or standard JCA name.
     *
     * @param identifier algorithm identifier (e.g. {@code "sha512"}, {@code "sha256"}, {@code "md5"})
     * @return matching {@link DigestAlgorithm}
     * @throws IllegalArgumentException if identifier is null, blank, or unsupported
     */
    @JsonCreator
    public static DigestAlgorithm fromIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Digest algorithm identifier must not be null or blank");
        }
        String normalized = identifier.trim().toLowerCase();
        for (DigestAlgorithm alg : values()) {
            if (alg.identifier.equalsIgnoreCase(normalized) || alg.standardAlgorithmName.equalsIgnoreCase(normalized)) {
                return alg;
            }
        }
        throw new IllegalArgumentException("Unsupported digest algorithm: " + identifier);
    }

    @Override
    public String toString() {
        return identifier;
    }
}
