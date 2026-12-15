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
package org.objectspace.gocfl.ocfl.storageroot;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;

import java.io.Closeable;
import java.io.IOException;

/**
 * Loader interface responsible for reading, checking and loading an existing OCFL storage root
 * and configuring its {@link org.objectspace.gocfl.ocfl.extension.ExtensionManager}.
 */
public interface StorageRootLoader extends Closeable {

    /**
     * Reads the storage root configuration, detects version conformance, and loads extensions.
     *
     * @throws IOException if loading fails
     */
    void load() throws IOException;

    /**
     * Attaches the {@link StorageRoot} to be loaded.
     *
     * @param storageRoot target storage root
     * @return this loader for chaining
     */
    StorageRootLoader setStorageRoot(StorageRoot storageRoot);

    /**
     * Configures the {@link ExtensionFactory} used for loading extension managers.
     *
     * @param extensionFactory factory for extension instantiation
     * @return this loader for chaining
     */
    StorageRootLoader setExtensionFactory(ExtensionFactory extensionFactory);
}
