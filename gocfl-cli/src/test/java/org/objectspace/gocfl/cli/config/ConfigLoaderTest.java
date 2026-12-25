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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ConfigLoader Tests")
public class ConfigLoaderTest {

    @Nested
    @DisplayName("Default Embedded TOML Configuration")
    public class DefaultConfigTests {

        @Test
        @DisplayName("Should load embedded default.toml correctly")
        public void testLoadDefaultConfig() {
            GocflConfig config = ConfigLoader.loadDefaultConfig();

            assertThat(config).isNotNull();
            assertThat(config.getDefaultArea()).isEqualTo("content");
            assertThat(config.getLog().getLevel()).isEqualTo("INFO");

            // Init defaults
            assertThat(config.getInit().getOcflVersion()).isEqualTo("1.1");
            assertThat(config.getInit().getDigest()).isEqualTo("sha512");

            // Add defaults
            assertThat(config.getAdd().getMessage()).isEqualTo("initial commit");
            assertThat(config.getAdd().getDigest()).isEqualTo("sha512");
            assertThat(config.getAdd().getFixity()).containsExactly("sha256", "sha1", "md5");
            assertThat(config.getAdd().isDeduplicate()).isFalse();
            assertThat(config.getAdd().isNoCompress()).isTrue();
            assertThat(config.getAdd().getUser().getName()).isEqualTo("unknown user");
            assertThat(config.getAdd().getUser().getAddress()).isEqualTo("https://github.com/ocfl-archive/gocfl");

            // Update defaults
            assertThat(config.getUpdate().getMessage()).isEqualTo("update");
            assertThat(config.getUpdate().getDigest()).isEqualTo("sha512");
            assertThat(config.getUpdate().isDeduplicate()).isTrue();
            assertThat(config.getUpdate().isEcho()).isTrue();

            // Display & Extract defaults
            assertThat(config.getDisplay().getAddr()).isEqualTo("localhost:80");
            assertThat(config.getExtract().getVersion()).isEqualTo("latest");
            assertThat(config.getExtractMeta().getFormat()).isEqualTo("json");

            // Stat defaults
            assertThat(config.getStat().getInfo()).contains("ExtensionConfigs", "Objects", "ObjectManifest");
        }
    }

    @Nested
    @DisplayName("Custom TOML Loading & Merging")
    public class CustomConfigTests {

        @Test
        @DisplayName("Should parse Go-style gocfl.toml with PascalCase and custom fixity string")
        public void testParseGoStyleGocflToml() throws IOException {
            String toml = """
                    DefaultArea = "data"

                    [Log]
                    Level = "DEBUG"

                    [Init]
                    OCFLVersion = "1.0"
                    Digest = "sha256"
                    StorageRootExtensions = "./custom/storageroot"

                    [Add]
                    Message = "Custom ingest"
                    Fixity = "md5,sha256,blake2b-384"
                    Digest = "sha256"
                    Deduplicate = true

                    [Add.User]
                    Name = "Jürgen Enge"
                    Address = "mailto:juergen@info-age.net"
                    """;

            GocflConfig config = ConfigLoader.loadFromString(toml);

            assertThat(config.getDefaultArea()).isEqualTo("data");
            assertThat(config.getLog().getLevel()).isEqualTo("DEBUG");

            // Init section
            assertThat(config.getInit().getOcflVersion()).isEqualTo("1.0");
            assertThat(config.getInit().getDigest()).isEqualTo("sha256");
            assertThat(config.getInit().getStorageRootExtensionFolder()).isEqualTo("./custom/storageroot");

            // Add section
            assertThat(config.getAdd().getMessage()).isEqualTo("Custom ingest");
            assertThat(config.getAdd().getUser().getName()).isEqualTo("Jürgen Enge");
            assertThat(config.getAdd().getUser().getAddress()).isEqualTo("mailto:juergen@info-age.net");
            assertThat(config.getAdd().getDigest()).isEqualTo("sha256");
            assertThat(config.getAdd().isDeduplicate()).isTrue();
            assertThat(config.getAdd().getFixity()).containsExactly("md5", "sha256", "blake2b-384");
        }

        @Test
        @DisplayName("Should load from custom file on disk and merge defaults")
        public void testLoadFromFile(@TempDir Path tempDir) throws IOException {
            Path configFile = tempDir.resolve("my-gocfl.toml");
            Files.writeString(configFile, """
                    [add.user]
                    name = "Alice Developer"
                    address = "alice@example.org"

                    [init]
                    ocflversion = "1.1"
                    """);

            GocflConfig config = ConfigLoader.loadConfig(configFile);

            assertThat(config.getAdd().getUser().getName()).isEqualTo("Alice Developer");
            assertThat(config.getAdd().getUser().getAddress()).isEqualTo("alice@example.org");
            // Default message from default.toml should be retained
            assertThat(config.getAdd().getMessage()).isEqualTo("initial commit");
            assertThat(config.getInit().getDigest()).isEqualTo("sha512");
        }

        @Test
        @DisplayName("Should parse full gocfl.toml from original Go repository if present")
        public void testParseOriginalGoGocflToml() throws IOException {
            Path originalToml = Path.of("C:\\daten\\go\\dev\\gocfl-cli\\config\\gocfl.toml");
            if (Files.exists(originalToml)) {
                GocflConfig config = ConfigLoader.loadConfig(originalToml);
                assertThat(config).isNotNull();
                assertThat(config.getInit().getOcflVersion()).isEqualTo("1.1");
                assertThat(config.getInit().getDigest()).isEqualTo("sha512");
                assertThat(config.getAdd().getFixity()).contains("md5", "sha256", "blake2b-384");
                assertThat(config.getAdd().getMessage()).isEqualTo("Initial commit");
                assertThat(config.getAes().isEnable()).isFalse();
            }
        }

        @Test
        @DisplayName("Should parse gocfl2.toml from original Go repository if present")
        public void testParseOriginalGoGocfl2Toml() throws IOException {
            Path originalToml = Path.of("C:\\daten\\go\\dev\\gocfl-cli\\config\\gocfl2.toml");
            if (Files.exists(originalToml)) {
                GocflConfig config = ConfigLoader.loadConfig(originalToml);
                assertThat(config).isNotNull();
                assertThat(config.getInit().getOcflVersion()).isEqualTo("1.1");
                assertThat(config.getInit().getDigest()).isEqualTo("sha512");
                assertThat(config.getAdd().getUser().getName()).isEqualTo("User OCFL");
                assertThat(config.getAdd().getUser().getAddress()).isEqualTo("mailto:ocfl.user@unibas.ch");
                assertThat(config.getAdd().getFixity()).containsExactly("sha256", "sha1", "md5");
                assertThat(config.getIndexer()).isNotEmpty();
                assertThat(config.getIndexer().get("Enabled")).isEqualTo(true);
            }
        }

        @Test
        @DisplayName("Should parse default.toml from original Go repository if present")
        public void testParseOriginalGoDefaultToml() throws IOException {
            Path defaultToml = Path.of("C:\\daten\\go\\dev\\gocfl-cli\\internal\\default.toml");
            if (Files.exists(defaultToml)) {
                GocflConfig config = ConfigLoader.loadConfig(defaultToml);
                assertThat(config).isNotNull();
                assertThat(config.getDefaultArea()).isEqualTo("content");
                assertThat(config.getLog().getLevel()).isEqualTo("INFO");
                assertThat(config.getInit().getOcflVersion()).isEqualTo("1.1");
                assertThat(config.getInit().getDigest()).isEqualTo("sha512");
                assertThat(config.getAdd().getUser().getName()).isEqualTo("unknown user");
                assertThat(config.getAdd().getUser().getAddress()).isEqualTo("https://github.com/ocfl-archive/gocfl");
                assertThat(config.getIndexer()).isNotEmpty();
                assertThat(config.getThumbnail()).isNotEmpty();
                assertThat(config.getMigration()).isNotEmpty();
            }
        }

        @Test
        @DisplayName("Should expand %VAR% placeholders in [s3] and [aes] and preserve undefined vars")
        public void testEnvStringExpansion() throws IOException {
            String toml = """
                    [s3]
                    endpoint = "%TEST_S3_ENDPOINT%"
                    accesskeyid = "%TEST_S3_KEY%"
                    accesskey = "%TEST_S3_SECRET%"
                    region = "%UNDEFINED_REGION%"

                    [aes]
                    enable = true
                    key = "%TEST_AES_KEY%"
                    keepassfile = "%TEST_KP_FILE%"
                    """;

            var env = java.util.Map.of(
                    "TEST_S3_ENDPOINT", "http://minio.local:9000",
                    "TEST_S3_KEY", "minioadmin",
                    "TEST_S3_SECRET", "miniopass",
                    "TEST_AES_KEY", "secret-aes-key",
                    "TEST_KP_FILE", "/keys/vault.kdbx"
            );

            GocflConfig config = ConfigLoader.loadFromString(toml, env::get);

            assertThat(config.getS3().getEndpoint()).isEqualTo("http://minio.local:9000");
            assertThat(config.getS3().getAccessKeyId()).isEqualTo("minioadmin");
            assertThat(config.getS3().getAccessKey()).isEqualTo("miniopass");
            assertThat(config.getS3().getRegion()).isEqualTo("%UNDEFINED_REGION%");
            assertThat(config.getAes().isEnable()).isTrue();
            assertThat(config.getAes().getKey()).isEqualTo("secret-aes-key");
            assertThat(config.getAes().getKeepassFile()).isEqualTo("/keys/vault.kdbx");
        }

        @Test
        @DisplayName("Should parse Go-compatible [vfs] section into typed VfsConfig.Entry map")
        public void testParseVfsSection() throws IOException {
            String toml = """
                    [vfs.local]
                    type = "os"
                    readonly = false

                    [vfs.local.os]
                    basedir = "%DATA_DIR%/files"

                    [vfs.archive]
                    name = "s3-archive"
                    type = "s3"
                    readonly = true

                    [vfs.archive.s3]
                    endpoint = "http://localhost:9000"
                    region = "eu-central-1"

                    [vfs.scratch]
                    type = "memory"
                    """;

            GocflConfig config = ConfigLoader.loadFromString(toml, k -> null);

            assertThat(config.getVfs()).containsKeys("local", "archive", "scratch");
            assertThat(config.getVfs().get("local").type()).isEqualTo("os");
            assertThat(config.getVfs().get("local").os().basedir()).isEqualTo("%DATA_DIR%/files");
            assertThat(config.getVfs().get("archive").effectiveName("archive")).isEqualTo("s3-archive");
            assertThat(config.getVfs().get("archive").readonly()).isTrue();
            assertThat(config.getVfs().get("archive").s3().endpoint()).isEqualTo("http://localhost:9000");
            assertThat(config.getVfs().get("scratch").type()).isEqualTo("memory");
        }
    }
}
