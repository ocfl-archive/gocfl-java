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

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.s3.S3FileSystem;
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
import java.nio.file.Path;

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

        if (!isWindowsDrivePath(trimmed) && isS3Uri(trimmed)) {
            throw new IllegalArgumentException("S3 URIs must be resolved via resolveFileSystem(): " + trimmed);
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
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Path input cannot be null or empty");
        }
        if (s3Config != null) {
            configureS3(s3Config);
        }
        String trimmed = input.trim();
        if (!isWindowsDrivePath(trimmed) && isS3Uri(trimmed)) {
            return createS3FileSystem(trimmed, s3Config);
        }
        Path path = resolvePath(trimmed, s3Config);
        try {
            return FileSystemUtils.openLocal(path);
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to open local filesystem for path: " + trimmed, e);
        }
    }

    private static S3FileSystem createS3FileSystem(String s3Uri, S3Config s3Config) {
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

        return new S3FileSystem(builder.build(), basePrefix, false, true);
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
     * Checks if the given path string is any supported URI scheme.
     *
     * @param input path string
     * @return true if URI scheme detected
     */
    public static boolean isUri(String input) {
        if (input == null || isWindowsDrivePath(input.trim())) {
            return false;
        }
        return isS3Uri(input) || isFileUri(input);
    }
}
