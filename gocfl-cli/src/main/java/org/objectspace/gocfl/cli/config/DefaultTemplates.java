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
package org.objectspace.gocfl.cli.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Utility for loading and extracting embedded GOCFL default configuration and extension templates.
 *
 * @author Juergen Enge
 */
public final class DefaultTemplates {

    private static final String RESOURCE_PREFIX = "/org/objectspace/gocfl/cli/";

    /**
     * Relative paths of all embedded default extension configuration templates.
     */
    public static final List<String> EXTENSION_TEMPLATES = List.of(
            "object/0001-digest-algorithms/config.json",
            "object/0011-direct-clean-path-layout/config.json",
            "object/initial/config.json",
            "object/NNNN-filesystem/config.json",
            "object/NNNN-gocfl-extension-manager/config.json",
            "object/NNNN-indexer/config.json",
            "object/NNNN-metafile/config.json",
            "object/NNNN-metafile/gocfl-info-1.0.json",
            "object/NNNN-ro-crate/config.json",
            "object/NNNN-thumbnail/config.json",
            "storageroot/0006-flat-omit-prefix-storage-layout/config.json",
            "storageroot/initial/config.json",
            "storageroot/NNNN-direct-clean-path-layout/config.json",
            "storageroot/NNNN-direct-path-layout/config.json",
            "storageroot/NNNN-gocfl-extension-manager/config.json"
    );

    /**
     * Relative paths of all embedded helper scripts.
     */
    public static final List<String> SCRIPT_TEMPLATES = List.of(
            "pdf2thumb.ps1",
            "pdf2thumb.sh",
            "video2thumb.ps1",
            "video2thumb.sh"
    );

    private DefaultTemplates() {}

    /**
     * Loads the embedded default TOML configuration as string.
     *
     * @return default TOML content
     * @throws IOException if the resource cannot be loaded
     */
    public static String loadDefaultToml() throws IOException {
        try (InputStream in = DefaultTemplates.class.getResourceAsStream(RESOURCE_PREFIX + "default.toml")) {
            if (in == null) {
                throw new IOException("Embedded resource not found: " + RESOURCE_PREFIX + "default.toml");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Extracts all embedded default extension templates to the specified target directory.
     *
     * @param targetDirectory base directory for extensions (e.g. {@code ~/gocfl/extensions})
     * @param overwrite whether to overwrite existing files
     * @return number of extracted files
     * @throws IOException if extracting fails
     */
    public static int extractExtensionTemplates(Path targetDirectory, boolean overwrite) throws IOException {
        int count = 0;
        for (String relPath : EXTENSION_TEMPLATES) {
            String resourcePath = RESOURCE_PREFIX + "extensions/" + relPath;
            Path destFile = targetDirectory.resolve(relPath);
            if (Files.exists(destFile) && !overwrite) {
                continue;
            }
            if (destFile.getParent() != null) {
                Files.createDirectories(destFile.getParent());
            }
            try (InputStream in = DefaultTemplates.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    throw new IOException("Embedded extension resource not found: " + resourcePath);
                }
                Files.copy(in, destFile, StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        return count;
    }

    /**
     * Extracts all embedded script templates to the specified target directory.
     *
     * @param targetDirectory base directory for scripts (e.g. {@code ~/gocfl/scripts})
     * @param overwrite whether to overwrite existing files
     * @return number of extracted files
     * @throws IOException if extracting fails
     */
    public static int extractScriptTemplates(Path targetDirectory, boolean overwrite) throws IOException {
        int count = 0;
        for (String relPath : SCRIPT_TEMPLATES) {
            String resourcePath = RESOURCE_PREFIX + "scripts/" + relPath;
            Path destFile = targetDirectory.resolve(relPath);
            if (Files.exists(destFile) && !overwrite) {
                continue;
            }
            if (destFile.getParent() != null) {
                Files.createDirectories(destFile.getParent());
            }
            try (InputStream in = DefaultTemplates.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    throw new IOException("Embedded script resource not found: " + resourcePath);
                }
                Files.copy(in, destFile, StandardCopyOption.REPLACE_EXISTING);
                count++;
            }
        }
        return count;
    }
}
