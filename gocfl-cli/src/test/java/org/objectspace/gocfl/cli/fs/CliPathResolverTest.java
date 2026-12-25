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
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.s3.S3FileSystem;
import org.objectspace.gocfl.cli.config.S3Config;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.net.URI;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for {@link CliPathResolver}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Path Resolver Tests")
public class CliPathResolverTest {

    @Test
    @DisplayName("Should detect local and relative paths correctly")
    public void testLocalPathDetection() {
        assertThat(CliPathResolver.isUri("/data/ocfl")).isFalse();
        assertThat(CliPathResolver.isUri("relative/path/to/repo")).isFalse();
        assertThat(CliPathResolver.isUri(".")).isFalse();
        assertThat(CliPathResolver.isUri("./subfolder")).isFalse();
        assertThat(CliPathResolver.isUri("..")).isFalse();
        assertThat(CliPathResolver.isS3Uri("/data/ocfl")).isFalse();
        assertThat(CliPathResolver.isFileUri("/data/ocfl")).isFalse();
    }

    @Test
    @DisplayName("Should detect Windows drive letter paths as local paths without scheme")
    public void testWindowsDrivePaths() {
        assertThat(CliPathResolver.isWindowsDrivePath("C:\\ocfl\\repo")).isTrue();
        assertThat(CliPathResolver.isWindowsDrivePath("c:/ocfl/repo")).isTrue();
        assertThat(CliPathResolver.isWindowsDrivePath("D:\\data")).isTrue();
        assertThat(CliPathResolver.isWindowsDrivePath("E:")).isTrue();
        assertThat(CliPathResolver.isWindowsDrivePath("Z:\\")).isTrue();

        assertThat(CliPathResolver.isWindowsDrivePath("/data/ocfl")).isFalse();
        assertThat(CliPathResolver.isWindowsDrivePath("s3://bucket/root")).isFalse();
        assertThat(CliPathResolver.isWindowsDrivePath("file:///data")).isFalse();

        // Must NOT be treated as URIs with single letter scheme
        assertThat(CliPathResolver.isUri("C:\\ocfl\\repo")).isFalse();
        assertThat(CliPathResolver.isUri("c:/ocfl/repo")).isFalse();
        assertThat(CliPathResolver.isUri("D:\\data\\ocfl")).isFalse();
        assertThat(CliPathResolver.isS3Uri("C:\\ocfl\\repo")).isFalse();
        assertThat(CliPathResolver.isFileUri("C:\\ocfl\\repo")).isFalse();
    }

    @Test
    @DisplayName("Should detect S3 and S3x URIs correctly")
    public void testS3UriDetection() {
        assertThat(CliPathResolver.isS3Uri("s3://my-bucket/storage-root")).isTrue();
        assertThat(CliPathResolver.isS3Uri("s3://test-bucket")).isTrue();
        assertThat(CliPathResolver.isS3Uri("s3x://localhost:9000/bucket/root")).isTrue();
        assertThat(CliPathResolver.isS3Uri("s3x://key:secret@endpoint/bucket/path")).isTrue();

        assertThat(CliPathResolver.isUri("s3://my-bucket/storage-root")).isTrue();
        assertThat(CliPathResolver.isUri("s3x://localhost:9000/bucket/root")).isTrue();

        assertThat(CliPathResolver.isFileUri("s3://my-bucket/storage-root")).isFalse();
    }

    @Test
    @DisplayName("Should detect file:// URIs correctly")
    public void testFileUriDetection() {
        assertThat(CliPathResolver.isFileUri("file:///data/ocfl")).isTrue();
        assertThat(CliPathResolver.isFileUri("file:/C:/ocfl/repo")).isTrue();
        assertThat(CliPathResolver.isFileUri("file://localhost/data")).isTrue();

        assertThat(CliPathResolver.isUri("file:///data/ocfl")).isTrue();
        assertThat(CliPathResolver.isS3Uri("file:///data/ocfl")).isFalse();
    }

    @Test
    @DisplayName("Should resolve local Path and WritableFileSystem")
    public void testResolveLocalPath(@TempDir Path tempDir) throws Exception {
        Path resolved = CliPathResolver.resolvePath(tempDir.toString());
        assertThat(resolved).isNotNull();
        assertThat(resolved.toAbsolutePath()).isEqualTo(tempDir.toAbsolutePath());

        WritableFileSystem fs = CliPathResolver.resolveFileSystem(tempDir.toString());
        assertThat(fs).isInstanceOf(LocalFileSystem.class);
        assertThat(((LocalFileSystem) fs).fullPath("").toAbsolutePath()).isEqualTo(tempDir.toRealPath());
    }

    @Test
    @DisplayName("Should resolve Windows drive paths correctly")
    public void testResolveWindowsPath() {
        Path resolved = CliPathResolver.resolvePath("C:\\ocfl\\repo");
        assertThat(resolved).isNotNull();
        assertThat(resolved.toString()).contains("C:", "ocfl", "repo");
    }

    @Test
    @DisplayName("Should resolve file:// URI to local Path and WritableFileSystem")
    public void testResolveFileUri(@TempDir Path tempDir) throws Exception {
        URI uri = tempDir.toUri();
        Path resolved = CliPathResolver.resolvePath(uri.toString());
        assertThat(resolved).isNotNull();
        assertThat(resolved.toAbsolutePath()).isEqualTo(tempDir.toAbsolutePath());

        WritableFileSystem fs = CliPathResolver.resolveFileSystem(uri.toString());
        assertThat(fs).isInstanceOf(LocalFileSystem.class);
        assertThat(((LocalFileSystem) fs).fullPath("").toAbsolutePath()).isEqualTo(tempDir.toRealPath());
    }

    @Test
    @DisplayName("Should resolve S3 URI to S3FileSystem")
    public void testResolveS3Uri() {
        S3Config s3Config = new S3Config();
        s3Config.setEndpoint("http://localhost:9000");
        s3Config.setRegion("us-east-1");
        s3Config.setAccessKeyId("test-access-key");
        s3Config.setAccessKey("test-secret-key");

        try (WritableFileSystem s3Fs = CliPathResolver.resolveFileSystem("s3://test-bucket/ocfl-root", s3Config)) {
            assertThat(s3Fs).isInstanceOf(S3FileSystem.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        // Verify system properties configured
        assertThat(System.getProperty("aws.endpointUrl.s3")).isEqualTo("http://localhost:9000");
        assertThat(System.getProperty("aws.region")).isEqualTo("us-east-1");
        assertThat(System.getProperty("aws.accessKeyId")).isEqualTo("test-access-key");
        assertThat(System.getProperty("aws.secretAccessKey")).isEqualTo("test-secret-key");
    }

    @Test
    @DisplayName("Should configure S3 parameters directly")
    public void testConfigureS3Direct() {
        CliPathResolver.configureS3("https://s3.eu-central-1.amazonaws.com", "eu-central-1", "my-key", "my-secret");

        assertThat(System.getProperty("aws.endpointUrl.s3")).isEqualTo("https://s3.eu-central-1.amazonaws.com");
        assertThat(System.getProperty("aws.region")).isEqualTo("eu-central-1");
        assertThat(System.getProperty("aws.accessKeyId")).isEqualTo("my-key");
        assertThat(System.getProperty("aws.secretAccessKey")).isEqualTo("my-secret");
    }

    @Test
    @DisplayName("Should work as Picocli TypeConverter")
    public void testTypeConverter(@TempDir Path tempDir) {
        CliPathResolver converter = new CliPathResolver();
        Path converted = converter.convert(tempDir.toString());
        assertThat(converted).isNotNull();
        assertThat(converted.toAbsolutePath()).isEqualTo(tempDir.toAbsolutePath());
    }

    @Test
    @DisplayName("Should reject null or empty path inputs")
    public void testInvalidInputs() {
        assertThatThrownBy(() -> CliPathResolver.resolvePath(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CliPathResolver.resolvePath(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CliPathResolver.resolvePath("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should detect vfs:/ and vfs:// URIs correctly")
    public void testVfsUriDetection() {
        assertThat(CliPathResolver.isVfsUri("vfs:/archive/root")).isTrue();
        assertThat(CliPathResolver.isVfsUri("vfs://archive/root")).isTrue();
        assertThat(CliPathResolver.isUri("vfs:/archive/root")).isTrue();
        assertThat(CliPathResolver.isUri("vfs://archive/root")).isTrue();
        assertThat(CliPathResolver.isVfsUri("s3://bucket/root")).isFalse();
        assertThat(CliPathResolver.isVfsUri("C:\\ocfl\\repo")).isFalse();
        assertThatThrownBy(() -> CliPathResolver.resolvePath("vfs:/archive/root"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should create VirtualFileSystem from [vfs] config and resolve vfs:/ paths")
    public void testResolveVfsFromConfig(@TempDir Path tempDir) throws Exception {
        String toml = """
                [vfs.local]
                type = "os"
                readonly = false

                [vfs.local.os]
                basedir = "%DATA_DIR%"

                [vfs.mem]
                type = "memory"
                readonly = false
                """;
        var config = org.objectspace.gocfl.cli.config.ConfigLoader.loadFromString(
                toml,
                java.util.Map.of("DATA_DIR", tempDir.toString().replace("\\", "/"))::get
        );

        try (var vfs = CliPathResolver.createVirtualFileSystem(
                config,
                java.util.Map.of("DATA_DIR", tempDir.toString().replace("\\", "/"))::get)) {
            assertThat(vfs.getFileSystemNames()).contains("local", "mem");

            WritableFileSystem wfs = CliPathResolver.resolveWritableFileSystem("vfs:/local/sub", null, vfs, true);
            wfs.writeFile("hello.txt", "world".getBytes(java.nio.charset.StandardCharsets.UTF_8));

            var rfs = CliPathResolver.resolveReadOnlyFileSystem("vfs://local/sub", null, vfs);
            assertThat(new String(rfs.readFile("hello.txt"), java.nio.charset.StandardCharsets.UTF_8))
                    .isEqualTo("world");
        }
    }
}
