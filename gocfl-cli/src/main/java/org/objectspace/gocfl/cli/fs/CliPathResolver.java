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
package org.objectspace.gocfl.cli.fs;

import org.objectspace.filesystem.LocalFileSystem;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.config.VfsConfigLoader;
import org.objectspace.filesystem.s3.S3FileSystem;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.config.S3Config;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import picocli.CommandLine.ITypeConverter;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Universal path and file system resolver for gocfl-cli.
 *
 * <p>Supports transparent resolution of local file system paths (Windows, Linux, macOS),
 * {@code file://} URIs, as well as Amazon S3 and S3-compatible storage URIs
 * ({@code s3://bucket/path}, {@code s3x://[key:secret@]endpoint/bucket/path}).</p>
 *
 * <p>Integrates with {@link S3Config} to construct direct {@link S3FileSystem}
 * instances using AWS SDK v2.</p>
 *
 * @author Juergen Enge
 */
public final class CliPathResolver implements ITypeConverter<Path> {

    public CliPathResolver() {
    }

    @Override
    public Path convert(String value) {
        return resolvePath(value);
    }

    /**
     * Resolves a path string or URI to a {@link Path} using default configuration.
     *
     * @param input local path string or URI (e.g. s3://bucket/root)
     * @return resolved NIO Path
     */
    public static Path resolvePath(String input) {
        return resolvePath(input, null);
    }

    /**
     * Resolves a path string or URI to a {@link Path}, configuring S3 properties if provided.
     *
     * @param input local path string or URI
     * @param s3Config optional S3 configuration
     * @return resolved NIO Path
     */
    public static Path resolvePath(String input, S3Config s3Config) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Path input cannot be null or empty");
        }

        if (s3Config != null) {
            configureS3(s3Config);
        }

        String trimmed = input.trim();

        if (!isWindowsDrivePath(trimmed) && isFileUri(trimmed)) {
            try {
                return Path.of(URI.create(trimmed));
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid file URI: " + trimmed, e);
            }
        }

        if (!isWindowsDrivePath(trimmed) && (isS3Uri(trimmed) || isVfsUri(trimmed))) {
            throw new IllegalArgumentException("Remote/VFS URIs must be resolved via resolveFileSystem(): " + trimmed);
        }

        return Path.of(trimmed);
    }

    /**
     * Resolves an input path or URI to a {@link WritableFileSystem}.
     *
     * @param input local path string or URI
     * @return WritableFileSystem rooted at the resolved location
     */
    public static WritableFileSystem resolveFileSystem(String input) {
        return resolveFileSystem(input, null);
    }

    /**
     * Resolves an input path or URI to a {@link WritableFileSystem} with optional S3 configuration.
     *
     * @param input    local path string or URI
     * @param s3Config optional S3 configuration
     * @return WritableFileSystem rooted at the resolved location
     */
    public static WritableFileSystem resolveFileSystem(String input, S3Config s3Config) {
        return resolveWritableFileSystem(input, s3Config, null, false);
    }

    /**
     * Creates a {@link VirtualFileSystem} from the {@code [vfs]} section of the given configuration
     * and registers local OS roots via {@link VirtualFileSystem#addLocal()}.
     *
     * @param config GOCFL configuration (may be null)
     * @return initialized VirtualFileSystem
     * @throws IOException if creating any VFS backend fails
     */
    public static VirtualFileSystem createVirtualFileSystem(GocflConfig config) throws IOException {
        return createVirtualFileSystem(config, System::getenv);
    }

    /**
     * Creates a {@link VirtualFileSystem} from the {@code [vfs]} section of the given configuration
     * using a custom environment variable lookup function.
     *
     * @param config GOCFL configuration (may be null)
     * @param env    environment variable lookup function
     * @return initialized VirtualFileSystem
     * @throws IOException if creating any VFS backend fails
     */
    public static VirtualFileSystem createVirtualFileSystem(GocflConfig config, Function<String, String> env) throws IOException {
        VirtualFileSystem vfs;
        if (config != null && config.getVfs() != null && !config.getVfs().isEmpty()) {
            vfs = VfsConfigLoader.createVirtualFileSystem(config.getVfs(), env != null ? env : System::getenv);
        } else {
            vfs = new VirtualFileSystem();
        }
        try {
            List<String> existing = vfs.getFileSystemNames();
            if (existing.isEmpty()) {
                vfs.addLocal();
            } else {
                for (Path root : FileSystems.getDefault().getRootDirectories()) {
                    String text = root.toString();
                    String name = text.length() >= 2 && text.charAt(1) == ':'
                            ? text.substring(0, 1).toLowerCase(Locale.ROOT)
                            : "root";
                    if (!existing.contains(name)) {
                        try {
                            vfs.addFileSystem(name, new LocalFileSystem(root));
                        } catch (IOException ignored) {
                            // skip inaccessible drive
                        }
                    }
                }
            }
            return vfs;
        } catch (IOException | RuntimeException e) {
            try {
                vfs.close();
            } catch (IOException suppressed) {
                e.addSuppressed(suppressed);
            }
            throw e;
        }
    }

    /**
     * Resolves an input path or URI ({@code vfs:/}, {@code vfs://}, {@code s3://}, {@code s3x://},
     * {@code file://}, or local OS path) to a {@link WritableFileSystem}.
     *
     * @param input            local path string or URI
     * @param s3Config         optional S3 configuration
     * @param vfs              optional preconfigured VirtualFileSystem (used for {@code vfs:/} URIs)
     * @param createIfMissing  when true, creates the directory for VFS/local paths if missing
     * @return WritableFileSystem rooted at the resolved location
     */
    public static WritableFileSystem resolveWritableFileSystem(
            String input,
            S3Config s3Config,
            VirtualFileSystem vfs,
            boolean createIfMissing) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Path input cannot be null or empty");
        }
        if (s3Config != null) {
            configureS3(s3Config);
        }
        String trimmed = input.trim();
        if (!isWindowsDrivePath(trimmed) && isVfsUri(trimmed)) {
            if (vfs == null) {
                throw new IllegalArgumentException("VFS URI requires a configured VirtualFileSystem: " + trimmed);
            }
            try {
                ReadOnlyFileSystem sub = createIfMissing ? vfs.subCreate(trimmed) : vfs.sub(trimmed);
                if (sub instanceof WritableFileSystem writable) {
                    return writable;
                }
                try {
                    sub.close();
                } catch (IOException ignored) {
                }
                throw new AccessDeniedException(trimmed, null, "VFS mount is read-only: " + trimmed);
            } catch (IOException e) {
                throw new IllegalArgumentException("Failed to open VFS filesystem for URI '" + trimmed + "': " + e.getMessage(), e);
            }
        }
        if (!isWindowsDrivePath(trimmed) && isS3Uri(trimmed)) {
            return createS3FileSystem(trimmed, s3Config, false);
        }
        Path path = resolvePath(trimmed, s3Config);
        try {
            if (createIfMissing && !java.nio.file.Files.exists(path)) {
                java.nio.file.Files.createDirectories(path);
            }
            return FileSystemUtils.openLocal(path);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to open local filesystem for path: " + trimmed, e);
        }
    }

    /**
     * Resolves an input path or URI ({@code vfs:/}, {@code vfs://}, {@code s3://}, {@code s3x://},
     * {@code file://}, or local OS path) to a {@link ReadOnlyFileSystem}.
     *
     * @param input    local path string or URI
     * @param s3Config optional S3 configuration
     * @param vfs      optional preconfigured VirtualFileSystem (used for {@code vfs:/} URIs)
     * @return ReadOnlyFileSystem rooted at the resolved location
     */
    public static ReadOnlyFileSystem resolveReadOnlyFileSystem(
            String input,
            S3Config s3Config,
            VirtualFileSystem vfs) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Path input cannot be null or empty");
        }
        if (s3Config != null) {
            configureS3(s3Config);
        }
        String trimmed = input.trim();
        if (!isWindowsDrivePath(trimmed) && isVfsUri(trimmed)) {
            if (vfs == null) {
                throw new IllegalArgumentException("VFS URI requires a configured VirtualFileSystem: " + trimmed);
            }
            try {
                return vfs.sub(trimmed);
            } catch (IOException e) {
                throw new IllegalArgumentException("Failed to open VFS filesystem for URI '" + trimmed + "': " + e.getMessage(), e);
            }
        }
        if (!isWindowsDrivePath(trimmed) && isS3Uri(trimmed)) {
            return createS3FileSystem(trimmed, s3Config, true);
        }
        Path path = resolvePath(trimmed, s3Config);
        try {
            return FileSystemUtils.openLocal(path, true);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to open local filesystem for path: " + trimmed, e);
        }
    }

    private static S3FileSystem createS3FileSystem(String s3Uri, S3Config s3Config, boolean readOnly) {
        URI uri = URI.create(s3Uri);
        String scheme = uri.getScheme();
        String host = uri.getHost();
        int port = uri.getPort();
        String rawPath = uri.getPath() != null ? uri.getPath() : "";
        while (rawPath.startsWith("/")) {
            rawPath = rawPath.substring(1);
        }

        String endpoint = s3Config != null && s3Config.getEndpoint() != null && !s3Config.getEndpoint().isBlank()
                ? s3Config.getEndpoint().trim()
                : System.getProperty("aws.endpointUrl.s3");
        String region = s3Config != null && s3Config.getRegion() != null && !s3Config.getRegion().isBlank()
                ? s3Config.getRegion().trim()
                : System.getProperty("aws.region", "us-east-1");
        String accessKeyId = s3Config != null && s3Config.getAccessKeyId() != null && !s3Config.getAccessKeyId().isBlank()
                ? s3Config.getAccessKeyId().trim()
                : System.getProperty("aws.accessKeyId");
        String secretKey = s3Config != null && s3Config.getAccessKey() != null && !s3Config.getAccessKey().isBlank()
                ? s3Config.getAccessKey().trim()
                : System.getProperty("aws.secretAccessKey");

        String basePrefix;
        if ("s3x".equalsIgnoreCase(scheme)) {
            if (uri.getUserInfo() != null && !uri.getUserInfo().isBlank()) {
                String[] parts = uri.getUserInfo().split(":", 2);
                if (parts.length > 0 && !parts[0].isBlank()) {
                    accessKeyId = parts[0];
                }
                if (parts.length > 1 && !parts[1].isBlank()) {
                    secretKey = parts[1];
                }
            }
            if (host != null && !host.isBlank()) {
                endpoint = "https://" + host + (port >= 0 ? ":" + port : "");
            }
            basePrefix = rawPath;
        } else {
            if (host == null || host.isBlank()) {
                throw new IllegalArgumentException("Missing S3 bucket name in URI: " + s3Uri);
            }
            basePrefix = rawPath.isEmpty() ? host : host + "/" + rawPath;
        }

        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(region))
                .forcePathStyle(true);
        if (endpoint != null && !endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }
        if (accessKeyId != null && !accessKeyId.isBlank() && secretKey != null && !secretKey.isBlank()) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKeyId, secretKey)));
        }

        return new S3FileSystem(builder.build(), basePrefix, readOnly, true);
    }

    /**
     * Configures JVM system properties and AWS SPI settings from {@link S3Config}.
     *
     * @param config S3 configuration
     */
    public static void configureS3(S3Config config) {
        if (config == null) {
            return;
        }

        if (config.getEndpoint() != null && !config.getEndpoint().isBlank()) {
            String endpoint = config.getEndpoint().trim();
            System.setProperty("aws.endpointUrl.s3", endpoint);
            System.setProperty("aws.endpointUrl", endpoint);
            System.setProperty("s3.spi.endpoint", endpoint);
        }

        if (config.getRegion() != null && !config.getRegion().isBlank()) {
            String region = config.getRegion().trim();
            System.setProperty("aws.region", region);
        }

        if (config.getAccessKeyId() != null && !config.getAccessKeyId().isBlank()) {
            String accessKeyId = config.getAccessKeyId().trim();
            System.setProperty("aws.accessKeyId", accessKeyId);
        }

        if (config.getAccessKey() != null && !config.getAccessKey().isBlank()) {
            String secretKey = config.getAccessKey().trim();
            System.setProperty("aws.secretAccessKey", secretKey);
        }
    }

    /**
     * Applies S3 configuration overrides directly.
     *
     * @param endpoint S3 endpoint URL (e.g. http://localhost:9000)
     * @param region AWS region (e.g. us-east-1)
     * @param accessKeyId AWS access key ID
     * @param secretAccessKey AWS secret access key
     */
    public static void configureS3(String endpoint, String region, String accessKeyId, String secretAccessKey) {
        S3Config config = new S3Config();
        if (endpoint != null) config.setEndpoint(endpoint);
        if (region != null) config.setRegion(region);
        if (accessKeyId != null) config.setAccessKeyId(accessKeyId);
        if (secretAccessKey != null) config.setAccessKey(secretAccessKey);
        configureS3(config);
    }

    /**
     * Checks if the given path string is a Windows drive path (e.g. {@code C:\path} or {@code c:/path}).
     *
     * @param input path string
     * @return true if Windows drive path
     */
    public static boolean isWindowsDrivePath(String input) {
        if (input == null || input.length() < 2) {
            return false;
        }
        char drive = input.charAt(0);
        return Character.isLetter(drive) && input.charAt(1) == ':'
                && (input.length() == 2 || input.charAt(2) == '\\' || input.charAt(2) == '/');
    }

    /**
     * Checks if the given path string is an S3 URI ({@code s3://} or {@code s3x://}).
     *
     * @param input path string
     * @return true if S3 URI
     */
    public static boolean isS3Uri(String input) {
        if (input == null || isWindowsDrivePath(input.trim())) {
            return false;
        }
        String s = input.trim();
        return s.startsWith("s3://") || s.startsWith("s3x://");
    }

    /**
     * Checks if the given path string is a {@code file:} URI (e.g. {@code file://...} or {@code file:/...}).
     *
     * @param input path string
     * @return true if file URI
     */
    public static boolean isFileUri(String input) {
        if (input == null || isWindowsDrivePath(input.trim())) {
            return false;
        }
        return input.trim().startsWith("file:");
    }

    /**
     * Checks if the given path string is a VFS URI ({@code vfs:/} or {@code vfs://}).
     *
     * @param input path string
     * @return true if VFS URI
     */
    public static boolean isVfsUri(String input) {
        if (input == null || isWindowsDrivePath(input.trim())) {
            return false;
        }
        String s = input.trim();
        return s.startsWith("vfs:/") || s.startsWith("vfs://");
    }

    /**
     * Checks if the given path string is any supported URI scheme.
     *
     * @param input path string
     * @return true if URI scheme detected
     */
    public static boolean isUri(String input) {
        if (input == null || isWindowsDrivePath(input.trim())) {
            return false;
        }
        return isS3Uri(input) || isFileUri(input) || isVfsUri(input);
    }
}
