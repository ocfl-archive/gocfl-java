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
package org.objectspace.gocfl.ocfl.object;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.Closeable;
import java.io.IOException;

/**
 * Interface for loading an existing OCFL object, resolving root inventory and extensions.
 */
public interface Loader extends Closeable {

    /**
     * Loads the object inventory, extensions, and version structure.
     *
     * @throws IOException if loading fails
     */
    void load() throws IOException;

    /**
     * Sets the {@link OcflObject} to load.
     *
     * @param object target object
     * @return this loader
     */
    Loader withObject(OcflObject object);

    /**
     * Returns the underlying virtual filesystem.
     *
     * @return virtual filesystem
     */
    ExtensionFileSystem getFS();

    /**
     * Sets the {@link ExtensionFactory} for extension loading.
     *
     * @param factory extension factory
     * @return this loader
     */
    Loader setExtensionFactory(ExtensionFactory factory);
}
