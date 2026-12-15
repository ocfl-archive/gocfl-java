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
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.Serial;
import java.util.*;

/**
 * Base implementation for OCFL Fixity block (algorithm -> digest -> physical paths).
 */
public abstract class AbstractFixity implements Fixity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Internal map storing fixity entries by {@link DigestAlgorithm} and digest string to file paths.
     */
    protected final Map<DigestAlgorithm, Map<String, List<String>>> fixityMap;

    /**
     * Constructs a new empty fixity block.
     */
    protected AbstractFixity() {
        this.fixityMap = new LinkedHashMap<>();
    }

    /**
     * Constructs a fixity block populated from a raw map of algorithm string to digest-path map.
     *
     * @param map raw fixity map
     */
    protected AbstractFixity(Map<String, Map<String, List<String>>> map) {
        this.fixityMap = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((algStr, digestMap) -> {
                if (algStr != null && digestMap != null) {
                    try {
                        DigestAlgorithm alg = DigestAlgorithm.fromIdentifier(algStr);
                        Map<String, List<String>> normalizedDigestMap = new LinkedHashMap<>();
                        digestMap.forEach((digest, files) -> {
                            if (digest != null && files != null) {
                                List<String> list = new ArrayList<>();
                                for (String f : files) {
                                    if (f != null) {
                                        list.add(normalizePath(f));
                                    }
                                }
                                normalizedDigestMap.put(digest.trim().toLowerCase(), list);
                            }
                        });
                        this.fixityMap.put(alg, normalizedDigestMap);
                    } catch (IllegalArgumentException ignored) {
                        // Skip unknown algorithms
                    }
                }
            });
        }
    }

    @Override
    @JsonValue
    public Map<String, Map<String, List<String>>> getJsonMap() {
        Map<String, Map<String, List<String>>> result = new LinkedHashMap<>();
        fixityMap.forEach((alg, map) -> {
            if (!map.isEmpty()) {
                result.put(alg.getIdentifier(), Collections.unmodifiableMap(map));
            }
        });
        return Collections.unmodifiableMap(result);
    }

    @Override
    public void addAlgorithm(DigestAlgorithm algorithm) {
        if (algorithm != null) {
            fixityMap.computeIfAbsent(algorithm, k -> new LinkedHashMap<>());
        }
    }

    @Override
    public Map<DigestAlgorithm, Map<String, List<String>>> getMap() {
        return Collections.unmodifiableMap(fixityMap);
    }

    @Override
    public boolean isEmpty() {
        return fixityMap.isEmpty();
    }

    @Override
    public boolean addFile(String manifestFilename, Map<DigestAlgorithm, String> digests) {
        if (manifestFilename == null || digests == null || digests.isEmpty()) {
            return false;
        }
        String normalizedPath = normalizePath(manifestFilename);
        boolean modified = false;

        for (Map.Entry<DigestAlgorithm, String> entry : digests.entrySet()) {
            DigestAlgorithm alg = entry.getKey();
            String digest = entry.getValue();
            if (alg != null && digest != null && !digest.isBlank()) {
                String normalizedDigest = digest.trim().toLowerCase();
                Map<String, List<String>> dMap = fixityMap.computeIfAbsent(alg, k -> new LinkedHashMap<>());
                List<String> files = dMap.computeIfAbsent(normalizedDigest, k -> new ArrayList<>());
                if (!files.contains(normalizedPath)) {
                    files.add(normalizedPath);
                    modified = true;
                }
            }
        }
        return modified;
    }

    @Override
    public boolean addFile(String manifestFilename, DigestAlgorithm algorithm, String digest) {
        if (manifestFilename == null || algorithm == null || digest == null || digest.isBlank()) {
            return false;
        }
        return addFile(manifestFilename, Map.of(algorithm, digest));
    }

    @Override
    public Map<DigestAlgorithm, String> getDigests(String manifestFilename) {
        if (manifestFilename == null) {
            return Collections.emptyMap();
        }
        String normalizedPath = normalizePath(manifestFilename);
        Map<DigestAlgorithm, String> result = new LinkedHashMap<>();

        fixityMap.forEach((alg, dMap) -> {
            for (Map.Entry<String, List<String>> entry : dMap.entrySet()) {
                if (entry.getValue().contains(normalizedPath)) {
                    result.put(alg, entry.getKey());
                    break;
                }
            }
        });
        return Collections.unmodifiableMap(result);
    }

    @Override
    public String getDigest(DigestAlgorithm algorithm, String manifestFilename) {
        if (algorithm == null || manifestFilename == null) {
            return null;
        }
        String normalizedPath = normalizePath(manifestFilename);
        Map<String, List<String>> dMap = fixityMap.get(algorithm);
        if (dMap == null) {
            return null;
        }
        for (Map.Entry<String, List<String>> entry : dMap.entrySet()) {
            if (entry.getValue().contains(normalizedPath)) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public List<String> getFiles(DigestAlgorithm algorithm, String digest) {
        if (algorithm == null || digest == null) {
            return Collections.emptyList();
        }
        Map<String, List<String>> dMap = fixityMap.get(algorithm);
        if (dMap == null) {
            return Collections.emptyList();
        }
        List<String> files = dMap.get(digest.trim().toLowerCase());
        return files != null ? Collections.unmodifiableList(files) : Collections.emptyList();
    }

    @Override
    public boolean deleteFile(String manifestFilename) {
        if (manifestFilename == null) {
            return false;
        }
        String normalizedPath = normalizePath(manifestFilename);
        boolean modified = false;

        Iterator<Map.Entry<DigestAlgorithm, Map<String, List<String>>>> algIt = fixityMap.entrySet().iterator();
        while (algIt.hasNext()) {
            Map.Entry<DigestAlgorithm, Map<String, List<String>>> algEntry = algIt.next();
            Map<String, List<String>> dMap = algEntry.getValue();
            Iterator<Map.Entry<String, List<String>>> digestIt = dMap.entrySet().iterator();
            while (digestIt.hasNext()) {
                Map.Entry<String, List<String>> entry = digestIt.next();
                List<String> paths = entry.getValue();
                if (paths.remove(normalizedPath)) {
                    modified = true;
                }
                if (paths.isEmpty()) {
                    digestIt.remove();
                }
            }
            if (dMap.isEmpty()) {
                algIt.remove();
            }
        }
        return modified;
    }

    @Override
    public boolean deleteChecksum(DigestAlgorithm algorithm, String digest) {
        if (algorithm == null || digest == null) {
            return false;
        }
        Map<String, List<String>> dMap = fixityMap.get(algorithm);
        if (dMap != null) {
            boolean removed = dMap.remove(digest.trim().toLowerCase()) != null;
            if (dMap.isEmpty()) {
                fixityMap.remove(algorithm);
            }
            return removed;
        }
        return false;
    }

    @Override
    public void copyFrom(Fixity other) {
        fixityMap.clear();
        if (other != null) {
            other.getMap().forEach((alg, dMap) -> {
                if (alg != null && dMap != null) {
                    Map<String, List<String>> newDMap = new LinkedHashMap<>();
                    dMap.forEach((digest, files) -> {
                        if (digest != null && files != null) {
                            newDMap.put(digest.trim().toLowerCase(), new ArrayList<>(files));
                        }
                    });
                    fixityMap.put(alg, newDMap);
                }
            });
        }
    }

    @Override
    public void validate(ValidationStatus status) {
        if (status == null) {
            return;
        }
        for (Map.Entry<DigestAlgorithm, Map<String, List<String>>> algEntry : fixityMap.entrySet()) {
            DigestAlgorithm alg = algEntry.getKey();
            Map<String, List<String>> dMap = algEntry.getValue();

            Set<String> filesInAlgorithm = new HashSet<>();
            for (Map.Entry<String, List<String>> digestEntry : dMap.entrySet()) {
                String digest = digestEntry.getKey();
                List<String> files = digestEntry.getValue();

                if (digest == null || digest.isBlank()) {
                    status.add(ErrorCode.E025, "Fixity block for " + alg + " contains empty digest key");
                }

                if (files == null || files.isEmpty()) {
                    status.add(ErrorCode.E021, "Fixity digest has no associated file paths for " + alg + ": " + digest);
                    continue;
                }

                Set<String> filesInDigest = new HashSet<>();
                for (String file : files) {
                    if (file == null || file.isBlank()) {
                        status.add(ErrorCode.E021, "Fixity block contains blank file path for " + alg + " and digest: " + digest);
                        continue;
                    }
                    if (!filesInDigest.add(file)) {
                        status.add(ErrorCode.E097, "Duplicate path within digest in fixity block (" + alg + "): " + file);
                    }
                    if (!filesInAlgorithm.add(file)) {
                        status.add(ErrorCode.E097, "Path appears under multiple digests in fixity block (" + alg + "): " + file);
                    }
                    validateFilePathFormat(file, status);
                }
            }
        }
    }

    private void validateFilePathFormat(String path, ValidationStatus status) {
        if (path.startsWith("/")) {
            status.add(ErrorCode.E053, "Fixity file path must not start with '/': " + path);
        }
        if (path.endsWith("/")) {
            status.add(ErrorCode.E053, "Fixity file path must not end with '/': " + path);
        }
        String[] segments = path.split("/");
        for (String segment : segments) {
            if (segment.isEmpty()) {
                status.add(ErrorCode.E053, "Fixity file path contains empty directory segment: " + path);
            } else if (segment.equals(".") || segment.equals("..")) {
                status.add(ErrorCode.E052, "Fixity file path contains '.' or '..' segment: " + path);
            }
        }
    }

    protected static String normalizePath(String path) {
        if (path == null) {
            return "";
        }
        String p = path.replace('\\', '/').trim();
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        while (p.endsWith("/")) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Fixity other)) return false;
        return Objects.equals(fixityMap, other.getMap());
    }

    @Override
    public int hashCode() {
        return Objects.hash(fixityMap);
    }

    @Override
    public String toString() {
        return "Fixity" + fixityMap;
    }
}
