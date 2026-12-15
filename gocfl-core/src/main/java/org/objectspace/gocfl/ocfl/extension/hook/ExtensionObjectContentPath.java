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

import java.io.IOException;

/**
 * Hook interface for extensions that manipulate the physical path of files within an object version content directory.
 */
public interface ExtensionObjectContentPath extends Extension {

    String HOOK_NAME = "ObjectContentPath";

    /**
     * Builds or transforms the manifest content path for an object file.
     *
     * @param originalPath original logical file path
     * @param area         content area name (or empty/null)
     * @return transformed manifest path
     * @throws IOException if calculation fails
     */
    String buildObjectManifestPath(String originalPath, String area) throws IOException;
}
