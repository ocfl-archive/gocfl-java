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
package org.objectspace.gocfl.ocfl.extension;

import java.io.IOException;
import java.util.Map;

/**
 * Optional interface for extensions providing embedded default OCFL extension configuration templates
 * (analogous to {@code extension.DefaultConfigProvider} in {@code gocfl}).
 * <p>
 * Returned map keys must be forward-slash-separated relative paths rooted below {@code storageroot/}
 * and/or {@code object/}, for example:
 * <ul>
 *     <li>{@code storageroot/initial/config.json}</li>
 *     <li>{@code object/initial/config.json}</li>
 *     <li>{@code object/NNNN-metafile/config.json}</li>
 *     <li>{@code object/NNNN-metafile/gocfl-info-1.0.json}</li>
 * </ul>
 */
public interface DefaultConfigProvider {

    /**
     * Returns embedded default configuration files keyed by relative path under {@code storageroot/} or {@code object/}.
     *
     * @return map of relative template paths to raw UTF-8 file contents
     * @throws IOException if loading embedded default resources fails
     */
    Map<String, byte[]> getDefaultConfigs() throws IOException;
}
