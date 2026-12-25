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
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.util.*;

/**
 * Base implementation for OCFL logical state mappings (digest -> logical paths).
 */
public abstract class AbstractState implements State {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Internal map storing state entries (digest -> list of logical paths).
     */
    protected final Map<String, List<String>> stateMap;

    /**
     * Constructs a new empty state snapshot.
     */
    protected AbstractState() {
        this.stateMap = new LinkedHashMap<>();
    }

    /**
     * Constructs a state snapshot populated from an existing raw map.
     *
     * @param map map of digest to logical paths
     */
    protected AbstractState(Map<String, List<String>> map) {
        this.stateMap = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((digest, paths) -> {
                if (digest != null && paths != null) {
                    List<String> list = new ArrayList<>();
                    for (String p : paths) {
                        if (p != null) {
                            list.add(normalizePath(p));
                        }
                    }
                    this.stateMap.put(digest.trim().toLowerCase(), list);
                }
            });
        }
    }

    @Override
    @JsonValue
    public Map<String, List<String>> getMap() {
        return Collections.unmodifiableMap(stateMap);
    }

    @Override
    public boolean isEmpty() {
        return stateMap.isEmpty();
    }

    @Override
    public int size() {
        return stateMap.size();
    }

    @Override
    public boolean addFile(String stateFilename, String digest) {
        Objects.requireNonNull(stateFilename, "stateFilename must not be null");
        Objects.requireNonNull(digest, "digest must not be null");

        String normalizedPath = normalizePath(stateFilename);
        String normalizedDigest = digest.trim().toLowerCase();

        List<String> existingPaths = stateMap.get(normalizedDigest);
        if (existingPaths != null && existingPaths.contains(normalizedPath)) {
            return false;
        }

        // Remove from other digests if it was updated
        deleteFile(normalizedPath);

        stateMap.computeIfAbsent(normalizedDigest, k -> new ArrayList<>()).add(normalizedPath);
        return true;
    }

    @Override
    public boolean deleteFile(String stateFilename) {
        if (stateFilename == null) {
            return false;
        }
        String normalizedPath = normalizePath(stateFilename);
        boolean modified = false;

        Iterator<Map.Entry<String, List<String>>> it = stateMap.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, List<String>> entry = it.next();
            List<String> paths = entry.getValue();
            if (paths.remove(normalizedPath)) {
                modified = true;
            }
            if (paths.isEmpty()) {
                it.remove();
            }
        }
        return modified;
    }

    @Override
    public boolean renameFile(String oldFilename, String newFilename) {
        if (oldFilename == null || newFilename == null) {
            return false;
        }
        String oldNormalized = normalizePath(oldFilename);
        String newNormalized = normalizePath(newFilename);

        if (oldNormalized.equals(newNormalized)) {
            return false;
        }

        String digest = getDigest(oldNormalized);
        if (digest == null) {
            return false;
        }

        deleteFile(oldNormalized);
        deleteFile(newNormalized);

        stateMap.computeIfAbsent(digest, k -> new ArrayList<>()).add(newNormalized);
        return true;
    }

    @Override
    public boolean copyFile(String srcFilename, String dstFilename) {
        if (srcFilename == null || dstFilename == null) {
            return false;
        }
        String srcNormalized = normalizePath(srcFilename);
        String dstNormalized = normalizePath(dstFilename);

        String digest = getDigest(srcNormalized);
        if (digest == null) {
            return false;
        }

        deleteFile(dstNormalized);
        stateMap.computeIfAbsent(digest, k -> new ArrayList<>()).add(dstNormalized);
        return true;
    }

    @Override
    public boolean hasFile(String stateFilename) {
        return getDigest(stateFilename) != null;
    }

    @Override
    public String getDigest(String stateFilename) {
        if (stateFilename == null) {
            return null;
        }
        String normalizedPath = normalizePath(stateFilename);
        for (Map.Entry<String, List<String>> entry : stateMap.entrySet()) {
            if (entry.getValue().contains(normalizedPath)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public List<String> getFiles(String digest) {
        if (digest == null) {
            return Collections.emptyList();
        }
        List<String> files = stateMap.get(digest.trim().toLowerCase());
        return files != null ? Collections.unmodifiableList(files) : Collections.emptyList();
    }

    @Override
    public List<String> getDuplicates(String digest) {
        return getFiles(digest);
    }

    @Override
    public List<String> getFilesFlat() {
        List<String> result = new ArrayList<>();
        for (List<String> files : stateMap.values()) {
            result.addAll(files);
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public void copyFrom(State other) {
        stateMap.clear();
        if (other != null) {
            other.getMap().forEach((digest, files) -> {
                if (digest != null && files != null) {
                    stateMap.put(digest.trim().toLowerCase(), new ArrayList<>(files));
                }
            });
        }
    }

    @Override
    public void validate(ValidationStatus status) {
        if (status == null) {
            return;
        }
        Set<String> allFiles = new HashSet<>();
        for (Map.Entry<String, List<String>> entry : stateMap.entrySet()) {
            String digest = entry.getKey();
            List<String> files = entry.getValue();

            if (digest == null || digest.isBlank()) {
                status.add(ErrorCode.E025, "State contains empty digest key");
            }

            if (files == null || files.isEmpty()) {
                status.add(ErrorCode.E024, "State digest has no associated file paths: " + digest);
                continue;
            }

            Set<String> filesInDigest = new HashSet<>();
            for (String file : files) {
                if (file == null || file.isBlank()) {
                    status.add(ErrorCode.E024, "State contains blank file path for digest: " + digest);
                    continue;
                }
                if (!filesInDigest.add(file)) {
                    status.add(ErrorCode.E095, "Duplicate path within digest in state: " + file);
                }
                if (!allFiles.add(file)) {
                    status.add(ErrorCode.E095, "Path appears under multiple digests in state: " + file);
                }
                validateFilePathFormat(file, status);
            }
        }

        // Check for conflicting logical paths (e.g. "sub-path" and "sub-path/file.txt") (E095)
        Set<String> directoryPrefixes = new HashSet<>();
        for (String file : allFiles) {
            int idx = file.lastIndexOf('/');
            while (idx > 0) {
                String prefix = file.substring(0, idx);
                directoryPrefixes.add(prefix);
                idx = prefix.lastIndexOf('/');
            }
        }
        for (String file : allFiles) {
            if (directoryPrefixes.contains(file)) {
                status.add(ErrorCode.E095, "Conflicting logical path (both file and directory prefix): " + file);
            }
        }
    }

    private void validateFilePathFormat(String path, ValidationStatus status) {
        if (path.startsWith("/") || path.endsWith("/")) {
            status.add(ErrorCode.E100, "State file path must not start with '/': " + path);
            status.add(ErrorCode.E053, "State file path must not start with '/': " + path);
        }
        String[] segments = path.split("/");
        for (String segment : segments) {
            if (segment.isEmpty()) {
                status.add(ErrorCode.E053, "State file path contains empty directory segment: " + path);
            } else if (segment.equals(".") || segment.equals("..")) {
                status.add(ErrorCode.E101, "State file path contains '.' or '..' segment: " + path);
                status.add(ErrorCode.E052, "State file path contains '.' or '..' segment: " + path);
            }
        }
    }

    protected static String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        return path.replace('\\', '/').trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof State other)) return false;
        return Objects.equals(stateMap, other.getMap());
    }

    @Override
    public int hashCode() {
        return Objects.hash(stateMap);
    }

    @Override
    public String toString() {
        return "State" + stateMap;
    }
}
