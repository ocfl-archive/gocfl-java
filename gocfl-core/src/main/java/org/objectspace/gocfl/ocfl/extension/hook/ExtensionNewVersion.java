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
 * Hook interface for extensions that can trigger and create additional object versions (e.g. migration extensions).
 */
public interface ExtensionNewVersion extends Extension {

    String HOOK_NAME = "Version";

    /**
     * Checks if this extension requires a new version to be created.
     *
     * @return {@code true} if a new version is required
     */
    boolean needNewVersion();

    /**
     * Executes the creation and population of the new version.
     *
     * @throws IOException if version creation fails
     */
    void doNewVersion() throws IOException;
}
