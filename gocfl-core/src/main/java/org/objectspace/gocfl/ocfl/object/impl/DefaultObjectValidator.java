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
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Standard implementation of {@link Validator} verifying OCFL object conformance rules,
 * namaste declarations, version sequences, manifest-to-disk consistency, and checksum fixities.
 */
public class DefaultObjectValidator implements Validator {

    private static final Pattern VERSION_DIR_PATTERN = Pattern.compile("^v([1-9]\\d*|0+[1-9]\\d*)$");

    private OcflObject object;
    private OcflLogger logger = OcflLogger.nop();

    /**
     * Constructs a new unattached {@code DefaultObjectValidator}.
     */
    public DefaultObjectValidator() {
    }

    /**
     * Constructs a new {@code DefaultObjectValidator} bound to the given {@link OcflObject}.
     *
     * @param object the object to validate
     */
    public DefaultObjectValidator(OcflObject object) {
        this.object = object;
    }

    @Override
    public Validator withObject(OcflObject object) {
        this.object = object;
        return this;
    }

    /**
     * Sets the {@link OcflLogger} for reporting validation warnings and errors.
     *
     * @param logger target logger
     * @return this validator for chaining
     */
    public DefaultObjectValidator withLogger(OcflLogger logger) {
        if (logger != null) {
            this.logger = logger;
        }
        return this;
    }

    @Override
    public void validate() throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set before validate()");
        }
        ReadOnlyFileSystem readFS = object.getReadFS();
        if (readFS == null) {
            throw new IOException("OcflObject read filesystem is null");
        }

        // 1. Check Root Conformance Declaration (0=ocfl_object_1.x)
        checkRootNamaste(readFS);

        // 2. Check Allowed Root Entries
        checkRootEntries(readFS);

        // 3. Check Inventory Structure & Constraints
        Inventory inventory = object.getInventory();
        if (inventory == null) {
            logger.validationError(ErrorCode.E001, "No inventory available in object root");
            return;
        }
        checkRootInventoryAndSidecar(readFS, inventory);
        inventory.validate(logger);

        // 4. Check Version Directories Sequence
        checkVersionSequence(readFS, inventory);

        // 5. Verify Manifest Files on Disk and Checksums
        checkManifestFilesAndChecksums(readFS, inventory);
    }

    private void checkRootNamaste(ReadOnlyFileSystem fs) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(fs, "");
        int namasteCount = 0;
        String namasteFile = null;

        for (String entry : entries) {
            if (!FileSystemUtils.isDirectory(fs, entry) && entry.startsWith("0=ocfl_object_")) {
                namasteCount++;
                namasteFile = entry;
            }
        }

        if (namasteCount == 0) {
            logger.validationError(ErrorCode.E001, "Missing object conformance declaration (0=ocfl_object_...) in object root");
            logger.validationError(ErrorCode.E003, "OCFL Object Root must contain a conformance declaration");
        } else if (namasteCount > 1) {
            logger.validationError(ErrorCode.E001, "Multiple object conformance declaration files found in object root");
        } else if (namasteFile != null) {
            Matcher m = OcflVersion.OCFL_OBJECT_VERSION_NAMASTE_PATTERN.matcher(namasteFile);
            if (!m.matches()) {
                logger.validationError(ErrorCode.E004, "Invalid object conformance declaration file name: %s", namasteFile);
            } else {
                String content = FileSystemUtils.readString(fs, namasteFile).trim();
                String expected = "ocfl_object_" + m.group(1);
                if (!expected.equals(content)) {
                    logger.validationError(ErrorCode.E007, "Object conformance declaration content mismatch in %s: expected '%s' but found '%s'", namasteFile, expected, content);
                }
            }
        }
    }

    private void checkRootEntries(ReadOnlyFileSystem fs) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(fs, "");
        for (String entry : entries) {
            if (FileSystemUtils.isDirectory(fs, entry)) {
                if ("extensions".equals(entry) || "logs".equals(entry)) {
                    continue;
                }
                if (!VERSION_DIR_PATTERN.matcher(entry).matches()) {
                    logger.validationError(ErrorCode.E001, "Forbidden directory in object root: %s", entry);
                }
            } else {
                if (entry.startsWith("0=ocfl_object_") || "inventory.json".equals(entry) || entry.startsWith("inventory.json.")) {
                    continue;
                }
                logger.validationError(ErrorCode.E001, "Forbidden file in object root: %s", entry);
            }
        }
    }

    private void checkRootInventoryAndSidecar(ReadOnlyFileSystem fs, Inventory inventory) throws IOException {
        if (!FileSystemUtils.exists(fs, "inventory.json")) {
            logger.validationError(ErrorCode.E063, "Missing inventory.json in object root");
            return;
        }

        DigestAlgorithm alg = inventory.getDigestAlgorithm();
        String sidecarName = "inventory.json." + (alg != null ? alg.getIdentifier() : "sha512");
        if (!FileSystemUtils.exists(fs, sidecarName)) {
            logger.validationError(ErrorCode.E058, "Missing inventory sidecar file in object root: %s", sidecarName);
            return;
        }

        String sidecarContent = FileSystemUtils.readString(fs, sidecarName).trim();
        String[] parts = sidecarContent.split("\\s+", 2);
        if (parts.length < 1 || parts[0].isEmpty()) {
            logger.validationError(ErrorCode.E061, "Invalid sidecar file format in %s", sidecarName);
            return;
        }

        String expectedDigest = parts[0].trim();
        if (alg != null && alg.getStandardAlgorithmName() != null) {
            byte[] invBytes = FileSystemUtils.readAllBytes(fs, "inventory.json");
            String actualDigest = alg.calculateChecksum(invBytes);
            if (!expectedDigest.equalsIgnoreCase(actualDigest)) {
                logger.validationError(ErrorCode.E060, "Sidecar digest mismatch in %s: expected %s but calculated %s", sidecarName, expectedDigest, actualDigest);
            }
        }
    }

    private void checkVersionSequence(ReadOnlyFileSystem fs, Inventory inventory) throws IOException {
        Versions versions = inventory.getVersions();
        if (versions == null || versions.isEmpty()) {
            return;
        }

        List<VersionNumber> vNumbers = new ArrayList<>(versions.getVersionNumbers());
        Collections.sort(vNumbers);

        int expected = 1;
        for (VersionNumber vn : vNumbers) {
            if (vn.number() != expected) {
                logger.validationError(ErrorCode.E010, "Version directory sequence gap: expected v%d but found %s", expected, vn);
            }
            String vDir = vn.toString();
            if (!FileSystemUtils.exists(fs, vDir) || !FileSystemUtils.isDirectory(fs, vDir)) {
                logger.validationError(ErrorCode.E008, "Missing version directory on disk: %s", vDir);
            }
            expected++;
        }
    }

    private void checkManifestFilesAndChecksums(ReadOnlyFileSystem fs, Inventory inventory) throws IOException {
        Manifest manifest = inventory.getManifest();
        if (manifest == null) {
            return;
        }

        DigestAlgorithm primaryAlg = inventory.getDigestAlgorithm();
        Fixity fixity = inventory.getFixity();

        for (Map.Entry<String, List<String>> entry : manifest.getMap().entrySet()) {
            String expectedDigest = entry.getKey();
            List<String> paths = entry.getValue();

            for (String path : paths) {
                if (!FileSystemUtils.exists(fs, path)) {
                    logger.validationError(ErrorCode.E092, "Manifest file does not exist on disk: %s", path);
                    continue;
                }

                // Verify file content checksum if primary algorithm is supported
                if (primaryAlg != null && primaryAlg.getStandardAlgorithmName() != null) {
                    try (InputStream in = FileSystemUtils.openInputStream(fs, path)) {
                        byte[] bytes = in.readAllBytes();
                        String actualDigest = primaryAlg.calculateChecksum(bytes);
                        if (!expectedDigest.equalsIgnoreCase(actualDigest)) {
                            logger.validationError(ErrorCode.E092, "Digest mismatch for file %s: expected %s (%s) but calculated %s", path, expectedDigest, primaryAlg, actualDigest);
                        }
                    }
                }

                // Verify fixity checksums if configured
                if (fixity != null) {
                    Map<DigestAlgorithm, String> fixMap = fixity.getDigests(path);
                    for (Map.Entry<DigestAlgorithm, String> fixEntry : fixMap.entrySet()) {
                        DigestAlgorithm fa = fixEntry.getKey();
                        String expectedFix = fixEntry.getValue();
                        if (fa != null && fa.getStandardAlgorithmName() != null) {
                            try (InputStream in = FileSystemUtils.openInputStream(fs, path)) {
                                byte[] bytes = in.readAllBytes();
                                String actualFix = fa.calculateChecksum(bytes);
                                if (!expectedFix.equalsIgnoreCase(actualFix)) {
                                    logger.validationError(ErrorCode.E056, "Fixity digest mismatch for file %s (%s): expected %s but calculated %s", path, fa, expectedFix, actualFix);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
