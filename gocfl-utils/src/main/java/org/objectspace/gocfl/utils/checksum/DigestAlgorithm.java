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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Standard supported cryptographic and structural digest algorithm identifiers.
 */
public enum DigestAlgorithm {

    MD5("md5", "MD5"),
    SHA1("sha1", "SHA-1"),
    SHA224("sha224", "SHA-224"),
    SHA256("sha256", "SHA-256"),
    SHA384("sha384", "SHA-384"),
    SHA512("sha512", "SHA-512"),
    SHA512_224("sha512-224", "SHA-512/224"),
    SHA512_256("sha512-256", "SHA-512/256"),
    SHA3_224("sha3-224", "SHA3-224"),
    SHA3_256("sha3-256", "SHA3-256"),
    SHA3_384("sha3-384", "SHA3-384"),
    SHA3_512("sha3-512", "SHA3-512"),
    SHAKE128("shake128", "SHAKE128"),
    SHAKE256("shake256", "SHAKE256"),
    BLAKE2B_160("blake2b-160", "BLAKE2B-160"),
    BLAKE2B_256("blake2b-256", "BLAKE2B-256"),
    BLAKE2B_384("blake2b-384", "BLAKE2B-384"),
    BLAKE2B_512("blake2b-512", "BLAKE2B-512"),
    BLAKE2S_256("blake2s-256", "BLAKE2S-256"),
    SIZE("size", "SIZE");

    private final String identifier;
    private final String jcaStandardName;

    private static final Map<String, DigestAlgorithm> LOOKUP = new ConcurrentHashMap<>();

    static {
        for (DigestAlgorithm alg : values()) {
            LOOKUP.put(alg.identifier.toLowerCase(Locale.ROOT), alg);
            LOOKUP.put(alg.name().toLowerCase(Locale.ROOT), alg);
            LOOKUP.put(alg.jcaStandardName.toLowerCase(Locale.ROOT).replace("-", "").replace("/", ""), alg);
            LOOKUP.put(alg.jcaStandardName.toLowerCase(Locale.ROOT), alg);
        }
    }

    DigestAlgorithm(String identifier, String jcaStandardName) {
        this.identifier = identifier;
        this.jcaStandardName = jcaStandardName;
    }

    /**
     * Returns the canonical lowercase string identifier (e.g. {@code "sha512"}, {@code "blake2b-512"}).
     *
     * @return lowercase algorithm identifier
     */
    public String getIdentifier() {
        return identifier;
    }

    /**
     * Returns the standard Java Cryptography Architecture (JCA) algorithm name.
     *
     * @return JCA algorithm name
     */
    public String getJcaStandardName() {
        return jcaStandardName;
    }

    @Override
    public String toString() {
        return identifier;
    }

    /**
     * Resolves a {@link DigestAlgorithm} from a case-insensitive string identifier.
     *
     * @param name algorithm name or identifier
     * @return optional containing the matched DigestAlgorithm, or empty if not recognized
     */
    public static Optional<DigestAlgorithm> from(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String clean = name.trim().toLowerCase(Locale.ROOT);
        DigestAlgorithm alg = LOOKUP.get(clean);
        if (alg != null) {
            return Optional.of(alg);
        }
        String normalized = clean.replace("-", "").replace("_", "").replace("/", "");
        return Optional.ofNullable(LOOKUP.get(normalized));
    }

    /**
     * Checks if the given name corresponds to a known {@link DigestAlgorithm}.
     *
     * @param name algorithm name
     * @return {@code true} if valid
     */
    public static boolean isValid(String name) {
        return from(name).isPresent();
    }

    /**
     * Returns an unmodifiable list of all standard algorithms.
     *
     * @return list of algorithms
     */
    public static List<DigestAlgorithm> all() {
        return Arrays.asList(values());
    }
}
