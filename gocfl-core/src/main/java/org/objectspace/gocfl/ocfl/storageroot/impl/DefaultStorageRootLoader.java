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

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;

import java.io.IOException;

/**
 * Standard implementation of {@link StorageRootLoader}.
 * <p>
 * Inspects storage root directories for OCFL conformance files,
 * validates root layout configuration, and dynamically instantiates active
 * extensions and extension managers.
 */
public class DefaultStorageRootLoader implements StorageRootLoader {

    private StorageRoot storageRoot;
    private ExtensionFactory extensionFactory;
    private OcflLogger logger = OcflLogger.nop();

    /**
     * Constructs a new unattached {@code DefaultStorageRootLoader}.
     */
    public DefaultStorageRootLoader() {
    }

    /**
     * Constructs a new {@code DefaultStorageRootLoader} bound to the given {@link StorageRoot}.
     *
     * @param storageRoot the storage root to load
     */
    public DefaultStorageRootLoader(StorageRoot storageRoot) {
        this.storageRoot = storageRoot;
    }

    @Override
    public StorageRootLoader setStorageRoot(StorageRoot storageRoot) {
        this.storageRoot = storageRoot;
        return this;
    }

    @Override
    public StorageRootLoader setExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory;
        return this;
    }

    /**
     * Sets the {@link ExtensionFactory} for resolving storage root extensions.
     *
     * @param extensionFactory extension factory
     * @return this loader for chaining
     */
    public DefaultStorageRootLoader withExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory;
        return this;
    }

    /**
     * Sets the {@link OcflLogger} for capturing validation warnings and errors during loading.
     *
     * @param logger target logger
     * @return this loader for chaining
     */
    public DefaultStorageRootLoader withLogger(OcflLogger logger) {
        if (logger != null) {
            this.logger = logger;
        }
        return this;
    }

    @Override
    public void load() throws IOException {
        if (storageRoot == null) {
            throw new IllegalStateException("StorageRoot must be set before load()");
        }
        ReadOnlyFileSystem sourceFS = storageRoot.getReadFS();
        if (sourceFS == null) {
            throw new IOException("StorageRoot read filesystem is null");
        }

        // Check directory conformance declaration
        storageRoot.checkDirectory();

        // Load extensions if folder exists and factory is set
        if (FileSystemUtils.exists(sourceFS, "extensions") && FileSystemUtils.isDirectory(sourceFS, "extensions")) {
            ExtensionFactory factory = this.extensionFactory;
            if (factory == null && storageRoot instanceof AbstractStorageRoot asr) {
                factory = asr.getExtensionFactory();
            }
            if (factory != null) {
                ReadOnlyFileSystem extFS = FileSystemUtils.subRead(sourceFS, "extensions");
                try {
                    ExtensionManager manager = factory.loadExtensionManager(extFS);
                    if (manager != null) {
                        storageRoot.withExtensionManager(manager);
                    }
                } catch (Exception e) {
                    logger.validationError(ErrorCode.W000, "Error loading extensions from storage root: %s", e.getMessage());
                }
            }
        }
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
