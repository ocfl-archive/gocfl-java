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
import org.objectspace.gocfl.ocfl.inventory.impl.v11.ManifestV11;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Contract for an OCFL manifest mapping content digests to physical storage paths.
 * <p>
 * The manifest block in {@code inventory.json} maps each unique cryptographic digest
 * to one or more physical file paths stored in the OCFL object content directories
 * (e.g. {@code "v1/content/document.pdf"}).
 *
 * @see <a href="https://ocfl.io/1.1/spec/#manifest-block">OCFL 1.1 Manifest Block</a>
 * @see State
 */
@JsonDeserialize(as = ManifestV11.class)
public interface Manifest extends Serializable {

    /**
     * Returns the underlying unmodifiable map of digest to physical file paths.
     *
     * @return map of digest string to list of physical paths
     */
    Map<String, List<String>> getMap();

    /**
     * Checks if this manifest contains no file mappings.
     *
     * @return {@code true} if empty, {@code false} otherwise
     */
    boolean isEmpty();

    /**
     * Returns the total count of distinct digests in this manifest.
     *
     * @return number of digest entries
     */
    int size();

    /**
     * Associates a physical storage path with a content digest.
     *
     * @param filename physical file path (e.g. {@code "v1/content/file.txt"})
     * @param digest lowercase hex content digest
     * @return {@code true} if the path was newly added, {@code false} if already present
     */
    boolean addFile(String filename, String digest);

    /**
     * Returns all physical paths associated with the given content digest.
     *
     * @param digest content digest
     * @return unmodifiable list of physical paths, or empty list if not found
     */
    List<String> getFiles(String digest);

    /**
     * Returns duplicate physical paths for the given digest (paths after the first entry).
     *
     * @param digest content digest
     * @return list of duplicate paths, or empty list
     */
    List<String> getDuplicates(String digest);

    /**
     * Returns a flat list of all physical file paths across all digests in this manifest.
     *
     * @return unmodifiable flat list of all physical file paths
     */
    List<String> getFilesFlat();

    /**
     * Finds the content digest for the given physical file path.
     *
     * @param filename physical file path
     * @return content digest string, or {@code null} if not found
     */
    String getDigest(String filename);

    /**
     * Checks if the given physical file path exists in this manifest.
     *
     * @param filename physical file path
     * @return {@code true} if present, {@code false} otherwise
     */
    boolean hasFile(String filename);

    /**
     * Checks if the given checksum digest exists in this manifest.
     *
     * @param digest content digest
     * @return {@code true} if present, {@code false} otherwise
     */
    default boolean hasChecksum(String digest) {
        return digest != null && getMap().containsKey(digest.trim().toLowerCase());
    }

    /**
     * Removes a physical file path from the manifest.
     *
     * @param filename physical file path to remove
     * @return {@code true} if removed, {@code false} otherwise
     */
    boolean deleteFile(String filename);

    /**
     * Removes an entire digest entry and all its associated physical paths.
     *
     * @param digest content digest to remove
     * @return {@code true} if removed, {@code false} otherwise
     */
    boolean deleteChecksum(String digest);

    /**
     * Replaces the contents of this manifest with a copy from another manifest.
     *
     * @param other source manifest
     */
    void copyFrom(Manifest other);

    /**
     * Validates structural constraints on manifest paths and digests (no leading/trailing slashes, no dot segments).
     *
     * @param status validation status collector
     */
    void validate(ValidationStatus status);

    /**
     * Validates structural constraints on manifest paths and digests, recording issues in the logger.
     *
     * @param logger OCFL logger
     */
    default void validate(OcflLogger logger) {
        if (logger != null) {
            validate(logger.getValidationStatus());
        }
    }

    /**
     * Validates the manifest against actual disk contents and referenced state digests.
     *
     * @param diskContent mapping of digest to physical paths found on disk
     * @param usedDigests set of digests referenced in version state blocks
     * @param status validation status collector
     */
    default void validate(Map<String, List<String>> diskContent, java.util.Set<String> usedDigests, ValidationStatus status) {
        validate(status);
        if (usedDigests != null && status != null) {
            for (String digest : getMap().keySet()) {
                if (!usedDigests.contains(digest.trim().toLowerCase())) {
                    status.add(org.objectspace.gocfl.ocfl.validation.ErrorCode.E107, "Manifest digest is not referenced in any version state: " + digest);
                }
            }
        }
        if (diskContent != null && status != null) {
            for (Map.Entry<String, List<String>> entry : getMap().entrySet()) {
                String digest = entry.getKey();
                List<String> files = entry.getValue();
                List<String> diskFiles = diskContent.get(digest);
                for (String file : files) {
                    if (diskFiles == null || !diskFiles.contains(file)) {
                        status.add(org.objectspace.gocfl.ocfl.validation.ErrorCode.E092, "Manifest file mismatch with disk content: " + file);
                    }
                }
            }
        }
    }

    /**
     * Validates the manifest against actual disk contents and referenced state digests, recording issues in the logger.
     *
     * @param diskContent mapping of digest to physical paths found on disk
     * @param usedDigests set of digests referenced in version state blocks
     * @param logger OCFL logger
     */
    default void validate(Map<String, List<String>> diskContent, java.util.Set<String> usedDigests, OcflLogger logger) {
        if (logger != null) {
            validate(diskContent, usedDigests, logger.getValidationStatus());
        }
    }

    /**
     * Creates a new empty default manifest.
     *
     * @return a new manifest
     */
    static Manifest create() {
        return new ManifestV11();
    }

    /**
     * Creates a manifest populated from an existing map.
     *
     * @param map map of digest to file paths
     * @return a new manifest
     */
    static Manifest of(Map<String, List<String>> map) {
        return new ManifestV11(map);
    }
}
