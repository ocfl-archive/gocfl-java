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

import com.fasterxml.jackson.annotation.JsonProperty;
import org.objectspace.gocfl.ocfl.inventory.*;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.FixityV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.ManifestV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionsV11;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Serial;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Common abstract base class for all versions of OCFL Inventory documents (OCFL 1.0, 1.1, and 2.0).
 */
public abstract class AbstractInventory implements Inventory {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("id")
    protected String id;

    @JsonProperty("type")
    protected String type;

    @JsonProperty("digestAlgorithm")
    protected DigestAlgorithm digestAlgorithm;

    @JsonProperty("head")
    protected VersionNumber head;

    @JsonProperty("contentDirectory")
    protected String contentDirectory;

    @JsonProperty("manifest")
    protected Manifest manifest;

    @JsonProperty("versions")
    protected Versions versions;

    @JsonProperty("fixity")
    protected Fixity fixity;

    private boolean modified;

    protected AbstractInventory() {
        this.id = "";
        this.type = InventorySpec.SPEC_1_1.getUrl();
        this.digestAlgorithm = DigestAlgorithm.SHA512;
        this.head = VersionNumber.V1;
        this.contentDirectory = null;
        this.manifest = new ManifestV11();
        this.versions = new VersionsV11();
        this.fixity = new FixityV11();
    }

    protected AbstractInventory(
            String id,
            String type,
            DigestAlgorithm digestAlgorithm,
            VersionNumber head,
            String contentDirectory,
            Manifest manifest,
            Versions versions,
            Fixity fixity) {
        this.id = id != null ? id : "";
        this.type = type != null ? type : InventorySpec.SPEC_1_1.getUrl();
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
        this.head = head != null ? head : VersionNumber.V1;
        this.contentDirectory = contentDirectory;
        this.manifest = manifest != null ? manifest : new ManifestV11();
        this.versions = versions != null ? versions : new VersionsV11();
        this.fixity = fixity != null ? fixity : new FixityV11();
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    @Override
    public Inventory withId(String id) {
        this.id = id != null ? id : "";
        return this;
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public void setType(String type) {
        this.type = type != null ? type : "";
    }

    @Override
    public InventorySpec getSpec() {
        try {
            return InventorySpec.fromUrl(type);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public OcflVersion getVersion() {
        InventorySpec spec = getSpec();
        return spec != null ? spec.getVersion() : OcflVersion.DEFAULT;
    }

    @Override
    public DigestAlgorithm getDigestAlgorithm() {
        return digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
    }

    @Override
    public void setDigestAlgorithm(DigestAlgorithm digestAlgorithm) {
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
    }

    @Override
    public Inventory withDigestAlgorithm(DigestAlgorithm digestAlgorithm) {
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
        return this;
    }

    @Override
    public VersionNumber getHead() {
        return head != null ? head : VersionNumber.V1;
    }

    @Override
    public void setHead(VersionNumber head) {
        this.head = head != null ? head : VersionNumber.V1;
    }

    @Override
    public Inventory withHead(VersionNumber head) {
        this.head = head != null ? head : VersionNumber.V1;
        return this;
    }

    @Override
    public String getContentDirectory() {
        return contentDirectory;
    }

    @Override
    public void setContentDirectory(String contentDirectory) {
        this.contentDirectory = contentDirectory;
    }

    @Override
    public Inventory withContentDirectory(String contentDirectory) {
        this.contentDirectory = contentDirectory;
        return this;
    }

    @Override
    public Manifest getManifest() {
        return manifest;
    }

    @Override
    public void setManifest(Manifest manifest) {
        this.manifest = manifest != null ? manifest : new ManifestV11();
    }

    @Override
    public Inventory withManifest(Manifest manifest) {
        setManifest(manifest);
        return this;
    }

    @Override
    public Versions getVersions() {
        return versions;
    }

    @Override
    public void setVersions(Versions versions) {
        this.versions = versions != null ? versions : new VersionsV11();
    }

    @Override
    public Inventory withVersions(Versions versions) {
        setVersions(versions);
        return this;
    }

    @Override
    public Fixity getFixity() {
        return fixity;
    }

    @Override
    public void setFixity(Fixity fixity) {
        this.fixity = fixity != null ? fixity : new FixityV11();
    }

    @Override
    public Inventory withFixity(Fixity fixity) {
        setFixity(fixity);
        return this;
    }

    @Override
    public Version newVersion(String message, String userName, String userAddress) {
        Version v = versions.newVersion(message, userName, userAddress);
        this.head = v.getVersionNumber();
        return v;
    }

    @Override
    public boolean addFile(String logicalPath, String physicalPath, String digest, Map<DigestAlgorithm, String> fixityDigests) {
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        Objects.requireNonNull(physicalPath, "physicalPath must not be null");
        Objects.requireNonNull(digest, "digest must not be null");

        boolean mAdded = manifest.addFile(physicalPath, digest);
        boolean sAdded = versions.addFile(logicalPath, digest);
        this.head = versions.getLatestVersionNumber();

        if (fixityDigests != null && !fixityDigests.isEmpty()) {
            fixity.addFile(physicalPath, fixityDigests);
        }
        return mAdded || sAdded;
    }

    @Override
    public boolean deleteFile(String logicalPath) {
        return versions.deleteFile(logicalPath);
    }

    @Override
    public boolean renameFile(String oldLogicalPath, String newLogicalPath) {
        return versions.renameFile(oldLogicalPath, newLogicalPath);
    }

    @Override
    public boolean copyFile(String srcLogicalPath, String dstLogicalPath) {
        return versions.copyFile(srcLogicalPath, dstLogicalPath);
    }

    @Override
    public boolean isPadded() {
        return head != null && head.isPadded();
    }

    @Override
    public int getPadding() {
        return head != null ? head.paddingLength() : 0;
    }

    @Override
    public void iterateStateFiles(StateFileCallback callback) throws Exception {
        if (callback == null || versions == null) {
            return;
        }
        for (Map.Entry<VersionNumber, Version> vEntry : versions.getMap().entrySet()) {
            Version v = vEntry.getValue();
            if (v.getState() == null) continue;

            for (Map.Entry<String, List<String>> sEntry : v.getState().getMap().entrySet()) {
                String digest = sEntry.getKey();
                List<String> logicalFiles = sEntry.getValue();
                List<String> physicalFiles = manifest != null ? manifest.getFiles(digest) : Collections.emptyList();

                callback.onFile(physicalFiles, logicalFiles, digest);
            }
        }
    }

    @Override
    public String calculateSidecarDigest(DigestAlgorithm algorithm) throws Exception {
        DigestAlgorithm alg = algorithm != null ? algorithm : getDigestAlgorithm();
        String json = asJson();
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        return alg.calculateChecksum(bytes);
    }

    @Override
    public String calculateSidecarDigest() throws Exception {
        return calculateSidecarDigest(getDigestAlgorithm());
    }

    @Override
    public void writeSidecar(Path targetDirectory, DigestAlgorithm algorithm) throws Exception {
        DigestAlgorithm alg = algorithm != null ? algorithm : getDigestAlgorithm();
        String digest = calculateSidecarDigest(alg);
        String filename = getSidecarFilename(alg);
        Path sidecarPath = targetDirectory.resolve(filename);
        String content = digest + "  " + INVENTORY_FILENAME + "\n";
        Files.writeString(sidecarPath, content, StandardCharsets.UTF_8);
    }

    @Override
    public void writeSidecar(Path targetDirectory) throws Exception {
        writeSidecar(targetDirectory, getDigestAlgorithm());
    }

    @Override
    public Metadata extractMetadata() {
        return Metadata.fromInventory(this);
    }

    @Override
    public void obfuscate(Obfuscatable obfuscatable) {
        if (obfuscatable == null) {
            return;
        }
        try {
            obfuscatable.obfuscate();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void validate(ValidationStatus status) {
        if (status == null) {
            return;
        }

        // Validate id (E036, W005)
        if (id == null || id.isBlank()) {
            status.add(ErrorCode.E036, "Inventory 'id' is required and must not be empty");
        } else {
            try {
                URI uri = URI.create(id);
                if (uri.getScheme() == null || uri.getScheme().isBlank()) {
                    status.add(ErrorCode.W005, "Inventory 'id' should be a valid URI: " + id);
                }
            } catch (Exception e) {
                status.add(ErrorCode.W005, "Inventory 'id' is not a valid URI: " + id);
            }
        }

        // Validate type (E038)
        if (type == null || type.isBlank()) {
            status.add(ErrorCode.E038, "Inventory 'type' is required and must not be empty");
        } else {
            InventorySpec spec = getSpec();
            if (spec == null) {
                status.add(ErrorCode.E038, "Inventory 'type' is not a recognized OCFL inventory specification: " + type);
            }
        }

        // Validate digestAlgorithm (E025, W004)
        if (digestAlgorithm == null) {
            status.add(ErrorCode.E025, "Inventory 'digestAlgorithm' is required");
        } else if (!digestAlgorithm.isSupportedPrimaryAlgorithm()) {
            status.add(ErrorCode.E025, "Inventory 'digestAlgorithm' must be sha512 or sha256: " + digestAlgorithm);
        } else if (!digestAlgorithm.isRecommendedPrimaryAlgorithm()) {
            status.add(ErrorCode.W004, "Inventory 'digestAlgorithm' should be sha512: " + digestAlgorithm);
        }

        // Validate head (E040, E042)
        if (head == null) {
            status.add(ErrorCode.E040, "Inventory 'head' is required");
        } else if (versions != null && !versions.isEmpty()) {
            VersionNumber latestInVersions = versions.getLatestVersionNumber();
            if (!head.equals(latestInVersions)) {
                status.add(ErrorCode.E040, "Inventory 'head' (" + head.text() + ") does not match most recent version in 'versions' (" + latestInVersions.text() + ")");
            }
        }

        // Validate contentDirectory (E017, E019, E020)
        if (contentDirectory != null) {
            if (contentDirectory.contains("/")) {
                status.add(ErrorCode.E017, "Inventory 'contentDirectory' must not contain '/': " + contentDirectory);
            }
            if (contentDirectory.equals(".") || contentDirectory.equals("..")) {
                status.add(ErrorCode.E017, "Inventory 'contentDirectory' must not be '.' or '..': " + contentDirectory);
            }
        }

        // Validate manifest (E041, E021, E025, E096)
        if (manifest != null) {
            manifest.validate(status);
        } else {
            status.add(ErrorCode.E041, "Inventory is missing required 'manifest' block");
        }

        // Validate versions (E041, E008, E009, E010, E011, E048, E049)
        if (versions != null) {
            versions.validate(status);
        } else {
            status.add(ErrorCode.E041, "Inventory is missing required 'versions' block");
        }

        // Validate fixity (E056, E057, E097)
        if (fixity != null) {
            fixity.validate(status);
        }

        // Cross-validation: All state digests must exist in manifest (E050)
        // and all manifest digests must be referenced in at least one version state (E107)
        if (versions != null && manifest != null) {
            Set<String> referencedDigests = new HashSet<>();
            for (Map.Entry<VersionNumber, Version> entry : versions.getMap().entrySet()) {
                VersionNumber vn = entry.getKey();
                Version v = entry.getValue();
                if (v.getState() != null) {
                    for (String digest : v.getState().getMap().keySet()) {
                        referencedDigests.add(digest.trim().toLowerCase(Locale.ROOT));
                        if (!manifest.hasChecksum(digest)) {
                            status.add(ErrorCode.E050, "State digest '" + digest + "' in version " + vn.text() + " not found in manifest");
                        }
                    }
                }
            }
            for (String digest : manifest.getMap().keySet()) {
                if (!referencedDigests.contains(digest.trim().toLowerCase(Locale.ROOT))) {
                    status.add(ErrorCode.E107, "Manifest digest '" + digest + "' is not referenced by any version state");
                }
            }
        }

        // Cross-validation: All manifest paths should start with contentDirectory and a valid version directory
        if (manifest != null) {
            String contentDir = getRealContentDir();
            for (String path : manifest.getFilesFlat()) {
                String[] segments = path.split("/");
                if (segments.length < 2) {
                    status.add(ErrorCode.E092, "Manifest path must be inside a version directory and content directory: " + path);
                } else {
                    String verSegment = segments[0];
                    if (!VersionNumber.isValidVersionNumber(verSegment)) {
                        status.add(ErrorCode.E092, "Manifest path does not begin with a valid version directory: " + path);
                    }
                    if (!segments[1].equals(contentDir)) {
                        status.add(ErrorCode.E019, "Manifest path does not use configured contentDirectory '" + contentDir + "': " + path);
                    }
                }
            }
        }
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Override
    public boolean isModified() {
        return modified;
    }

    @Override
    public void setModified(boolean modified) {
        this.modified = modified;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Inventory other)) return false;
        return Objects.equals(id, other.getId())
                && Objects.equals(type, other.getType())
                && digestAlgorithm == other.getDigestAlgorithm()
                && Objects.equals(head, other.getHead())
                && Objects.equals(contentDirectory, other.getContentDirectory())
                && Objects.equals(manifest, other.getManifest())
                && Objects.equals(versions, other.getVersions())
                && Objects.equals(fixity, other.getFixity());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, digestAlgorithm, head, contentDirectory, manifest, versions, fixity);
    }

    @Override
    public String toString() {
        return "Inventory[" + id + ", spec=" + getSpec() + ", head=" + head + ", versions=" + (versions != null ? versions.size() : 0) + "]";
    }
}
