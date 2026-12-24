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
package org.objectspace.gocfl.ocfl.storageroot.impl;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.util.List;

/**
 * Standard implementation of {@link StorageRootInitializer}.
 * <p>
 * Handles the creation of root Namaste markers (e.g. {@code 0=ocfl_1.1}),
 * writing of embedded OCFL specification documents, and initialization
 * of storage root extension configurations and layout mappings.
 */
public class DefaultStorageRootInitializer implements StorageRootInitializer {

    private StorageRoot storageRoot;

    /**
     * Constructs a new unattached {@code DefaultStorageRootInitializer}.
     */
    public DefaultStorageRootInitializer() {
    }

    /**
     * Constructs a new {@code DefaultStorageRootInitializer} bound to the specified {@link StorageRoot}.
     *
     * @param storageRoot the storage root to initialize
     */
    public DefaultStorageRootInitializer(StorageRoot storageRoot) {
        this.storageRoot = storageRoot;
    }

    @Override
    public StorageRootInitializer setStorageRoot(StorageRoot storageRoot) {
        this.storageRoot = storageRoot;
        return this;
    }

    @Override
    public void init() throws IOException {
        if (storageRoot == null) {
            throw new IllegalStateException("StorageRoot must be set before init()");
        }
        WritableFileSystem writeFS = storageRoot.getWriteFS();
        if (writeFS == null) {
            throw new IOException("StorageRoot write filesystem is null");
        }

        // Check if directory is empty or only contains non-conflicting entries
        List<String> entries = FileSystemUtils.listEntries(writeFS, "");
        if (!entries.isEmpty()) {
            // Check if it already has root conformance declaration
            for (String entry : entries) {
                if (entry.startsWith("0=ocfl_")) {
                    throw new IOException("Cannot initialize storage root: already contains " + entry);
                }
            }
        }

        OcflVersion version = storageRoot.getVersion();
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }

        // 1. Write Root Conformance Declaration: 0=ocfl_1.x
        String conformanceFileName = version.getStorageRootNamasteFileName();
        String conformanceContent = version.getStorageRootNamasteContent() + "\n";
        FileSystemUtils.writeString(writeFS, conformanceFileName, conformanceContent);

        // 2. Initialize Extensions & Store Root Layout
        ExtensionManager extensionManager = storageRoot.getExtensionManager();
        if (extensionManager != null) {
            WritableFileSystem extFS = FileSystemUtils.subWrite(writeFS, "extensions");
            extensionManager.writeConfig(extFS);
            extensionManager.storeRootLayout(writeFS);
        }

        // 3. Write OCFL specification document if available
        String specContent = version.getSpec().orElse(null);
        if (specContent != null && !specContent.isBlank()) {
            String specFileName = "ocfl_spec_" + version.getVersion() + ".md";
            FileSystemUtils.writeString(writeFS, specFileName, specContent);
        }

        storageRoot.setModified();
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
