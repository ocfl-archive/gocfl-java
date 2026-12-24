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

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Standard implementation of {@link Initializer} for bootstrapping new OCFL objects.
 * <p>
 * Writes the initial object root Namaste declaration (e.g. {@code 0=ocfl_object_1.1}),
 * initializes object extensions, and creates a clean starting {@link Inventory} with
 * configured primary digest and fixity checksum algorithms.
 */
public class DefaultObjectInitializer implements Initializer {

    private OcflObject object;
    private OcflLogger logger = OcflLogger.nop();

    /**
     * Constructs a new unattached {@code DefaultObjectInitializer}.
     */
    public DefaultObjectInitializer() {
    }

    /**
     * Constructs a new {@code DefaultObjectInitializer} bound to the given {@link OcflObject}.
     *
     * @param object the object to initialize
     */
    public DefaultObjectInitializer(OcflObject object) {
        this.object = object;
    }

    @Override
    public Initializer withObject(OcflObject object) {
        this.object = object;
        return this;
    }

    /**
     * Sets the {@link OcflLogger} for capturing initialization events.
     *
     * @param logger target logger
     * @return this initializer for chaining
     */
    public DefaultObjectInitializer withLogger(OcflLogger logger) {
        if (logger != null) {
            this.logger = logger;
        }
        return this;
    }

    @Override
    public void init(String id, DigestAlgorithm digestAlgorithm, List<DigestAlgorithm> fixityAlgorithms) throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set before init()");
        }
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Object ID must not be null or blank");
        }
        WritableFileSystem writeFS = object.getWriteFS();
        if (writeFS == null) {
            throw new IOException("OcflObject write filesystem is null");
        }

        // Check if directory already has files
        List<String> entries = FileSystemUtils.listEntries(writeFS, "");
        for (String entry : entries) {
            if (entry.startsWith("0=ocfl_object_")) {
                throw new IOException("Cannot initialize object: already contains conformance declaration " + entry);
            }
        }

        OcflVersion version = object.getVersion();
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }

        // 1. Write Object Conformance Declaration (0=ocfl_object_1.x)
        String conformanceFileName = version.getObjectNamasteFileName();
        String conformanceContent = version.getObjectNamasteContent() + "\n";
        FileSystemUtils.writeString(writeFS, conformanceFileName, conformanceContent);

        // 2. Initialize Extensions
        ExtensionManager extensionManager = object.getExtensionManager();
        if (extensionManager != null) {
            WritableFileSystem extFS = FileSystemUtils.subWrite(writeFS, "extensions");
            extensionManager.writeConfig(extFS);
        }

        // 3. Configure Digest and Fixity Algorithms
        DigestAlgorithm digest = digestAlgorithm != null ? digestAlgorithm : DigestAlgorithm.SHA512;
        Set<DigestAlgorithm> allowedFixities = new HashSet<>();
        allowedFixities.add(DigestAlgorithm.SHA512);
        allowedFixities.add(DigestAlgorithm.SHA256);
        allowedFixities.add(DigestAlgorithm.SHA1);
        allowedFixities.add(DigestAlgorithm.MD5);
        allowedFixities.add(DigestAlgorithm.BLAKE2B_512);

        if (extensionManager != null && extensionManager.getFixityDigests() != null) {
            allowedFixities.addAll(extensionManager.getFixityDigests());
        }

        List<DigestAlgorithm> effectiveFixities = new ArrayList<>();
        if (fixityAlgorithms != null && !fixityAlgorithms.isEmpty()) {
            for (DigestAlgorithm fa : fixityAlgorithms) {
                if (!allowedFixities.contains(fa)) {
                    throw new IOException("Forbidden digest algorithm for fixity: " + fa + ". Allowed algorithms: " + allowedFixities);
                }
                effectiveFixities.add(fa);
            }
        } else if (extensionManager != null && extensionManager.getFixityDigests() != null) {
            effectiveFixities.addAll(extensionManager.getFixityDigests());
        }

        // 4. Create Empty Initial Inventory
        Inventory newInventory = Inventory.create(id, version, digest);
        Fixity fixity = Fixity.create();
        for (DigestAlgorithm fa : effectiveFixities) {
            fixity.addAlgorithm(fa);
        }
        newInventory.setFixity(fixity);

        object.withInventory(newInventory);
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
