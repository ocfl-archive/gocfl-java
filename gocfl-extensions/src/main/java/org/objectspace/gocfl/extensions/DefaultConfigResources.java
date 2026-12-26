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

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Helper for loading embedded default OCFL extension configuration templates from classpath resources.
 */
public final class DefaultConfigResources {

    private static final String BASE = "/org/objectspace/gocfl/extensions/defaults/";

    private DefaultConfigResources() {
    }

    /**
     * Loads the given relative resource paths under {@code defaults/} into a map keyed by relative path.
     *
     * @param relativePaths forward-slash-separated paths relative to {@code defaults/}
     * @return map of relative paths to raw UTF-8 file contents
     * @throws IOException if any referenced resource is missing or cannot be read
     */
    public static Map<String, byte[]> load(String... relativePaths) throws IOException {
        Map<String, byte[]> result = new LinkedHashMap<>();
        for (String rel : relativePaths) {
            String fullPath = BASE + rel;
            try (InputStream in = DefaultConfigResources.class.getResourceAsStream(fullPath)) {
                if (in == null) {
                    throw new IOException("Embedded default config resource not found: " + fullPath);
                }
                result.put(rel, in.readAllBytes());
            }
        }
        return result;
    }
}
