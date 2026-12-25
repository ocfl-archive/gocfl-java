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

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonNode;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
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
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Standard implementation of {@link Validator} verifying OCFL object conformance rules,
 * namaste declarations, version sequences, manifest-to-disk consistency, and checksum fixities.
 */
public class DefaultObjectValidator implements Validator {

    private static final Pattern VERSION_DIR_PATTERN = Pattern.compile("^v([1-9]\\d*|0+[1-9]\\d*)$");
    private static final Pattern RFC3339_CREATED_PATTERN = Pattern.compile(
            "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?(?:Z|[+-]\\d{2}:\\d{2})$"
    );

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
        byte[] rootInvBytes = FileSystemUtils.exists(readFS, "inventory.json")
                ? FileSystemUtils.readAllBytes(readFS, "inventory.json")
                : null;
        if (rootInvBytes != null) {
            validateRawInventoryJson(rootInvBytes, "inventory.json");
        }
        checkRootInventoryAndSidecar(readFS, inventory, rootInvBytes);
        inventory.validate(logger);

        // 4. Check Version Directories Sequence & Unlisted Version Directories on Disk
        checkVersionSequence(readFS, inventory);

        // 5. Verify Manifest Files on Disk and Checksums
        checkManifestFilesAndChecksums(readFS, inventory);

        // 6. Check for extra files in content directories not listed in manifest (E023)
        checkExtraContentFiles(readFS, inventory);

        // 7. Check historical version inventories (E023, E037, E040, E060, E061, E064, E066, E092, E103)
        checkVersionInventories(readFS, inventory, rootInvBytes);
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

    private void checkRootInventoryAndSidecar(ReadOnlyFileSystem fs, Inventory inventory, byte[] rootInvBytes) throws IOException {
        if (rootInvBytes == null) {
            logger.validationError(ErrorCode.E063, "Missing inventory.json in object root");
            return;
        }
        checkSidecar(fs, "", inventory, rootInvBytes);
    }

    private void checkSidecar(ReadOnlyFileSystem fs, String dirPrefix, Inventory inventory, byte[] invBytes) throws IOException {
        DigestAlgorithm alg = inventory.getDigestAlgorithm();
        String sidecarBase = "inventory.json." + (alg != null ? alg.getIdentifier() : "sha512");
        String sidecarPath = dirPrefix.isEmpty() ? sidecarBase : dirPrefix + "/" + sidecarBase;
        if (!FileSystemUtils.exists(fs, sidecarPath)) {
            logger.validationError(ErrorCode.E058, "Missing inventory sidecar file: %s", sidecarPath);
            return;
        }

        String sidecarContent = FileSystemUtils.readString(fs, sidecarPath).trim();
        String[] parts = sidecarContent.split("\\s+");
        if (parts.length != 2 || parts[0].isEmpty() || !"inventory.json".equals(parts[1])) {
            logger.validationError(ErrorCode.E061, "Invalid sidecar file format in %s", sidecarPath);
            return;
        }

        String expectedDigest = parts[0].trim();
        if (alg != null && alg.getStandardAlgorithmName() != null) {
            String actualDigest = alg.calculateChecksum(invBytes);
            if (!expectedDigest.equalsIgnoreCase(actualDigest)) {
                logger.validationError(ErrorCode.E060, "Sidecar digest mismatch in %s: expected %s but calculated %s", sidecarPath, expectedDigest, actualDigest);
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

        // Check for version directories on disk that are not in root inventory (E046)
        List<String> rootEntries = FileSystemUtils.listEntries(fs, "");
        for (String entry : rootEntries) {
            if (FileSystemUtils.isDirectory(fs, entry) && VERSION_DIR_PATTERN.matcher(entry).matches()) {
                try {
                    VersionNumber diskVn = VersionNumber.from(entry);
                    if (!versions.hasVersion(diskVn)) {
                        logger.validationError(ErrorCode.E046, "Version directory '%s' on disk is not present in root inventory", entry);
                    }
                } catch (IllegalArgumentException ignored) {
                    // Handled elsewhere as invalid version dir
                }
            }
        }
    }

    private void validateRawInventoryJson(byte[] rawJson, String label) {
        // 1. Check duplicate keys (case-insensitive) in manifest, fixity.<alg>, and versions.<v>.state
        checkDuplicateDigestKeys(rawJson, label);

        // 2. Parse JsonNode for structural checks that typed deserialization may normalize/drop
        JsonNode root;
        try {
            root = Inventory.OBJECT_MAPPER.readTree(rawJson);
        } catch (IOException e) {
            logger.validationError(ErrorCode.E033, "Failed to parse JSON in %s: %s", label, e.getMessage());
            return;
        }
        if (root == null || !root.isObject()) {
            logger.validationError(ErrorCode.E033, "Inventory root must be a JSON object in %s", label);
            return;
        }

        // Required top-level fields
        if (!root.hasNonNull("head") || root.get("head").asText("").isBlank()) {
            logger.validationError(ErrorCode.E036, "Missing required 'head' field in %s", label);
        }
        if (!root.hasNonNull("manifest") || !root.get("manifest").isObject()) {
            logger.validationError(ErrorCode.E041, "Missing required 'manifest' object in %s", label);
        }
        if (!root.hasNonNull("versions") || !root.get("versions").isObject()) {
            logger.validationError(ErrorCode.E041, "Missing required 'versions' object in %s", label);
        }

        // Collect raw (case-sensitive) manifest keys for E050 check
        Set<String> rawManifestKeys = new HashSet<>();
        Map<String, String> lowerToRawManifest = new HashMap<>();
        JsonNode manifestNode = root.get("manifest");
        if (manifestNode != null && manifestNode.isObject()) {
            Iterator<String> it = manifestNode.fieldNames();
            while (it.hasNext()) {
                String k = it.next();
                rawManifestKeys.add(k);
                lowerToRawManifest.putIfAbsent(k.toLowerCase(Locale.ROOT), k);
            }
        }

        // Validate each version block in raw JSON
        JsonNode versionsNode = root.get("versions");
        if (versionsNode != null && versionsNode.isObject()) {
            Iterator<Map.Entry<String, JsonNode>> vIt = versionsNode.fields();
            while (vIt.hasNext()) {
                Map.Entry<String, JsonNode> vEntry = vIt.next();
                String vName = vEntry.getKey();
                JsonNode vNode = vEntry.getValue();
                if (vNode == null || !vNode.isObject()) {
                    continue;
                }

                // RFC 3339 created timestamp check (must include seconds and timezone offset) (E049)
                JsonNode createdNode = vNode.get("created");
                if (createdNode == null || !createdNode.isTextual()) {
                    logger.validationError(ErrorCode.E049, "Missing or non-string 'created' timestamp in %s version %s", label, vName);
                } else {
                    String createdText = createdNode.asText().trim();
                    if (!RFC3339_CREATED_PATTERN.matcher(createdText).matches()) {
                        logger.validationError(ErrorCode.E049, "Invalid RFC 3339 'created' timestamp '%s' in %s version %s", createdText, label, vName);
                    }
                }

                // Case-exact state digest match against manifest keys (E050)
                JsonNode stateNode = vNode.get("state");
                if (stateNode != null && stateNode.isObject()) {
                    Iterator<String> sIt = stateNode.fieldNames();
                    while (sIt.hasNext()) {
                        String stateDigest = sIt.next();
                        if (!rawManifestKeys.contains(stateDigest)
                                && lowerToRawManifest.containsKey(stateDigest.toLowerCase(Locale.ROOT))) {
                            logger.validationError(ErrorCode.E050,
                                    "State digest case mismatch in %s version %s: '%s' does not match manifest key '%s'",
                                    label, vName, stateDigest, lowerToRawManifest.get(stateDigest.toLowerCase(Locale.ROOT)));
                        }
                    }
                }
            }
        }
    }

    private void checkDuplicateDigestKeys(byte[] rawJson, String label) {
        JsonFactory factory = Inventory.OBJECT_MAPPER.getFactory();
        try (JsonParser p = factory.createParser(rawJson)) {
            Deque<String> pathStack = new ArrayDeque<>();
            Deque<Set<String>> keyStack = new ArrayDeque<>();
            String pendingField = null;
            int depth = 0;

            JsonToken token;
            while ((token = p.nextToken()) != null) {
                switch (token) {
                    case START_OBJECT -> {
                        depth++;
                        String currentKey = pendingField != null ? pendingField : "";
                        pathStack.push(currentKey);
                        keyStack.push(new HashSet<>());
                        pendingField = null;
                    }
                    case END_OBJECT -> {
                        depth--;
                        if (!pathStack.isEmpty()) pathStack.pop();
                        if (!keyStack.isEmpty()) keyStack.pop();
                        pendingField = null;
                    }
                    case FIELD_NAME -> {
                        String name = p.currentName();
                        pendingField = name;
                        Set<String> seen = keyStack.peek();
                        if (seen != null && name != null) {
                            String lower = name.toLowerCase(Locale.ROOT);
                            if (isManifestObject(pathStack, depth)) {
                                if (!seen.add(lower)) {
                                    logger.validationError(ErrorCode.E096, "Duplicate digest key (case-insensitive) in manifest of %s: %s", label, name);
                                }
                            } else if (isFixityAlgObject(pathStack, depth)) {
                                if (!seen.add(lower)) {
                                    logger.validationError(ErrorCode.E097, "Duplicate digest key (case-insensitive) in fixity of %s: %s", label, name);
                                }
                            } else if (isStateObject(pathStack, depth)) {
                                if (!seen.add(lower)) {
                                    logger.validationError(ErrorCode.E095, "Duplicate digest key (case-insensitive) in state of %s: %s", label, name);
                                }
                            }
                        }
                    }
                    default -> {
                        // Reset pendingField only when entering scalar/array value directly
                    }
                }
            }
        } catch (IOException e) {
            // Structural parse error is reported in validateRawInventoryJson
        }
    }

    private static boolean isManifestObject(Deque<String> stack, int depth) {
        return depth == 2 && "manifest".equals(stack.peek());
    }

    private static boolean isFixityAlgObject(Deque<String> stack, int depth) {
        if (depth != 3) {
            return false;
        }
        Iterator<String> it = stack.iterator();
        it.next(); // alg name
        return it.hasNext() && "fixity".equals(it.next());
    }

    private static boolean isStateObject(Deque<String> stack, int depth) {
        if (depth != 4) {
            return false;
        }
        Iterator<String> it = stack.iterator();
        String top = it.next(); // "state"
        if (!"state".equals(top) || !it.hasNext()) {
            return false;
        }
        it.next(); // version name
        return it.hasNext() && "versions".equals(it.next());
    }

    private void checkExtraContentFiles(ReadOnlyFileSystem fs, Inventory inventory) throws IOException {
        Manifest manifest = inventory.getManifest();
        if (manifest == null) {
            return;
        }
        Set<String> manifestFiles = new HashSet<>(manifest.getFilesFlat());
        String contentDir = inventory.getRealContentDir();

        List<String> rootEntries = FileSystemUtils.listEntries(fs, "");
        for (String entry : rootEntries) {
            if (!FileSystemUtils.isDirectory(fs, entry) || !VERSION_DIR_PATTERN.matcher(entry).matches()) {
                continue;
            }
            String vContentPath = entry + "/" + contentDir;
            if (!FileSystemUtils.exists(fs, vContentPath) || !FileSystemUtils.isDirectory(fs, vContentPath)) {
                continue;
            }
            List<String> diskFiles = new ArrayList<>();
            collectFilesRecursively(fs, vContentPath, diskFiles);
            for (String filePath : diskFiles) {
                if (!manifestFiles.contains(filePath)) {
                    logger.validationError(ErrorCode.E023, "File in content directory is not listed in manifest: %s", filePath);
                }
            }
        }
    }

    private void collectFilesRecursively(ReadOnlyFileSystem fs, String dirPath, List<String> out) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(fs, dirPath);
        for (String name : entries) {
            String fullPath = dirPath + "/" + name;
            if (FileSystemUtils.isDirectory(fs, fullPath)) {
                collectFilesRecursively(fs, fullPath, out);
            } else {
                out.add(fullPath);
            }
        }
    }

    private void checkVersionInventories(ReadOnlyFileSystem fs, Inventory rootInv, byte[] rootInvBytes) throws IOException {
        Versions versions = rootInv.getVersions();
        if (versions == null || versions.isEmpty()) {
            return;
        }

        List<VersionNumber> vNumbers = new ArrayList<>(versions.getVersionNumbers());
        Collections.sort(vNumbers);
        VersionNumber headVn = rootInv.getHead();
        InventorySpec prevSpec = null;

        for (VersionNumber vn : vNumbers) {
            String vDir = vn.text();
            String vInvPath = vDir + "/inventory.json";
            if (!FileSystemUtils.exists(fs, vInvPath)) {
                // Missing version inventory is a warning (W010), not an error
                continue;
            }

            byte[] vInvBytes = FileSystemUtils.readAllBytes(fs, vInvPath);

            // E064: root inventory must be byte-identical to head version inventory
            if (headVn != null && headVn.equals(vn) && rootInvBytes != null && !Arrays.equals(rootInvBytes, vInvBytes)) {
                logger.validationError(ErrorCode.E064, "Root inventory.json differs from latest version inventory %s", vInvPath);
            }

            // Raw JSON checks on version inventory
            validateRawInventoryJson(vInvBytes, vInvPath);

            Inventory vInv;
            try {
                vInv = Inventory.fromJson(vInvBytes);
            } catch (Exception e) {
                logger.validationError(ErrorCode.E033, "Failed to parse version inventory %s: %s", vInvPath, e.getMessage());
                continue;
            }

            // Sidecar check on version inventory (E058, E060, E061)
            checkSidecar(fs, vDir, vInv, vInvBytes);

            // Skip redundant full re-validation of head inventory when byte-identical to root
            boolean sameAsRoot = headVn != null && headVn.equals(vn) && rootInvBytes != null && Arrays.equals(rootInvBytes, vInvBytes);
            if (!sameAsRoot) {
                vInv.validate(logger);
            }

            // E037: consistent id across versions
            if (!Objects.equals(rootInv.getId(), vInv.getId())) {
                logger.validationError(ErrorCode.E037,
                        "Inconsistent object 'id' in %s: expected '%s' but found '%s'",
                        vInvPath, rootInv.getId(), vInv.getId());
            }

            // E040: head in version inventory must match version directory
            if (vInv.getHead() == null || !vInv.getHead().equals(vn)) {
                logger.validationError(ErrorCode.E040,
                        "Inventory 'head' (%s) in %s does not match version directory '%s'",
                        vInv.getHead(), vInvPath, vDir);
            }

            // E103: OCFL spec version must not downgrade across versions
            InventorySpec curSpec = vInv.getSpec();
            if (curSpec != null) {
                if (prevSpec != null && specRank(curSpec) < specRank(prevSpec)) {
                    logger.validationError(ErrorCode.E103,
                            "OCFL specification version downgraded in %s: %s is older than %s",
                            vInvPath, curSpec, prevSpec);
                }
                InventorySpec rootSpec = rootInv.getSpec();
                if (rootSpec != null && specRank(curSpec) > specRank(rootSpec)) {
                    logger.validationError(ErrorCode.E103,
                            "OCFL specification version in %s (%s) is newer than root inventory (%s)",
                            vInvPath, curSpec, rootSpec);
                }
                prevSpec = curSpec;
            }

            if (sameAsRoot) {
                continue;
            }

            boolean sameAlg = vInv.getDigestAlgorithm() == rootInv.getDigestAlgorithm();

            // E092: verify manifest file checksums for historical inventory when digest algorithm differs from root
            if (!sameAlg && vInv.getManifest() != null && vInv.getDigestAlgorithm() != null) {
                DigestAlgorithm vAlg = vInv.getDigestAlgorithm();
                for (Map.Entry<String, List<String>> mEntry : vInv.getManifest().getMap().entrySet()) {
                    String expectedDigest = mEntry.getKey();
                    for (String path : mEntry.getValue()) {
                        if (!FileSystemUtils.exists(fs, path)) {
                            logger.validationError(ErrorCode.E092, "Manifest file in %s does not exist on disk: %s", vInvPath, path);
                            continue;
                        }
                        try (InputStream in = FileSystemUtils.openInputStream(fs, path)) {
                            String actualDigest = vAlg.calculateChecksum(in.readAllBytes());
                            if (!expectedDigest.equalsIgnoreCase(actualDigest)) {
                                logger.validationError(ErrorCode.E092,
                                        "Digest mismatch in %s for file %s: expected %s (%s) but calculated %s",
                                        vInvPath, path, expectedDigest, vAlg, actualDigest);
                            }
                        }
                    }
                }
            }

            // E023: every file from v1..vn listed in root manifest should be present in version inventory manifest
            if (rootInv.getManifest() != null && vInv.getManifest() != null) {
                Set<String> vManifestFiles = new HashSet<>(vInv.getManifest().getFilesFlat());
                for (String rootPath : rootInv.getManifest().getFilesFlat()) {
                    String[] segs = rootPath.split("/");
                    if (segs.length >= 2 && VersionNumber.isValidVersionNumber(segs[0])) {
                        VersionNumber fileVn = VersionNumber.from(segs[0]);
                        if (fileVn.compareTo(vn) <= 0 && !vManifestFiles.contains(rootPath)) {
                            logger.validationError(ErrorCode.E023,
                                    "Manifest in %s is missing file '%s' present in root manifest for version <= %s",
                                    vInvPath, rootPath, vDir);
                        }
                    }
                }
            }

            // E066: version state consistency with root inventory
            if (vInv.getVersions() != null) {
                for (Map.Entry<VersionNumber, Version> entry : vInv.getVersions().getMap().entrySet()) {
                    VersionNumber curVn = entry.getKey();
                    Version vVersion = entry.getValue();
                    Version rootVersion = versions.getVersion(curVn);
                    if (rootVersion == null) {
                        logger.validationError(ErrorCode.E066,
                                "Version %s in %s does not exist in root inventory", curVn.text(), vInvPath);
                        continue;
                    }
                    if (sameAlg) {
                        if (!statesEqual(vVersion.getState(), rootVersion.getState())) {
                            logger.validationError(ErrorCode.E066,
                                    "Version %s state in %s differs from root inventory", curVn.text(), vInvPath);
                        }
                    } else {
                        if (!logicalToPhysicalEqual(vVersion.getState(), vInv.getManifest(),
                                rootVersion.getState(), rootInv.getManifest())) {
                            logger.validationError(ErrorCode.E066,
                                    "Version %s state in %s (algorithm %s) differs from root inventory (algorithm %s)",
                                    curVn.text(), vInvPath, vInv.getDigestAlgorithm(), rootInv.getDigestAlgorithm());
                        }
                    }
                }
            }
        }
    }

    private static int specRank(InventorySpec spec) {
        return switch (spec) {
            case SPEC_1_0 -> 10;
            case SPEC_1_1 -> 11;
            case SPEC_2_0 -> 20;
        };
    }

    private static boolean statesEqual(State a, State b) {
        Map<String, Set<String>> mapA = normalizeStateMap(a);
        Map<String, Set<String>> mapB = normalizeStateMap(b);
        return mapA.equals(mapB);
    }

    private static Map<String, Set<String>> normalizeStateMap(State state) {
        Map<String, Set<String>> out = new HashMap<>();
        if (state != null) {
            state.getMap().forEach((digest, paths) ->
                    out.put(digest.trim().toLowerCase(Locale.ROOT), new HashSet<>(paths)));
        }
        return out;
    }

    private static boolean logicalToPhysicalEqual(State stateA, Manifest manifestA, State stateB, Manifest manifestB) {
        Map<String, Set<String>> mapA = buildLogicalToPhysicalMap(stateA, manifestA);
        Map<String, Set<String>> mapB = buildLogicalToPhysicalMap(stateB, manifestB);
        return mapA.equals(mapB);
    }

    private static Map<String, Set<String>> buildLogicalToPhysicalMap(State state, Manifest manifest) {
        Map<String, Set<String>> out = new HashMap<>();
        if (state == null || manifest == null) {
            return out;
        }
        state.getMap().forEach((digest, logicalPaths) -> {
            Set<String> phys = new HashSet<>(manifest.getFiles(digest));
            for (String logical : logicalPaths) {
                out.put(logical, phys);
            }
        });
        return out;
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
