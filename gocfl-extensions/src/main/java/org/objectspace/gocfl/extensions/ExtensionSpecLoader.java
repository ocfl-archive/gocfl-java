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
package org.objectspace.gocfl.extensions;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Utility for loading embedded specification markdown documents from resources.
 *
 * @author Juergen Enge
 */
public final class ExtensionSpecLoader {

    private ExtensionSpecLoader() {
    }

    /**
     * Loads the markdown specification document for the specified resource name.
     *
     * @param fileName specification file name (e.g. {@code "0001-digest-algorithms.md"})
     * @return markdown content or empty string if not found
     */
    public static String loadSpec(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "";
        }
        try {
            String path = "/org/objectspace/gocfl/extensions/specs/" + fileName;
            InputStream in = ExtensionSpecLoader.class.getResourceAsStream(path);
            if (in != null) {
                try (in) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
