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
import java.util.Map;

/**
 * Hook interface for extensions providing technical or domain metadata for objects or files.
 */
public interface ExtensionMetadata extends Extension {

    String HOOK_NAME = "Metadata";

    /**
     * Extracts and returns metadata maps provided by this extension.
     *
     * @param fsys   virtual file system of the object or storage root
     * @param object object reference
     * @return map of metadata key to metadata object
     * @throws IOException if extraction fails
     */
    Map<String, Object> getMetadata(ExtensionFileSystem fsys, Object object) throws IOException;
}
