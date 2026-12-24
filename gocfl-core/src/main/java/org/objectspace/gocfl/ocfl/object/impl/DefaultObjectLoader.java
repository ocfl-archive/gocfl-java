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
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;

import java.io.IOException;

/**
 * Standard implementation of {@link Loader} for reading existing OCFL objects from virtual storage.
 * <p>
 * Reads the root {@code inventory.json} document, deserializes it into the appropriate
 * {@link Inventory} version representation, and dynamically initializes any active object extensions.
 */
public class DefaultObjectLoader implements Loader {

    private OcflObject object;
    private ExtensionFactory extensionFactory;
    private OcflLogger logger = OcflLogger.nop();
    private InventoryCache inventoryCache;

    /**
     * Constructs a new unattached {@code DefaultObjectLoader}.
     */
    public DefaultObjectLoader() {
    }

    /**
     * Constructs a new {@code DefaultObjectLoader} bound to the given {@link OcflObject}.
     *
     * @param object the object to load
     */
    public DefaultObjectLoader(OcflObject object) {
        this.object = object;
    }

    @Override
    public Loader withObject(OcflObject object) {
        this.object = object;
        return this;
    }

    @Override
    public ReadOnlyFileSystem getFS() {
        return object != null ? object.getReadFS() : null;
    }

    @Override
    public Loader setExtensionFactory(ExtensionFactory factory) {
        this.extensionFactory = factory;
        return this;
    }

    /**
     * Sets the {@link ExtensionFactory} for resolving object extensions.
     *
     * @param factory extension factory
     * @return this loader for chaining
     */
    public DefaultObjectLoader withExtensionFactory(ExtensionFactory factory) {
        this.extensionFactory = factory;
        return this;
    }

    /**
     * Sets the {@link OcflLogger} for capturing validation warnings and errors during loading.
     *
     * @param logger target logger
     * @return this loader for chaining
     */
    public DefaultObjectLoader withLogger(OcflLogger logger) {
        if (logger != null) {
            this.logger = logger;
        }
        return this;
    }

    /**
     * Sets an optional {@link InventoryCache} to populate upon reading the root inventory.
     *
     * @param inventoryCache inventory cache
     * @return this loader for chaining
     */
    public DefaultObjectLoader withInventoryCache(InventoryCache inventoryCache) {
        this.inventoryCache = inventoryCache;
        return this;
    }

    @Override
    public void load() throws IOException {
        if (object == null) {
            throw new IllegalStateException("OcflObject must be set before load()");
        }
        ReadOnlyFileSystem readFS = object.getReadFS();
        if (readFS == null) {
            throw new IOException("OcflObject read filesystem is null");
        }

        // 1. Load Extension Manager if extensions folder exists
        if (FileSystemUtils.exists(readFS, "extensions") && FileSystemUtils.isDirectory(readFS, "extensions")) {
            ExtensionFactory factory = this.extensionFactory;
            if (factory == null && object instanceof AbstractOcflObject aoo) {
                factory = aoo.getExtensionFactory();
            }
            if (factory != null) {
                ReadOnlyFileSystem extFS = FileSystemUtils.subRead(readFS, "extensions");
                try {
                    ExtensionManager manager = factory.loadExtensionManager(extFS);
                    if (manager != null) {
                        object.withExtensionManager(manager);
                    }
                } catch (Exception e) {
                    logger.validationError(ErrorCode.W000, "Error loading extensions from object: %s", e.getMessage());
                }
            }
        }

        // 2. Load Root Inventory (inventory.json)
        String inventoryPath = findInventoryPath(readFS);
        if (!FileSystemUtils.exists(readFS, inventoryPath)) {
            throw new IOException("Cannot find inventory file at '" + inventoryPath + "' in object root");
        }

        String inventoryJson = FileSystemUtils.readString(readFS, inventoryPath);
        Inventory inventory = Inventory.deserialize(inventoryJson);
        object.withInventory(inventory);
        if (inventoryCache != null && inventory != null) {
            inventoryCache.put(inventory);
        }
    }

    private String findInventoryPath(ReadOnlyFileSystem fs) throws IOException {
        if (FileSystemUtils.exists(fs, "inventory.json")) {
            return "inventory.json";
        }
        // Fallback for OCFL 2.0 or nested root lookups: check latest version directory
        for (int v = 100; v >= 1; v--) {
            String vDir = "v" + v;
            if (FileSystemUtils.exists(fs, vDir) && FileSystemUtils.isDirectory(fs, vDir) && FileSystemUtils.exists(fs, vDir + "/inventory.json")) {
                return vDir + "/inventory.json";
            }
        }
        return "inventory.json";
    }

    @Override
    public void close() throws IOException {
        // No-op
    }
}
