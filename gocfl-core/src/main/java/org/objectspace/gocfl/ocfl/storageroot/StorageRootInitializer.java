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

import java.io.Closeable;
import java.io.IOException;

/**
 * Initializer interface responsible for creating and bootstrapping a new OCFL storage root directory,
 * writing conformance declarations (e.g. {@code 0=ocfl_1.1}), writing specification documents,
 * and initializing extension configurations and storage layout.
 */
public interface StorageRootInitializer extends Closeable {

    /**
     * Initializes the storage root directory structure, conformance file, extensions, and layout.
     *
     * @throws IOException if initialization fails
     */
    void init() throws IOException;

    /**
     * Attaches the {@link StorageRoot} to be initialized.
     *
     * @param storageRoot target storage root
     * @return this initializer for chaining
     */
    StorageRootInitializer setStorageRoot(StorageRoot storageRoot);
}
