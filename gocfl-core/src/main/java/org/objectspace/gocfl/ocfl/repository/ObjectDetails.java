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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * High-level descriptor providing an overview of an OCFL object's structure and history.
 *
 * @param objectId        the unique OCFL object identifier
 * @param ocflVersion     the specification version conforming to the object declaration
 * @param headVersion     the current HEAD version number (e.g. v1, v2)
 * @param digestAlgorithm default digest algorithm used for the manifest
 * @param versions        chronological list of versions in this object
 * @param files           map of logical paths to their digest values in the HEAD state
 */
public record ObjectDetails(
        String objectId,
        OcflVersion ocflVersion,
        VersionNumber headVersion,
        DigestAlgorithm digestAlgorithm,
        List<VersionDetail> versions,
        Map<String, String> files
) {

    public ObjectDetails {
        versions = versions != null ? List.copyOf(versions) : Collections.emptyList();
        files = files != null ? Map.copyOf(files) : Collections.emptyMap();
    }

    /**
     * Detail item for an individual version of an OCFL object.
     *
     * @param versionNumber version number
     * @param created       creation timestamp
     * @param message       commit message
     * @param userName      user name
     * @param userAddress   user address
     */
    public record VersionDetail(
            VersionNumber versionNumber,
            OffsetDateTime created,
            String message,
            String userName,
            String userAddress
    ) {}

    /**
     * Returns whether a file exists at the given logical path in the HEAD version.
     *
     * @param logicalPath logical file path
     * @return true if the file is present
     */
    public boolean hasFile(String logicalPath) {
        return files.containsKey(logicalPath);
    }

    /**
     * Returns the digest of a file in the HEAD version.
     *
     * @param logicalPath logical file path
     * @return digest string, or null if file not present
     */
    public String getDigest(String logicalPath) {
        return files.get(logicalPath);
    }

    /**
     * Finds the digest of a file in the HEAD version as an {@link Optional}.
     *
     * @param logicalPath logical file path
     * @return optional containing the digest string, or empty if file not present
     */
    public Optional<String> findDigest(String logicalPath) {
        return Optional.ofNullable(files.get(logicalPath));
    }

    /**
     * Finds the version detail for a given version number.
     *
     * @param versionNumber target version number
     * @return optional containing the version detail if present
     */
    public Optional<VersionDetail> findVersion(VersionNumber versionNumber) {
        if (versionNumber == null) {
            return latestVersion();
        }
        return versions.stream()
                .filter(v -> v.versionNumber().equals(versionNumber))
                .findFirst();
    }

    /**
     * Returns the latest (HEAD) version detail using Java 21 Sequenced Collections.
     *
     * @return optional containing the latest version detail, or empty if no versions exist
     */
    public Optional<VersionDetail> latestVersion() {
        return versions.isEmpty() ? Optional.empty() : Optional.of(versions.getLast());
    }

    /**
     * Returns the initial (first / v1) version detail using Java 21 Sequenced Collections.
     *
     * @return optional containing the initial version detail, or empty if no versions exist
     */
    public Optional<VersionDetail> initialVersion() {
        return versions.isEmpty() ? Optional.empty() : Optional.of(versions.getFirst());
    }

    /**
     * Returns the total count of versions committed to this object.
     *
     * @return number of versions
     */
    public int getVersionCount() {
        return versions.size();
    }

    /**
     * Returns the total number of files in the object's HEAD state.
     *
     * @return file count
     */
    public int getFileCount() {
        return files.size();
    }
}
