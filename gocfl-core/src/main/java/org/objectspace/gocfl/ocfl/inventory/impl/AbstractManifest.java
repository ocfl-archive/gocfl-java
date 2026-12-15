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
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.util.*;

/**
 * Base implementation for OCFL manifest (digest -> physical paths).
 */
public abstract class AbstractManifest implements Manifest {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Internal map storing manifest entries (digest -> list of physical paths).
     */
    protected final Map<String, List<String>> manifestMap;

    /**
     * Constructs a new empty manifest.
     */
    protected AbstractManifest() {
        this.manifestMap = new LinkedHashMap<>();
    }

    /**
     * Constructs a manifest populated from an existing raw map.
     *
     * @param map map of digest to physical paths
     */
    protected AbstractManifest(Map<String, List<String>> map) {
        this.manifestMap = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((digest, paths) -> {
                if (digest != null && paths != null) {
                    List<String> list = new ArrayList<>();
                    for (String p : paths) {
                        if (p != null) {
                            list.add(normalizePath(p));
                        }
                    }
                    this.manifestMap.put(digest.trim().toLowerCase(), list);
                }
            });
        }
    }

    @Override
    @JsonValue
    public Map<String, List<String>> getMap() {
        return Collections.unmodifiableMap(manifestMap);
    }

    @Override
    public boolean isEmpty() {
        return manifestMap.isEmpty();
    }

    @Override
    public int size() {
        return manifestMap.size();
    }

    @Override
    public boolean addFile(String filename, String digest) {
        Objects.requireNonNull(filename, "filename must not be null");
        Objects.requireNonNull(digest, "digest must not be null");

        String normalizedPath = normalizePath(filename);
        String normalizedDigest = digest.trim().toLowerCase();

        List<String> files = manifestMap.computeIfAbsent(normalizedDigest, k -> new ArrayList<>());
        if (files.contains(normalizedPath)) {
            return false;
        }
        files.add(normalizedPath);
        return true;
    }

    @Override
    public List<String> getFiles(String digest) {
        if (digest == null) {
            return Collections.emptyList();
        }
        List<String> files = manifestMap.get(digest.trim().toLowerCase());
        return files != null ? Collections.unmodifiableList(files) : Collections.emptyList();
    }

    @Override
    public List<String> getDuplicates(String digest) {
        return getFiles(digest);
    }

    @Override
    public List<String> getFilesFlat() {
        List<String> result = new ArrayList<>();
        for (List<String> files : manifestMap.values()) {
            result.addAll(files);
        }
        return Collections.unmodifiableList(result);
    }

    @Override
    public String getDigest(String filename) {
        if (filename == null) {
            return null;
        }
        String normalizedPath = normalizePath(filename);
        for (Map.Entry<String, List<String>> entry : manifestMap.entrySet()) {
            if (entry.getValue().contains(normalizedPath)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public boolean hasFile(String filename) {
        return getDigest(filename) != null;
    }

    @Override
    public boolean deleteFile(String filename) {
        if (filename == null) {
            return false;
        }
        String normalizedPath = normalizePath(filename);
        boolean modified = false;

        Iterator<Map.Entry<String, List<String>>> it = manifestMap.entrySet().iterator();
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
    public boolean deleteChecksum(String digest) {
        if (digest == null) {
            return false;
        }
        return manifestMap.remove(digest.trim().toLowerCase()) != null;
    }

    @Override
    public void copyFrom(Manifest other) {
        manifestMap.clear();
        if (other != null) {
            other.getMap().forEach((digest, files) -> {
                if (digest != null && files != null) {
                    manifestMap.put(digest.trim().toLowerCase(), new ArrayList<>(files));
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
        for (Map.Entry<String, List<String>> entry : manifestMap.entrySet()) {
            String digest = entry.getKey();
            List<String> files = entry.getValue();

            if (digest == null || digest.isBlank()) {
                status.add(ErrorCode.E025, "Manifest contains empty digest key");
            }

            if (files == null || files.isEmpty()) {
                status.add(ErrorCode.E021, "Manifest digest has no associated file paths: " + digest);
                continue;
            }

            Set<String> filesInDigest = new HashSet<>();
            for (String file : files) {
                if (file == null || file.isBlank()) {
                    status.add(ErrorCode.E021, "Manifest contains blank file path for digest: " + digest);
                    continue;
                }
                if (!filesInDigest.add(file)) {
                    status.add(ErrorCode.E096, "Duplicate path within digest in manifest: " + file);
                }
                if (!allFiles.add(file)) {
                    status.add(ErrorCode.E096, "Path appears under multiple digests in manifest: " + file);
                }
                validateFilePathFormat(file, status);
            }
        }
    }

    private void validateFilePathFormat(String path, ValidationStatus status) {
        if (path.startsWith("/") || path.endsWith("/")) {
            status.add(ErrorCode.E053, "Manifest file path must not start or end with '/': " + path);
        }
        String[] segments = path.split("/");
        for (String segment : segments) {
            if (segment.isEmpty()) {
                status.add(ErrorCode.E053, "Manifest file path contains empty directory segment: " + path);
            } else if (segment.equals(".") || segment.equals("..")) {
                status.add(ErrorCode.E052, "Manifest file path contains '.' or '..' segment: " + path);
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
        if (!(o instanceof Manifest other)) return false;
        return Objects.equals(manifestMap, other.getMap());
    }

    @Override
    public int hashCode() {
        return Objects.hash(manifestMap);
    }

    @Override
    public String toString() {
        return "Manifest" + manifestMap;
    }
}
