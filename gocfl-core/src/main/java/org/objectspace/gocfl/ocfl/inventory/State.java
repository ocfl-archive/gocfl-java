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
import org.objectspace.gocfl.ocfl.inventory.impl.v11.StateV11;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Contract for the logical state of files in an OCFL object version.
 * <p>
 * An OCFL version state block maps each cryptographic digest to one or more logical file
 * paths representing the virtual directory snapshot of the object at that version
 * (e.g. {@code "data/report.txt"}).
 *
 * @see <a href="https://ocfl.io/1.1/spec/#version-state">OCFL 1.1 Version State Block</a>
 * @see Manifest
 * @see Version
 */
@JsonDeserialize(as = StateV11.class)
public interface State extends Serializable {

    /**
     * Returns the underlying unmodifiable map of digest to logical file paths.
     *
     * @return map of digest string to list of logical paths
     */
    Map<String, List<String>> getMap();

    /**
     * Checks if this state contains no logical file mappings (empty version).
     *
     * @return {@code true} if empty, {@code false} otherwise
     */
    boolean isEmpty();

    /**
     * Returns the count of distinct digests in this state.
     *
     * @return number of digest entries
     */
    int size();

    /**
     * Associates a logical file path with a content digest in this version state.
     *
     * @param stateFilename logical file path (e.g. {@code "subfolder/image.png"})
     * @param digest lowercase hex content digest
     * @return {@code true} if newly added or modified, {@code false} if already mapped
     */
    boolean addFile(String stateFilename, String digest);

    /**
     * Removes a logical file path from this version state.
     *
     * @param stateFilename logical file path to remove
     * @return {@code true} if found and removed, {@code false} otherwise
     */
    boolean deleteFile(String stateFilename);

    /**
     * Renames or moves a logical file path within this state without altering its digest.
     *
     * @param oldFilename current logical path
     * @param newFilename target logical path
     * @return {@code true} if renamed, {@code false} if not found
     */
    boolean renameFile(String oldFilename, String newFilename);

    /**
     * Copies a logical file to a new path in this state, creating an alias pointing to the same digest.
     *
     * @param srcFilename source logical path
     * @param dstFilename destination logical path
     * @return {@code true} if copied, {@code false} if source not found
     */
    boolean copyFile(String srcFilename, String dstFilename);

    /**
     * Checks if a logical file path exists in this state.
     *
     * @param stateFilename logical file path
     * @return {@code true} if present, {@code false} otherwise
     */
    boolean hasFile(String stateFilename);

    /**
     * Returns the content digest for the specified logical file path.
     *
     * @param stateFilename logical file path
     * @return content digest string, or {@code null} if not found
     */
    String getDigest(String stateFilename);

    /**
     * Returns all logical paths mapped to the specified content digest.
     *
     * @param digest content digest
     * @return unmodifiable list of logical file paths
     */
    List<String> getFiles(String digest);

    /**
     * Returns duplicate logical file paths for the given digest (all paths after the first).
     *
     * @param digest content digest
     * @return list of duplicate logical paths
     */
    List<String> getDuplicates(String digest);

    /**
     * Returns a flat list of all logical file paths in this state snapshot.
     *
     * @return unmodifiable flat list of all logical file paths
     */
    List<String> getFilesFlat();

    /**
     * Replaces the contents of this state with a copy from another state.
     *
     * @param other source state
     */
    void copyFrom(State other);

    /**
     * Validates structural constraints on logical paths (no leading/trailing slashes, no dot segments).
     *
     * @param status validation status collector
     */
    void validate(ValidationStatus status);

    /**
     * Validates structural constraints on logical paths, recording issues in the logger.
     *
     * @param logger OCFL logger
     */
    default void validate(OcflLogger logger) {
        if (logger != null) {
            validate(logger.getValidationStatus());
        }
    }

    /**
     * Validates that all digests referenced in this state are present in the object manifest.
     *
     * @param version version number of this state
     * @param manifestDigests set of all digests in the object manifest
     * @param status validation status collector
     */
    default void validate(VersionNumber version, java.util.Set<String> manifestDigests, ValidationStatus status) {
        validate(status);
        if (manifestDigests != null && status != null) {
            String verStr = version != null ? version.text() : "unknown";
            for (String digest : getMap().keySet()) {
                if (!manifestDigests.contains(digest.trim().toLowerCase())) {
                    status.add(org.objectspace.gocfl.ocfl.validation.ErrorCode.E050, "State digest '" + digest + "' in version " + verStr + " not found in manifest");
                }
            }
        }
    }

    /**
     * Validates that all digests referenced in this state are present in the object manifest, recording issues in the logger.
     *
     * @param version version number of this state
     * @param manifestDigests set of all digests in the object manifest
     * @param logger OCFL logger
     */
    default void validate(VersionNumber version, java.util.Set<String> manifestDigests, OcflLogger logger) {
        if (logger != null) {
            validate(version, manifestDigests, logger.getValidationStatus());
        }
    }

    /**
     * Synchronizes this state against a list of existing files under a given path prefix,
     * removing any files in this state that no longer exist on disk.
     *
     * @param existingFiles list of files currently existing on disk
     * @param prefix directory prefix filter
     * @return {@code true} if one or more files were deleted from state
     */
    default boolean echoDelete(List<String> existingFiles, String prefix) {
        if (prefix == null) prefix = "";
        String normPrefix = prefix.replace('\\', '/').trim();
        List<String> toDelete = new java.util.ArrayList<>();
        for (String file : getFilesFlat()) {
            if (file.startsWith(normPrefix) && (existingFiles == null || !existingFiles.contains(file))) {
                toDelete.add(file);
            }
        }
        boolean modified = false;
        for (String file : toDelete) {
            if (deleteFile(file)) {
                modified = true;
            }
        }
        return modified;
    }

    /**
     * Creates a new empty default state.
     *
     * @return a new state
     */
    static State create() {
        return new StateV11();
    }

    /**
     * Creates a state populated from an existing map.
     *
     * @param map map of digest to logical paths
     * @return a new state
     */
    static State of(Map<String, List<String>> map) {
        return new StateV11(map);
    }
}
