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
package org.objectspace.gocfl.ocfl.extension.hook;

import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.IOException;

/**
 * Hook interface for extensions that customize object paths in storage roots (e.g. storage layouts).
 */
public interface ExtensionStorageRootPath extends Extension {

    String HOOK_NAME = "StorageRootPath";

    /**
     * Builds or transforms the storage root path for an object ID.
     *
     * @param storageRoot storage root reference
     * @param objectId    the object identifier
     * @return relative path in the storage root
     * @throws IOException if calculation fails
     */
    String buildStorageRootPath(Object storageRoot, String objectId) throws IOException;

    /**
     * Writes the {@code ocfl_layout.json} configuration to the storage root.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void writeLayout(ExtensionFileSystem fsys) throws IOException;
}
