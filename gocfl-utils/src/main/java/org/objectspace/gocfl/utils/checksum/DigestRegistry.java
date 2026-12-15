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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.Security;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Extensible registry and factory for cryptographic {@link MessageDigest} instances.
 */
public final class DigestRegistry {

    private static final Logger log = LoggerFactory.getLogger(DigestRegistry.class);
    private static final Map<String, Supplier<MessageDigest>> CUSTOM_REGISTRY = new ConcurrentHashMap<>();

    static {
        // Try to register BouncyCastle provider if present on classpath
        try {
            Class<?> bcProviderClass = Class.forName("org.bouncycastle.jce.provider.BouncyCastleProvider");
            Provider bcProvider = (Provider) bcProviderClass.getDeclaredConstructor().newInstance();
            if (Security.getProvider(bcProvider.getName()) == null) {
                Security.addProvider(bcProvider);
                log.debug("Registered BouncyCastleProvider for extended digest algorithms");
            }
        } catch (Throwable t) {
            log.trace("BouncyCastleProvider not loaded: {}", t.getMessage());
        }

        // Built-in special digests
        CUSTOM_REGISTRY.put("size", SizeDigest::new);
    }

    private DigestRegistry() {
    }

    /**
     * Registers a custom {@link MessageDigest} supplier for the specified algorithm identifier.
     *
     * @param identifier algorithm identifier name (e.g. "my-custom-hash")
     * @param supplier   factory supplier producing fresh MessageDigest instances
     */
    public static void register(String identifier, Supplier<MessageDigest> supplier) {
        Objects.requireNonNull(identifier, "identifier must not be null");
        Objects.requireNonNull(supplier, "supplier must not be null");
        CUSTOM_REGISTRY.put(identifier.trim().toLowerCase(Locale.ROOT), supplier);
    }

    /**
     * Checks if a digest algorithm is available and can be instantiated.
     *
     * @param algorithm algorithm to check
     * @return {@code true} if supported
     */
    public static boolean isAvailable(DigestAlgorithm algorithm) {
        if (algorithm == null) {
            return false;
        }
        return isAvailable(algorithm.getIdentifier());
    }

    /**
     * Checks if an algorithm identifier is available.
     *
     * @param name identifier or JCA name
     * @return {@code true} if supported
     */
    public static boolean isAvailable(String name) {
        try {
            getDigest(name);
            return true;
        } catch (NoSuchAlgorithmException e) {
            return false;
        }
    }

    /**
     * Creates and returns a fresh {@link MessageDigest} instance for the given {@link DigestAlgorithm}.
     *
     * @param algorithm requested algorithm
     * @return fresh MessageDigest instance
     * @throws NoSuchAlgorithmException if the algorithm is not supported by JCA or custom registry
     */
    public static MessageDigest getDigest(DigestAlgorithm algorithm) throws NoSuchAlgorithmException {
        Objects.requireNonNull(algorithm, "algorithm must not be null");
        return getDigest(algorithm.getIdentifier());
    }

    /**
     * Creates and returns a fresh {@link MessageDigest} instance for the specified algorithm name.
     *
     * @param name algorithm identifier or JCA name
     * @return fresh MessageDigest instance
     * @throws NoSuchAlgorithmException if the algorithm is unknown
     */
    public static MessageDigest getDigest(String name) throws NoSuchAlgorithmException {
        if (name == null || name.isBlank()) {
            throw new NoSuchAlgorithmException("Digest algorithm name must not be blank");
        }
        String clean = name.trim().toLowerCase(Locale.ROOT);

        // 1. Check custom registry
        Supplier<MessageDigest> customSupplier = CUSTOM_REGISTRY.get(clean);
        if (customSupplier != null) {
            return customSupplier.get();
        }

        // 2. Resolve via DigestAlgorithm enum
        var algOpt = DigestAlgorithm.from(clean);
        String jcaName = algOpt.map(DigestAlgorithm::getJcaStandardName).orElse(name);

        // 3. Fallback to JCA MessageDigest.getInstance()
        try {
            return MessageDigest.getInstance(jcaName);
        } catch (NoSuchAlgorithmException e) {
            // Try with original clean name
            try {
                return MessageDigest.getInstance(clean.toUpperCase(Locale.ROOT));
            } catch (NoSuchAlgorithmException ignored) {
            }
            throw new NoSuchAlgorithmException("Unsupported or unregistered digest algorithm: '" + name + "'", e);
        }
    }
}
