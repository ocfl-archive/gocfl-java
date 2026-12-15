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

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.dataformat.toml.TomlMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Loader for GOCFL TOML configuration files.
 *
 * <p>Loads the embedded {@code default.toml} configuration and optionally merges it
 * with user configuration files from standard locations or custom paths.</p>
 *
 * @author Juergen Enge
 */
public final class ConfigLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigLoader.class);

    private static final String DEFAULT_EMBEDDED_TOML = "org/objectspace/gocfl/cli/default.toml";

    private static final List<String> DEFAULT_SEARCH_PATHS = List.of(
            "~/gocfl/gocfl.toml",
            "/etc/gocfl.toml",
            "/opt/gocfl/gocfl.toml"
    );

    private static final TomlMapper TOML_MAPPER = TomlMapper.builder()
            .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES)
            .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private ConfigLoader() {}

    /**
     * Gets the configured Jackson {@link TomlMapper} instance.
     *
     * @return the TOML mapper instance
     */
    public static TomlMapper getMapper() {
        return TOML_MAPPER;
    }

    /**
     * Loads the default GOCFL configuration, merging with any existing configuration
     * in the standard search paths (e.g. {@code ~/gocfl/gocfl.toml}).
     *
     * @return loaded and merged configuration
     */
    public static GocflConfig loadConfig() {
        return loadConfig((Path) null);
    }

    /**
     * Loads the GOCFL configuration from the embedded default and merges it with
     * the specified configuration file, or searches default paths if null.
     *
     * @param customConfigFile custom configuration file path, or null for auto-discovery
     * @return loaded and merged configuration
     */
    public static GocflConfig loadConfig(Path customConfigFile) {
        GocflConfig config = loadDefaultConfig();

        Path configFileToLoad = customConfigFile;
        if (configFileToLoad == null) {
            configFileToLoad = findDefaultConfigFile();
        }

        if (configFileToLoad != null && Files.exists(configFileToLoad)) {
            try {
                LOGGER.debug("Loading GOCFL TOML configuration from: {}", configFileToLoad.toAbsolutePath());
                config = TOML_MAPPER.readerForUpdating(config).readValue(configFileToLoad.toFile());
            } catch (IOException e) {
                LOGGER.warn("Failed to load custom TOML config from '{}': {}", configFileToLoad, e.getMessage());
            }
        }

        return config;
    }

    /**
     * Loads configuration from a TOML string, merging it onto default configuration.
     *
     * @param tomlContent TOML content string
     * @return merged configuration
     * @throws IOException if TOML parsing fails
     */
    public static GocflConfig loadFromString(String tomlContent) throws IOException {
        GocflConfig config = loadDefaultConfig();
        if (tomlContent != null && !tomlContent.isBlank()) {
            config = TOML_MAPPER.readerForUpdating(config).readValue(tomlContent);
        }
        return config;
    }

    /**
     * Loads the embedded {@code default.toml} configuration.
     *
     * @return default configuration instance
     */
    public static GocflConfig loadDefaultConfig() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = ConfigLoader.class.getClassLoader();
        }

        try (InputStream stream = classLoader.getResourceAsStream(DEFAULT_EMBEDDED_TOML)) {
            if (stream != null) {
                return TOML_MAPPER.readValue(stream, GocflConfig.class);
            } else {
                LOGGER.warn("Embedded default TOML '{}' not found on classpath, returning blank config", DEFAULT_EMBEDDED_TOML);
                return new GocflConfig();
            }
        } catch (IOException e) {
            LOGGER.error("Failed to parse embedded default TOML: {}", e.getMessage(), e);
            return new GocflConfig();
        }
    }

    /**
     * Searches standard default paths for an existing {@code gocfl.toml} file.
     *
     * @return resolved path if found, or null
     */
    public static Path findDefaultConfigFile() {
        for (String pathStr : DEFAULT_SEARCH_PATHS) {
            Path resolved = resolvePath(pathStr);
            if (resolved != null && Files.exists(resolved)) {
                return resolved;
            }
        }
        return null;
    }

    /**
     * Resolves tildes ({@code ~}) to user home directory.
     *
     * @param path path string
     * @return resolved {@link Path}
     */
    public static Path resolvePath(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        if (path.startsWith("~/") || path.startsWith("~\\")) {
            String home = System.getProperty("user.home", ".");
            return Path.of(home, path.substring(2));
        }
        if (path.equals("~")) {
            return Path.of(System.getProperty("user.home", "."));
        }
        return Path.of(path);
    }
}
