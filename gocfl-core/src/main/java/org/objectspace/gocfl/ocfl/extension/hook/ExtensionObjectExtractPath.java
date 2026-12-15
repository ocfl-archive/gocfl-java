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
 * Hook interface for extensions that manipulate external extraction paths.
 */
public interface ExtensionObjectExtractPath extends Extension {

    String HOOK_NAME = "ObjectExtractPath";

    /**
     * Builds or transforms the extraction destination path for a content file.
     *
     * @param originalPath original relative file path
     * @param area         content area name (or empty/null)
     * @return transformed extract path
     * @throws IOException if calculation fails
     */
    String buildObjectExtractPath(String originalPath, String area) throws IOException;
}
