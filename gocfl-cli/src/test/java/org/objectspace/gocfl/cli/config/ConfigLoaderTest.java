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
    }
}
