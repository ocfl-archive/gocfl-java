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
package org.objectspace.gocfl.ocfl.object.impl;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.NamesInfo;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.objectspace.gocfl.utils.checksum.ChecksumOutputStream;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Standard implementation of {@link VersionWriter} managing OCFL version updates,
 * multi-hash cryptographic checksum calculation, path hooks, deduplication, and inventory commits.
 */
public class DefaultVersionWriter implements VersionWriter {

    private OcflObject object;
    private VersionNumber versionNumber;
    private boolean echo;
    private String area = "";
    private final List<String> updateFiles = new ArrayList<>();
    private final Set<DigestAlgorithm> additionalFixityAlgs = new HashSet<>();
    private OcflLogger logger = OcflLogger.nop();

    /**
     * Constructs a new unattached {@code DefaultVersionWriter}.
     */
    public DefaultVersionWriter() {
    }

    /**
     * Constructs a new {@code DefaultVersionWriter} bound to the given {@link OcflObject}.
     *
     * @param object the object to update
     */
    public DefaultVersionWriter(OcflObject object) {
        this.object = object;
    }

    @Override
    public VersionWriter withObject(OcflObject object) {
        this.object = object;
        return this;
    }

    @Override
    public VersionWriter withFixity(java.util.Collection<DigestAlgorithm> algorithms) {
        if (algorithms != null) {
            this.additionalFixityAlgs.addAll(algorithms);
        }
        return this;
    }

    @Override
    public VersionWriter withEcho(boolean echo) {
        this.echo = echo;
        return this;
    }

    @Override
    public OcflObject getObject() {
        return object;
    }

    /**
     * Sets the {@link OcflLogger} for reporting version staging progress and warnings.
     *
     * @param logger target logger
     * @return this writer for chaining
     */
    public DefaultVersionWriter withLogger(OcflLogger logger) {
        if (logger != null) {
            this.logger = logger;
        }
        return this;
    }

    @Override
    public void init(String message, String userName, String userAddress) throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set before init()");
        }
        Inventory inv = object.getInventory();
        if (inv == null) {
            throw new IOException("OcflObject has no inventory");
        }

        if (inv.getHead() == null) {
            inv.newVersion(message, userName, userAddress);
        } else {
            inv.newVersion(message, userName, userAddress);
        }

        this.versionNumber = inv.getHead();

        ExtensionManager extManager = object.getExtensionManager();
        if (extManager != null) {
            extManager.newVersion(versionNumber);
        }
    }

    @Override
    public void addFolder(ReadOnlyFileSystem sourceFS, boolean checkDuplicate, String area) throws IOException {
        if (sourceFS == null) {
            throw new IllegalArgumentException("sourceFS must not be null");
        }
        addFolderRecursive(sourceFS, "", checkDuplicate, area);
    }

    private void addFolderRecursive(ReadOnlyFileSystem sourceFS, String currentDir, boolean checkDuplicate, String area) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(sourceFS, currentDir);
        for (String entry : entries) {
            String path = currentDir.isEmpty() ? entry : currentDir + "/" + entry;
            if (FileSystemUtils.isDirectory(sourceFS, path)) {
                addFolderRecursive(sourceFS, path, checkDuplicate, area);
            } else {
                addFile(sourceFS, path, checkDuplicate, area, false, false);
            }
        }
    }

    @Override
    public void addFile(ReadOnlyFileSystem sourceFS, String path, boolean checkDuplicate, String area, boolean noExtensionHook, boolean isDir) throws IOException {
        if (sourceFS == null) {
            throw new IllegalArgumentException("sourceFS must not be null");
        }
        try (InputStream in = FileSystemUtils.openInputStream(sourceFS, path)) {
            addReader(in, List.of(path), area, noExtensionHook, isDir);
        }
    }

    @Override
    public void addData(byte[] data, String path, boolean checkDuplicate, String area, boolean noExtensionHook, boolean isDir) throws IOException {
        if (data == null) {
            throw new IllegalArgumentException("data must not be null");
        }
        try (InputStream in = new ByteArrayInputStream(data)) {
            addReader(in, List.of(path), area, noExtensionHook, isDir);
        }
    }

    @Override
    public String addReader(InputStream input, List<String> files, String area, boolean noExtensionHook, boolean isDir) throws IOException {
        if (input == null) {
            throw new IllegalArgumentException("input stream must not be null");
        }
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("files list must not be empty");
        }

        Inventory inv = object.getInventory();
        NamesInfo names = buildNames(files, area);
        String internalPath = names.getInternalPath();
        String manifestPath = names.getManifestPath();

        if (!noExtensionHook && object.getExtensionManager() != null) {
            object.getExtensionManager().addFileBefore(internalPath, area);
        }

        WritableFileSystem writeFS = object.getWriteFS();

        // Configure multi-digest calculation via ChecksumOutputStream
        DigestAlgorithm primaryAlg = inv.getDigestAlgorithm();
        org.objectspace.gocfl.utils.checksum.DigestAlgorithm utilsPrimary = mapDigestAlgorithm(primaryAlg);

        List<org.objectspace.gocfl.utils.checksum.DigestAlgorithm> utilsAlgs = new ArrayList<>();
        if (utilsPrimary != null) {
            utilsAlgs.add(utilsPrimary);
        }

        Fixity fixity = inv.getFixity();
        Set<DigestAlgorithm> fixityAlgs = new HashSet<>();
        if (fixity != null && !fixity.getAlgorithms().isEmpty()) {
            fixityAlgs.addAll(fixity.getAlgorithms());
        } else if (object.getExtensionManager() != null && object.getExtensionManager().getFixityDigests() != null) {
            fixityAlgs.addAll(object.getExtensionManager().getFixityDigests());
        }
        fixityAlgs.addAll(additionalFixityAlgs);
        for (DigestAlgorithm fa : fixityAlgs) {
            org.objectspace.gocfl.utils.checksum.DigestAlgorithm ufa = mapDigestAlgorithm(fa);
            if (ufa != null && !utilsAlgs.contains(ufa)) {
                utilsAlgs.add(ufa);
            }
        }

        // Stream into destination file while computing checksums
        Map<org.objectspace.gocfl.utils.checksum.DigestAlgorithm, String> calculatedDigests;
        try (OutputStream fileOut = FileSystemUtils.createOutputStream(writeFS, manifestPath);
             ChecksumOutputStream checksumOut = new ChecksumOutputStream(utilsAlgs, fileOut)) {
            input.transferTo(checksumOut);
            checksumOut.flush();
            checksumOut.close();
            calculatedDigests = checksumOut.getChecksums();
        }

        String primaryDigest = utilsPrimary != null ? calculatedDigests.get(utilsPrimary) : "";

        // Register in Manifest (with deduplication) and State
        Manifest manifest = inv.getManifest();
        boolean isDuplicate = false;
        if (manifest != null && manifest.hasChecksum(primaryDigest)) {
            List<String> existingFiles = manifest.getFiles(primaryDigest);
            if (existingFiles != null && !existingFiles.isEmpty() && !existingFiles.contains(manifestPath)) {
                isDuplicate = true;
                try {
                    FileSystemUtils.delete(writeFS, manifestPath);
                } catch (Exception ignored) {
                }
            } else {
                manifest.addFile(manifestPath, primaryDigest);
            }
        } else if (manifest != null) {
            manifest.addFile(manifestPath, primaryDigest);
        }

        Version currentVer = inv.getVersions().getVersion(versionNumber);
        if (currentVer != null && currentVer.getState() != null) {
            currentVer.getState().addFile(internalPath, primaryDigest);
        }

        // Register fixity checksums if not a deduplicated file
        if (fixity != null && !isDuplicate) {
            for (DigestAlgorithm fa : fixityAlgs) {
                org.objectspace.gocfl.utils.checksum.DigestAlgorithm ufa = mapDigestAlgorithm(fa);
                if (ufa != null && calculatedDigests.containsKey(ufa)) {
                    fixity.addFile(manifestPath, fa, calculatedDigests.get(ufa));
                }
            }
        }

        updateFiles.add(internalPath);
        if (!noExtensionHook && object.getExtensionManager() != null) {
            object.getExtensionManager().addFileAfter(internalPath, area);
        }
        return primaryDigest;
    }

    private org.objectspace.gocfl.utils.checksum.DigestAlgorithm mapDigestAlgorithm(DigestAlgorithm alg) {
        if (alg == null) return null;
        return switch (alg) {
            case SHA512 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA512;
            case SHA256 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA256;
            case SHA1 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SHA1;
            case MD5 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.MD5;
            case BLAKE2B_160 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.BLAKE2B_160;
            case BLAKE2B_256 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.BLAKE2B_256;
            case BLAKE2B_384 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.BLAKE2B_384;
            case BLAKE2B_512 -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.BLAKE2B_512;
            case SIZE -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.SIZE;
            default -> org.objectspace.gocfl.utils.checksum.DigestAlgorithm.from(alg.getIdentifier()).orElse(null);
        };
    }

    @Override
    public void deleteFile(String virtualFilename, String digest) throws IOException {
        Inventory inv = object.getInventory();
        Version currentVer = inv.getVersions().getVersion(versionNumber);
        if (currentVer != null && currentVer.getState() != null) {
            currentVer.getState().deleteFile(virtualFilename);
        }
    }

    @Override
    public void renameFile(String virtualFilenameSource, String virtualFilenameDest, String digest) throws IOException {
        Inventory inv = object.getInventory();
        Version currentVer = inv.getVersions().getVersion(versionNumber);
        if (currentVer != null && currentVer.getState() != null) {
            currentVer.getState().renameFile(virtualFilenameSource, virtualFilenameDest);
        }
    }

    @Override
    public String getId() {
        return object != null ? object.getId() : "";
    }

    @Override
    public WritableFileSystem getFS() {
        return object != null ? object.getWriteFS() : null;
    }

    @Override
    public void beginArea(String area) {
        this.area = area != null ? area : "";
        this.updateFiles.clear();
    }

    @Override
    public void endArea() throws IOException {
        this.updateFiles.clear();
        this.area = "";
    }

    @Override
    public NamesInfo buildNames(List<String> files, String area) throws IOException {
        String base = files.get(0);
        String internalPath = base;
        String manifestPath = versionNumber + "/content/" + base;

        ExtensionManager extManager = object.getExtensionManager();
        if (extManager != null) {
            String statePath = extManager.buildObjectStatePath(object, versionNumber, base, area);
            if (statePath != null && !statePath.isBlank()) {
                internalPath = statePath;
            }
            String contentPath = extManager.buildObjectContentPath(object, versionNumber, base, area);
            if (contentPath != null && !contentPath.isBlank()) {
                manifestPath = contentPath;
            }
        }

        return new NamesInfo(files, internalPath, manifestPath);
    }

    @Override
    public void close() throws IOException {
        Inventory inv = object.getInventory();
        if (inv == null) {
            return;
        }

        if (object.getExtensionManager() != null) {
            object.getExtensionManager().updateObjectBefore(this);
        }

        WritableFileSystem writeFS = object.getWriteFS();

        // 0. Handle Transparent Version Upgrade ("Upgrade on Write")
        OcflVersion targetVersion = object.getTargetVersion();
        OcflVersion currentVersion = object.getVersion();
        if (targetVersion != null && currentVersion != null && targetVersion.isGreaterThan(currentVersion)) {
            // Delete old namaste file(s)
            String oldNamaste = currentVersion.getObjectNamasteFileName();
            if (FileSystemUtils.exists(writeFS, oldNamaste)) {
                try {
                    FileSystemUtils.delete(writeFS, oldNamaste);
                } catch (Exception ignored) {
                }
            }
            try {
                List<String> entries = FileSystemUtils.listEntries(writeFS, "");
                for (String entry : entries) {
                    if (!FileSystemUtils.isDirectory(writeFS, entry) && entry.startsWith("0=ocfl_object_") && !entry.equals(targetVersion.getObjectNamasteFileName())) {
                        FileSystemUtils.delete(writeFS, entry);
                    }
                }
            } catch (Exception ignored) {
            }

            // Write new namaste declaration
            String newNamaste = targetVersion.getObjectNamasteFileName();
            FileSystemUtils.writeString(writeFS, newNamaste, targetVersion.getObjectNamasteContent() + "\n");

            // Update inventory specification URL
            inv.setType(InventorySpec.fromVersion(targetVersion).getUrl());
        }

        String json = inv.serialize();
        String sidecarDigest;
        try {
            sidecarDigest = inv.calculateSidecarDigest();
        } catch (Exception e) {
            throw new IOException("Failed to calculate sidecar digest: " + e.getMessage(), e);
        }
        String sidecarExtension = "." + inv.getDigestAlgorithm().getValue().toLowerCase();

        // 1. Write inventory in version folder (e.g. v1/inventory.json and v1/inventory.json.sha512)
        String vDir = versionNumber.toString();
        FileSystemUtils.writeString(writeFS, vDir + "/inventory.json", json);
        FileSystemUtils.writeString(writeFS, vDir + "/inventory.json" + sidecarExtension, sidecarDigest + " inventory.json\n");

        // 2. Write inventory in root folder (inventory.json and inventory.json.sha512)
        FileSystemUtils.writeString(writeFS, "inventory.json", json);
        FileSystemUtils.writeString(writeFS, "inventory.json" + sidecarExtension, sidecarDigest + " inventory.json\n");

        if (object.getExtensionManager() != null) {
            object.getExtensionManager().updateObjectAfter(this);
        }

        inv.setModified(true);
    }
}
