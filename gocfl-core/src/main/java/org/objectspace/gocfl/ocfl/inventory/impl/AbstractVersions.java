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
package org.objectspace.gocfl.ocfl.inventory.impl;

import com.fasterxml.jackson.annotation.JsonValue;
import org.objectspace.gocfl.ocfl.inventory.Obfuscatable;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.util.*;

/**
 * Base implementation for OCFL version history collection.
 */
public abstract class AbstractVersions implements Versions {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Internal navigable map of {@link VersionNumber} to {@link Version} ordered chronologically.
     */
    protected final NavigableMap<VersionNumber, Version> versionMap;

    /**
     * Constructs a new empty version history.
     */
    protected AbstractVersions() {
        this.versionMap = new TreeMap<>();
    }

    /**
     * Constructs a version history populated from a map of version string to version entry.
     *
     * @param map map of version string to version
     */
    protected AbstractVersions(Map<String, Version> map) {
        this.versionMap = new TreeMap<>();
        if (map != null) {
            map.forEach((verStr, ver) -> {
                if (verStr != null && ver != null) {
                    VersionNumber vn = VersionNumber.from(verStr);
                    ver.setVersionNumber(vn);
                    this.versionMap.put(vn, ver);
                }
            });
        }
    }

    @Override
    @JsonValue
    public Map<String, Version> getJsonMap() {
        Map<String, Version> result = new LinkedHashMap<>();
        versionMap.forEach((vn, ver) -> result.put(vn.text(), ver));
        return Collections.unmodifiableMap(result);
    }

    @Override
    public NavigableMap<VersionNumber, Version> getMap() {
        return Collections.unmodifiableNavigableMap(versionMap);
    }

    @Override
    public boolean isEmpty() {
        return versionMap.isEmpty();
    }

    @Override
    public int size() {
        return versionMap.size();
    }

    @Override
    public Version getVersion(VersionNumber versionNumber) {
        if (versionNumber == null) {
            return null;
        }
        return versionMap.get(versionNumber);
    }

    @Override
    public Versions setVersion(VersionNumber versionNumber, Version version) {
        Objects.requireNonNull(versionNumber, "versionNumber must not be null");
        Objects.requireNonNull(version, "version must not be null");
        version.setVersionNumber(versionNumber);
        versionMap.put(versionNumber, version);
        return this;
    }

    @Override
    public VersionNumber getLatestVersionNumber() {
        if (versionMap.isEmpty()) {
            return VersionNumber.V1;
        }
        return versionMap.lastKey();
    }

    @Override
    public NavigableSet<VersionNumber> getVersionNumbers() {
        return Collections.unmodifiableNavigableSet(versionMap.navigableKeySet());
    }

    @Override
    public Version newVersion(String message, String userName, String userAddress) {
        VersionNumber nextVn;
        Version prevVersion = null;

        if (versionMap.isEmpty()) {
            nextVn = VersionNumber.V1;
        } else {
            VersionNumber latest = versionMap.lastKey();
            nextVn = latest.next();
            prevVersion = versionMap.get(latest);
        }

        Version newVer = new VersionV11(nextVn);
        if (message != null) {
            newVer.setMessage(message);
        }
        if (userName != null || userAddress != null) {
            newVer.withUser(userName != null ? userName : "", userAddress != null ? userAddress : "");
        }
        if (prevVersion != null && prevVersion.getState() != null) {
            newVer.getState().copyFrom(prevVersion.getState());
        }

        versionMap.put(nextVn, newVer);
        return newVer;
    }

    @Override
    public boolean hasVersion(VersionNumber versionNumber) {
        return versionNumber != null && versionMap.containsKey(versionNumber);
    }

    @Override
    public boolean hasFile(String stateFilename) {
        if (versionMap.isEmpty() || stateFilename == null) {
            return false;
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest != null && latest.hasFile(stateFilename);
    }

    @Override
    public boolean addFile(String stateFilename, String digest) {
        if (versionMap.isEmpty()) {
            newVersion("Initial commit", "", "");
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest.addFile(stateFilename, digest);
    }

    @Override
    public boolean deleteFile(String stateFilename) {
        if (versionMap.isEmpty()) {
            return false;
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest.deleteFile(stateFilename);
    }

    @Override
    public boolean renameFile(String oldFilename, String newFilename) {
        if (versionMap.isEmpty()) {
            return false;
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest.renameFile(oldFilename, newFilename);
    }

    @Override
    public boolean copyFile(String srcFilename, String dstFilename) {
        if (versionMap.isEmpty()) {
            return false;
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest.copyFile(srcFilename, dstFilename);
    }

    @Override
    public Optional<String> findDigest(String stateFilename) {
        if (versionMap.isEmpty()) {
            return Optional.empty();
        }
        Version latest = versionMap.lastEntry().getValue();
        return latest != null ? latest.findDigest(stateFilename) : Optional.empty();
    }

    @Override
    public void obfuscate(Obfuscatable obfuscatable) {
        if (obfuscatable == null) {
            return;
        }
        for (Version v : versionMap.values()) {
            v.obfuscate(obfuscatable);
        }
    }

    @Override
    public void validate(ValidationStatus status) {
        if (status == null) {
            return;
        }
        if (versionMap.isEmpty()) {
            status.add(ErrorCode.E008, "Inventory must contain at least version 'v1'");
            return;
        }

        // Validate first version is v1 (or padded equivalent)
        VersionNumber first = versionMap.firstKey();
        if (first.number() != 1) {
            status.add(ErrorCode.E009, "First version in inventory must be version 1, but found: " + first.text());
        }

        int padding = first.paddingLength();
        long expectedNumber = 1;

        for (Map.Entry<VersionNumber, Version> entry : versionMap.entrySet()) {
            VersionNumber vn = entry.getKey();
            Version v = entry.getValue();

            // Sequence check
            if (vn.number() != expectedNumber) {
                status.add(ErrorCode.E010, "Version sequence gap: expected version " + expectedNumber + ", but found: " + vn.text());
            }

            // Consistent padding check
            if (vn.paddingLength() != padding) {
                status.add(ErrorCode.E011, "Inconsistent version padding in versions block: expected padding " + padding + ", found " + vn.paddingLength() + " for " + vn.text());
            }

            v.validate(vn, status);
            expectedNumber++;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Versions other)) return false;
        return Objects.equals(versionMap, other.getMap());
    }

    @Override
    public int hashCode() {
        return Objects.hash(versionMap);
    }

    @Override
    public String toString() {
        return "Versions" + versionMap.keySet();
    }
}
