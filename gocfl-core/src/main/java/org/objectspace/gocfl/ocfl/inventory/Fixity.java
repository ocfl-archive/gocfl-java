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

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.FixityV11;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Contract for optional additional fixity information in an OCFL object.
 * <p>
 * The fixity block in {@code inventory.json} provides auxiliary cryptographic checksums
 * (e.g. SHA-1, MD5, or BLAKE2b-512) for physical content files listed in the manifest,
 * allowing validation of bit preservation across legacy or secondary hashing algorithms.
 *
 * @see <a href="https://ocfl.io/1.1/spec/#fixity-block">OCFL 1.1 Fixity Block</a>
 * @see DigestAlgorithm
 * @see Manifest
 */
@JsonDeserialize(as = FixityV11.class)
public interface Fixity extends Serializable {

    /**
     * Returns the fixity map formatted for JSON serialization (algorithm string -> digest -> physical paths).
     *
     * @return map of algorithm identifier to digest-path map
     */
    Map<String, Map<String, List<String>>> getJsonMap();

    /**
     * Returns the typed fixity map ({@link DigestAlgorithm} -> digest -> physical paths).
     *
     * @return map of digest algorithm to digest-path map
     */
    Map<DigestAlgorithm, Map<String, List<String>>> getMap();

    /**
     * Checks if this fixity block contains no auxiliary checksums.
     *
     * @return {@code true} if empty, {@code false} otherwise
     */
    boolean isEmpty();

    /**
     * Adds multiple auxiliary algorithm checksums for a physical file.
     *
     * @param manifestFilename physical storage path
     * @param digests map of algorithm to digest string
     * @return {@code true} if added or modified
     */
    boolean addFile(String manifestFilename, Map<DigestAlgorithm, String> digests);

    /**
     * Adds a single auxiliary checksum for a physical file.
     *
     * @param manifestFilename physical storage path
     * @param algorithm digest algorithm
     * @param digest checksum string
     * @return {@code true} if added or modified
     */
    boolean addFile(String manifestFilename, DigestAlgorithm algorithm, String digest);

    /**
     * Returns all auxiliary digests available for a physical storage path.
     *
     * @param manifestFilename physical storage path
     * @return map of algorithm to digest
     */
    Map<DigestAlgorithm, String> getDigests(String manifestFilename);

    /**
     * Returns the auxiliary checksum for a physical file under a specific algorithm.
     *
     * @param algorithm digest algorithm
     * @param manifestFilename physical storage path
     * @return checksum string, or {@code null} if not found
     */
    String getDigest(DigestAlgorithm algorithm, String manifestFilename);

    /**
     * Returns all physical paths associated with an auxiliary algorithm and digest.
     *
     * @param algorithm digest algorithm
     * @param digest checksum string
     * @return unmodifiable list of physical paths
     */
    List<String> getFiles(DigestAlgorithm algorithm, String digest);

    /**
     * Removes all auxiliary fixity entries for a physical storage path.
     *
     * @param manifestFilename physical storage path to remove
     * @return {@code true} if removed
     */
    boolean deleteFile(String manifestFilename);

    /**
     * Removes an auxiliary checksum entry for a given algorithm.
     *
     * @param algorithm digest algorithm
     * @param digest checksum to remove
     * @return {@code true} if removed
     */
    boolean deleteChecksum(DigestAlgorithm algorithm, String digest);

    /**
     * Returns the set of all digest algorithms present in this fixity block.
     *
     * @return set of algorithms
     */
    default java.util.Set<DigestAlgorithm> getAlgorithms() {
        return getMap().keySet();
    }

    /**
     * Adds an algorithm to this fixity block so that subsequent operations know it is configured.
     *
     * @param algorithm digest algorithm to register
     */
    default void addAlgorithm(DigestAlgorithm algorithm) {
    }

    /**
     * Replaces the contents of this fixity block with a copy from another fixity block.
     *
     * @param other source fixity block
     */
    void copyFrom(Fixity other);

    /**
     * Validates fixity block paths and digest entries against OCFL rules.
     *
     * @param status validation status collector
     */
    void validate(ValidationStatus status);

    /**
     * Validates that all files in this fixity block exist in the manifest.
     *
     * @param manifest object manifest
     * @param diskContent disk content map
     * @param status validation status collector
     */
    default void validate(Manifest manifest, Map<DigestAlgorithm, Map<String, List<String>>> diskContent, ValidationStatus status) {
        validate(status);
        if (manifest != null && status != null) {
            for (Map<String, List<String>> dMap : getMap().values()) {
                for (List<String> files : dMap.values()) {
                    for (String file : files) {
                        if (!manifest.hasFile(file)) {
                            status.add(org.objectspace.gocfl.ocfl.validation.ErrorCode.E026, "Fixity references file not present in manifest: " + file);
                        }
                    }
                }
            }
        }
    }

    /**
     * Creates a new empty default fixity block.
     *
     * @return a new fixity block
     */
    static Fixity create() {
        return new FixityV11();
    }

    /**
     * Creates a new empty fixity block for the given OCFL specification version.
     *
     * @param version target OCFL version
     * @return a new fixity block
     */
    static Fixity create(org.objectspace.gocfl.ocfl.version.OcflVersion version) {
        return InventoryFactory.forVersion(version).newFixity();
    }

    /**
     * Creates a fixity block populated from an existing raw map.
     *
     * @param map map of algorithm string to digest-path map
     * @return a new fixity block
     */
    static Fixity of(Map<String, Map<String, List<String>>> map) {
        return new FixityV11(map);
    }
}
