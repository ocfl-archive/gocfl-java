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
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionsV11;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serializable;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.Optional;

/**
 * Contract for the collection of version entries in an OCFL object history.
 * <p>
 * The versions block in {@code inventory.json} maps version numbers (e.g. {@code "v1"},
 * {@code "v2"}, or zero-padded {@code "v0001"}) to their respective {@link Version} snapshots.
 *
 * @see <a href="https://ocfl.io/1.1/spec/#versions-block">OCFL 1.1 Versions Block</a>
 * @see Version
 * @see VersionNumber
 */
@JsonDeserialize(as = VersionsV11.class)
public interface Versions extends Serializable {

    /**
     * Returns the version map keyed by raw version string (for JSON serialization).
     *
     * @return map of version string to {@link Version}
     */
    Map<String, Version> getJsonMap();

    /**
     * Returns the sorted navigable map of {@link VersionNumber} to {@link Version}.
     *
     * @return navigable map ordered chronologically from earliest to latest version
     */
    NavigableMap<VersionNumber, Version> getMap();

    /**
     * Checks if this version history is empty.
     *
     * @return {@code true} if empty, {@code false} otherwise
     */
    boolean isEmpty();

    /**
     * Returns the total count of versions in the history.
     *
     * @return number of versions
     */
    int size();

    /**
     * Retrieves the {@link Version} entry for the given version number.
     *
     * @param versionNumber version number
     * @return version entry, or {@code null} if not found
     */
    Version getVersion(VersionNumber versionNumber);

    /**
     * Stores or updates a version entry in the history.
     *
     * @param versionNumber version number
     * @param version version entry
     * @return this versions collection for method chaining
     */
    Versions setVersion(VersionNumber versionNumber, Version version);

    /**
     * Returns the latest (highest) version number in the history.
     *
     * @return latest version number, or {@code null} if empty
     */
    VersionNumber getLatestVersionNumber();

    /**
     * Returns the sorted set of all version numbers in this history.
     *
     * @return navigable set of version numbers
     */
    NavigableSet<VersionNumber> getVersionNumbers();

    /**
     * Appends a new version to the history, cloning the state from the previous head version.
     *
     * @param message commit or change description
     * @param userName author or committer name
     * @param userAddress author email or URI
     * @return the newly created version
     */
    Version newVersion(String message, String userName, String userAddress);

    /**
     * Appends a new version with default "Initial commit" message.
     *
     * @return the newly created version
     */
    default Version newVersion() {
        return newVersion("Initial commit", "", "");
    }

    /**
     * Checks if a specific version exists in the history.
     *
     * @param versionNumber version number
     * @return {@code true} if present
     */
    boolean hasVersion(VersionNumber versionNumber);

    /**
     * Checks if a logical file path exists in the latest version's state.
     *
     * @param stateFilename logical file path
     * @return {@code true} if present
     */
    boolean hasFile(String stateFilename);

    /**
     * Checks if a file exists in the latest version with the matching checksum.
     *
     * @param stateFilename logical file path
     * @param checksum expected content digest
     * @return {@code true} if present and digest matches
     */
    default boolean fileExists(String stateFilename, String checksum) {
        Optional<String> digest = findDigest(stateFilename);
        return digest.isPresent() && digest.get().equalsIgnoreCase(checksum.trim());
    }

    /**
     * Adds a file mapping to the latest version's state.
     *
     * @param stateFilename logical file path
     * @param digest content digest
     * @return {@code true} if added or modified
     */
    boolean addFile(String stateFilename, String digest);

    /**
     * Removes a file mapping from the latest version's state.
     *
     * @param stateFilename logical file path
     * @return {@code true} if removed
     */
    boolean deleteFile(String stateFilename);

    /**
     * Renames a file in the latest version's state.
     *
     * @param oldFilename current logical path
     * @param newFilename target logical path
     * @return {@code true} if renamed
     */
    boolean renameFile(String oldFilename, String newFilename);

    /**
     * Copies a file in the latest version's state.
     *
     * @param srcFilename source logical path
     * @param dstFilename destination logical path
     * @return {@code true} if copied
     */
    boolean copyFile(String srcFilename, String dstFilename);

    /**
     * Finds the content digest for a file in the latest version's state.
     *
     * @param stateFilename logical file path
     * @return optional digest string
     */
    Optional<String> findDigest(String stateFilename);

    /**
     * Obfuscates author metadata and commit messages across all versions.
     *
     * @param obfuscatable obfuscator
     */
    void obfuscate(Obfuscatable obfuscatable);

    /**
     * Validates the version history for continuous sequence, padding consistency, and state integrity.
     *
     * @param status validation status collector
     */
    void validate(ValidationStatus status);

    /**
     * Validates the version history and checks that all state digests are present in the manifest.
     *
     * @param status validation status collector
     * @param manifestDigests set of all manifest digests
     */
    default void validate(ValidationStatus status, java.util.Set<String> manifestDigests) {
        validate(status);
    }

    /**
     * Creates a new empty default versions collection.
     *
     * @return a new versions collection
     */
    static Versions create() {
        return new VersionsV11();
    }

    /**
     * Creates a versions collection populated from an existing map.
     *
     * @param map map of version string to version entry
     * @return a new versions collection
     */
    static Versions of(Map<String, Version> map) {
        return new VersionsV11(map);
    }
}
