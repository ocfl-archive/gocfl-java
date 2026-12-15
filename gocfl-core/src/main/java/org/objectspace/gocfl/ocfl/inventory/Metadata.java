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

import java.io.Serial;
import java.io.Serializable;
import java.util.*;

/**
 * Represents the flattened, easily queryable metadata view of an OCFL object with support
 * for obfuscating sensitive paths, names, and authors for safe export or test generation.
 * <p>
 * Corresponds to {@code inventory.Metadata} in the Go {@code gocfl} implementation.
 *
 * @see #fromInventory(Inventory)
 * @see Obfuscatable
 */
public class Metadata implements Obfuscatable, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String id;
    private DigestAlgorithm digestAlgorithm;
    private VersionNumber head;
    private Map<String, VersionMetadata> versions;
    private Map<String, FileMetadata> files;
    private Object extension;

    /**
     * Constructs a new empty Metadata container.
     */
    public Metadata() {
        this.id = "";
        this.digestAlgorithm = DigestAlgorithm.SHA512;
        this.head = VersionNumber.V1;
        this.versions = new LinkedHashMap<>();
        this.files = new LinkedHashMap<>();
    }

    /**
     * Extracts a flattened metadata representation from an {@link Inventory}.
     *
     * @param inventory source inventory
     * @return populated Metadata instance
     */
    public static Metadata fromInventory(Inventory inventory) {
        Objects.requireNonNull(inventory, "inventory must not be null");
        Metadata meta = new Metadata();
        meta.id = inventory.getId();
        meta.digestAlgorithm = inventory.getDigestAlgorithm();
        meta.head = inventory.getHead();

        if (inventory.getVersions() != null) {
            for (Map.Entry<VersionNumber, Version> entry : inventory.getVersions().getMap().entrySet()) {
                VersionNumber vn = entry.getKey();
                Version ver = entry.getValue();
                VersionMetadata vm = new VersionMetadata(
                        ver.getCreated(),
                        ver.getMessage(),
                        ver.getUser() != null ? ver.getUser().getName() : "",
                        ver.getUser() != null ? ver.getUser().getAddress() : ""
                );
                meta.versions.put(vn.text(), vm);

                // Populate file metadata
                if (ver.getState() != null) {
                    for (Map.Entry<String, List<String>> stateEntry : ver.getState().getMap().entrySet()) {
                        String digest = stateEntry.getKey();
                        List<String> logicalPaths = stateEntry.getValue();

                        FileMetadata fm = meta.files.computeIfAbsent(digest, k -> new FileMetadata());
                        fm.getVersionName().put(vn.text(), new ArrayList<>(logicalPaths));

                        if (inventory.getManifest() != null) {
                            List<String> physFiles = inventory.getManifest().getFiles(digest);
                            if (physFiles != null && !physFiles.isEmpty()) {
                                fm.setInternalName(new ArrayList<>(physFiles));
                            }
                        }

                        if (inventory.getFixity() != null) {
                            for (String physFile : fm.getInternalName()) {
                                Map<DigestAlgorithm, String> fixityCs = inventory.getFixity().getDigests(physFile);
                                fm.getChecksums().putAll(fixityCs);
                            }
                        }
                    }
                }
            }
        }
        return meta;
    }

    /**
     * Obfuscates sensitive file names, paths, authors, messages, and extension data using randomized UUIDs.
     *
     * @throws Exception if obfuscation fails
     */
    @Override
    public void obfuscate() throws Exception {
        Map<String, String> stringMap = new HashMap<>();

        // 0. Obfuscate ID
        this.id = UUID.randomUUID().toString();

        // 1. Obfuscate internal paths
        for (FileMetadata fm : files.values()) {
            List<String> names = new ArrayList<>();
            for (String str : fm.getInternalName()) {
                String[] parts = str.split("/", 3);
                if (parts.length != 3) {
                    throw new IllegalArgumentException("invalid version filename '" + str + "'");
                }
                String replace = stringMap.computeIfAbsent(parts[2], k -> UUID.randomUUID().toString());
                names.add(parts[0] + "/" + parts[1] + "/" + replace);
            }
            fm.setInternalName(names);
        }

        // 2. Obfuscate logical version names
        for (FileMetadata fm : files.values()) {
            for (Map.Entry<String, List<String>> entry : fm.getVersionName().entrySet()) {
                List<String> names = new ArrayList<>();
                for (String str : entry.getValue()) {
                    String replace = stringMap.computeIfAbsent(str, k -> UUID.randomUUID().toString());
                    names.add(replace);
                }
                entry.setValue(names);
            }
        }

        // 3. Obfuscate version user metadata and messages
        for (VersionMetadata vm : versions.values()) {
            vm.setName("");
            vm.setAddress("");
            vm.setMessage("");
        }

        // 4. Obfuscate files map keys and handle extensions
        Map<String, FileMetadata> obfuscatedFiles = new LinkedHashMap<>();
        for (Map.Entry<String, FileMetadata> entry : files.entrySet()) {
            String key = stringMap.computeIfAbsent(entry.getKey(), k -> UUID.randomUUID().toString());
            FileMetadata fm = entry.getValue();

            if (fm.getExtension() != null) {
                Iterator<Map.Entry<String, Object>> extIt = fm.getExtension().entrySet().iterator();
                while (extIt.hasNext()) {
                    Map.Entry<String, Object> extEntry = extIt.next();
                    if (extEntry.getValue() instanceof Obfuscatable obf) {
                        obf.obfuscate();
                    } else {
                        extIt.remove();
                    }
                }
            }
            obfuscatedFiles.put(key, fm);
        }
        this.files = obfuscatedFiles;

        // 5. Obfuscate top-level extension if supported
        if (extension instanceof Obfuscatable obfuscatable) {
            obfuscatable.obfuscate();
        }
    }

    /**
     * Returns the object identifier.
     *
     * @return object identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Sets the object identifier.
     *
     * @param id object identifier
     */
    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    /**
     * Returns the primary digest algorithm.
     *
     * @return digest algorithm
     */
    public DigestAlgorithm getDigestAlgorithm() {
        return digestAlgorithm;
    }

    /**
     * Sets the primary digest algorithm.
     *
     * @param digestAlgorithm digest algorithm
     */
    public void setDigestAlgorithm(DigestAlgorithm digestAlgorithm) {
        this.digestAlgorithm = digestAlgorithm;
    }

    /**
     * Returns the head version number.
     *
     * @return head version number
     */
    public VersionNumber getHead() {
        return head;
    }

    /**
     * Sets the head version number.
     *
     * @param head head version number
     */
    public void setHead(VersionNumber head) {
        this.head = head;
    }

    /**
     * Returns the version metadata map keyed by version text (e.g. {@code "v1"}).
     *
     * @return map of version string to version metadata
     */
    public Map<String, VersionMetadata> getVersions() {
        return versions;
    }

    /**
     * Sets the version metadata map.
     *
     * @param versions map of version metadata
     */
    public void setVersions(Map<String, VersionMetadata> versions) {
        this.versions = versions != null ? versions : new LinkedHashMap<>();
    }

    /**
     * Returns the file metadata map keyed by content digest.
     *
     * @return map of digest to file metadata
     */
    public Map<String, FileMetadata> getFiles() {
        return files;
    }

    /**
     * Sets the file metadata map.
     *
     * @param files map of file metadata
     */
    public void setFiles(Map<String, FileMetadata> files) {
        this.files = files != null ? files : new LinkedHashMap<>();
    }

    /**
     * Returns optional extension metadata object.
     *
     * @return extension data
     */
    public Object getExtension() {
        return extension;
    }

    /**
     * Sets optional extension metadata object.
     *
     * @param extension extension data
     */
    public void setExtension(Object extension) {
        this.extension = extension;
    }
}
