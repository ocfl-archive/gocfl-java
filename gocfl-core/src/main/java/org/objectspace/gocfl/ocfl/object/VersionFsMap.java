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

import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.Closeable;
import java.io.IOException;

/**
 * Interface for mapping and accessing virtual filesystems of specific object versions.
 * <p>
 * Handles standard directory-based versions (OCFL 1.x) as well as archive-based version folders (e.g. zip in OCFL 2.0).
 */
public interface VersionFsMap extends Closeable {

    /**
     * Sets the base object virtual filesystem.
     *
     * @param baseFS base filesystem
     * @return this instance
     */
    VersionFsMap withBaseFS(ExtensionFileSystem baseFS);

    /**
     * Obtains the virtual filesystem rooted at the specified version directory.
     *
     * @param version version folder name (e.g. "v1", "v2")
     * @return version virtual filesystem
     * @throws IOException if resolution fails
     */
    ExtensionFileSystem getVersionFS(String version) throws IOException;
}
