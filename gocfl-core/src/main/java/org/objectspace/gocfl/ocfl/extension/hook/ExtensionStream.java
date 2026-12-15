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
import java.io.InputStream;

/**
 * Hook interface for extensions processing data streams on-the-fly.
 */
public interface ExtensionStream extends Extension {

    String HOOK_NAME = "Stream";

    /**
     * Streams object or content data to the extension.
     *
     * @param stream input stream of data
     * @throws IOException if streaming fails
     */
    void streamObject(InputStream stream) throws IOException;
}
