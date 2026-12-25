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
package org.objectspace.gocfl.cli.cmd;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.ConfigLoader;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.config.S3Config;
import org.objectspace.gocfl.cli.fs.CliPathResolver;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Shared helper for resolving configuration, global CLI overrides, S3 settings,
 * and {@link VirtualFileSystem} instances across gocfl-cli subcommands.
 *
 * @author Juergen Enge
 */
public final class CliCommandSupport {

    private CliCommandSupport() {
    }

    /**
     * Loads the effective {@link GocflConfig} from the root command's {@code --config} flag
     * (or default search paths), applies global CLI overrides, and configures logging properties.
     *
     * @param root parent root command (may be null if invoked standalone)
     * @return effective merged configuration
     */
    public static GocflConfig loadConfig(GocflCli root) {
        Path configFile = root != null ? root.getConfigFile() : null;
        GocflConfig config = ConfigLoader.loadConfig(configFile);
        if (root != null) {
            root.applyConfigOverrides(config);
        }
        applyLoggingProperties(config);
        return config;
    }

    /**
     * Returns the effective {@link S3Config} from the loaded configuration.
     *
     * @param config effective GOCFL configuration
     * @return non-null S3Config instance
     */
    public static S3Config effectiveS3Config(GocflConfig config) {
        if (config != null && config.getS3() != null) {
            return config.getS3();
        }
        return new S3Config();
    }

    /**
     * Creates a {@link VirtualFileSystem} initialized from {@code [vfs]} and local OS roots.
     *
     * @param config effective GOCFL configuration
     * @return initialized VirtualFileSystem (caller should close)
     * @throws IOException if initializing any VFS backend fails
     */
    public static VirtualFileSystem createVfs(GocflConfig config) throws IOException {
        return CliPathResolver.createVirtualFileSystem(config);
    }

    /**
     * Opens a {@link ReadOnlyFileSystem} for a local path, {@code file://}, {@code s3://},
     * {@code s3x://}, or {@code vfs:/} URI.
     */
    public static ReadOnlyFileSystem openReadOnly(String input, GocflConfig config, VirtualFileSystem vfs) {
        return CliPathResolver.resolveReadOnlyFileSystem(input, effectiveS3Config(config), vfs);
    }

    /**
     * Opens a {@link WritableFileSystem} for a local path, {@code file://}, {@code s3://},
     * {@code s3x://}, or {@code vfs:/} URI.
     */
    public static WritableFileSystem openWritable(String input, GocflConfig config, VirtualFileSystem vfs, boolean createIfMissing) {
        return CliPathResolver.resolveWritableFileSystem(input, effectiveS3Config(config), vfs, createIfMissing);
    }

    /**
     * Applies {@code [log]} settings to {@code slf4j-simple} system properties if configured.
     */
    public static void applyLoggingProperties(GocflConfig config) {
        if (config == null || config.getLog() == null) {
            return;
        }
        String level = config.getLog().getLevel();
        if (level != null && !level.isBlank()) {
            String normalized = switch (level.trim().toUpperCase()) {
                case "CRITICAL", "FATAL", "PANIC", "ERROR" -> "error";
                case "WARNING", "WARN" -> "warn";
                case "NOTICE", "INFO" -> "info";
                case "DEBUG" -> "debug";
                case "TRACE" -> "trace";
                default -> level.trim().toLowerCase();
            };
            System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", normalized);
        }
        String logFile = config.getLog().getFile();
        if (logFile != null && !logFile.isBlank()) {
            System.setProperty("org.slf4j.simpleLogger.logFile", logFile.trim());
        }
    }

    /**
     * Formats a path or URI for human-readable console output.
     */
    public static String displayPath(String input) {
        if (input == null) {
            return "";
        }
        if (CliPathResolver.isUri(input)) {
            return input.trim();
        }
        return Path.of(input).toAbsolutePath().normalize().toString();
    }
}
