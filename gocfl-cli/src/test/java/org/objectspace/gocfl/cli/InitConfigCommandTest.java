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
package org.objectspace.gocfl.cli;

import org.objectspace.gocfl.cli.config.DefaultTemplates;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for the {@code initconfig} command and embedded template extraction.
 *
 * @author Juergen Enge
 */
@DisplayName("InitConfigCommand Tests")
public class InitConfigCommandTest {

    @Test
    @DisplayName("Should extract default configuration and all extension templates")
    public void testDefaultInitConfig(@TempDir Path tempDir) throws IOException {
        Path configFolder = tempDir.resolve("gocfl-home");

        int exitCode = GocflCli.execute("initconfig", configFolder.toString());
        assertThat(exitCode).isEqualTo(0);

        // 1. Verify gocfl.toml
        Path tomlFile = configFolder.resolve("gocfl.toml");
        assertThat(tomlFile).exists().isRegularFile();
        String tomlContent = Files.readString(tomlFile);
        assertThat(tomlContent).contains("storagerootextensions");
        assertThat(tomlContent).contains("objectextensions");

        // 2. Verify storage root extension templates (supplied by registered DefaultConfigProviders)
        Path srInitial = configFolder.resolve("extensions/storageroot/initial/config.json");
        assertThat(srInitial).exists().isRegularFile();
        Path srManager = configFolder.resolve("extensions/storageroot/NNNN-gocfl-extension-manager/config.json");
        assertThat(srManager).exists().isRegularFile();
        assertThat(Files.readString(srManager)).contains("0011-direct-clean-path-layout");
        assertThat(Files.readString(srManager)).contains("0012-hash-and-no-prefix-id-n-tuple-storage-layout");
        Path srFlat = configFolder.resolve("extensions/storageroot/0006-flat-omit-prefix-storage-layout/config.json");
        assertThat(srFlat).exists().isRegularFile();
        Path srClean = configFolder.resolve("extensions/storageroot/0011-direct-clean-path-layout/config.json");
        assertThat(srClean).exists().isRegularFile();
        Path sr0012 = configFolder.resolve("extensions/storageroot/0012-hash-and-no-prefix-id-n-tuple-storage-layout/config.json");
        assertThat(sr0012).exists().isRegularFile();

        // 3. Verify object extension templates
        Path objInitial = configFolder.resolve("extensions/object/initial/config.json");
        assertThat(objInitial).exists().isRegularFile();
        Path objDigests = configFolder.resolve("extensions/object/0001-digest-algorithms/config.json");
        assertThat(objDigests).exists().isRegularFile();
        Path objIndexer = configFolder.resolve("extensions/object/NNNN-indexer/config.json");
        assertThat(objIndexer).exists().isRegularFile();
        Path objThumb = configFolder.resolve("extensions/object/NNNN-thumbnail/config.json");
        assertThat(objThumb).exists().isRegularFile();
        Path objMetafile = configFolder.resolve("extensions/object/NNNN-metafile/config.json");
        assertThat(objMetafile).exists().isRegularFile();
        Path objMetafileSchema = configFolder.resolve("extensions/object/NNNN-metafile/gocfl-info-1.0.json");
        assertThat(objMetafileSchema).exists().isRegularFile();

        // 4. Verify helper scripts (extracted by ThumbnailExtension.initConfig)
        Path psScript = configFolder.resolve("scripts/pdf2thumb.ps1");
        assertThat(psScript).exists().isRegularFile();
        Path shScript = configFolder.resolve("scripts/pdf2thumb.sh");
        assertThat(shScript).exists().isRegularFile();
        assertThat(tomlContent).contains("indexer.tika.enabled");
        assertThat(tomlContent).contains("indexer.siegfried.enabled");
    }

    @Test
    @DisplayName("Should support custom toml file and custom subfolder names")
    public void testCustomSubfolders(@TempDir Path tempDir) throws IOException {
        Path configFolder = tempDir.resolve("custom-config");

        int exitCode = GocflCli.execute(
                "initconfig",
                configFolder.toString(),
                "--toml", "my-gocfl.toml",
                "--extension-folder", "my-extensions",
                "--script-folder", "my-scripts"
        );
        assertThat(exitCode).isEqualTo(0);

        Path tomlFile = configFolder.resolve("my-gocfl.toml");
        assertThat(tomlFile).exists().isRegularFile();

        Path extFile = configFolder.resolve("my-extensions/object/initial/config.json");
        assertThat(extFile).exists().isRegularFile();

        Path scriptFile = configFolder.resolve("my-scripts/video2thumb.ps1");
        assertThat(scriptFile).exists().isRegularFile();
    }

    @Test
    @DisplayName("Should overwrite existing files only when --force is given")
    public void testForceOverwrite(@TempDir Path tempDir) throws IOException {
        Path configFolder = tempDir.resolve("force-test");
        Files.createDirectories(configFolder);

        Path tomlFile = configFolder.resolve("gocfl.toml");
        Files.writeString(tomlFile, "# Custom manual config");

        // First call without force: should not overwrite
        int exitCode = GocflCli.execute("initconfig", configFolder.toString());
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.readString(tomlFile)).isEqualTo("# Custom manual config");

        // Second call with --force: should overwrite
        exitCode = GocflCli.execute("initconfig", configFolder.toString(), "--force");
        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.readString(tomlFile)).isNotEqualTo("# Custom manual config");
        assertThat(Files.readString(tomlFile)).contains("defaultarea");
    }

    @Test
    @DisplayName("Should print help for initconfig command")
    public void testInitConfigHelp() {
        int exitCode = GocflCli.execute("initconfig", "--help");
        assertThat(exitCode).isEqualTo(0);
    }

    @Test
    @DisplayName("DefaultTemplates utility should load embedded default TOML")
    public void testDefaultTemplatesUtility() throws IOException {
        String defaultToml = DefaultTemplates.loadDefaultToml();
        assertThat(defaultToml).isNotBlank();
        assertThat(defaultToml).contains("defaultarea = \"content\"");
        assertThat(DefaultTemplates.EXTENSION_TEMPLATES).isNotEmpty();
        assertThat(DefaultTemplates.SCRIPT_TEMPLATES).isNotEmpty();
    }

    @Test
    @DisplayName("Should extract only selected storageroot and object extensions")
    public void testSelectiveExtensionsExtraction(@TempDir Path tempDir) {
        Path configFolder = tempDir.resolve("selective-config");

        int exitCode = GocflCli.execute(
                "initconfig",
                configFolder.toString(),
                "--storageroot-extensions", "0011-direct-clean-path-layout",
                "--object-extensions", "NNNN-metafile,nonexistent-ext",
                "--scripts=false"
        );
        assertThat(exitCode).isZero();

        assertThat(configFolder.resolve("extensions/storageroot/0011-direct-clean-path-layout/config.json")).exists();
        assertThat(configFolder.resolve("extensions/storageroot/0006-flat-omit-prefix-storage-layout/config.json")).doesNotExist();
        assertThat(configFolder.resolve("extensions/object/NNNN-metafile/config.json")).exists();
        assertThat(configFolder.resolve("extensions/object/NNNN-indexer/config.json")).doesNotExist();
    }

    @Test
    @DisplayName("Should write full TOML configuration when --fullconfig is set")
    public void testFullConfig(@TempDir Path tempDir) throws IOException {
        Path configFolder = tempDir.resolve("full-config");

        int exitCode = GocflCli.execute(
                "initconfig",
                configFolder.toString(),
                "--fullconfig",
                "--scripts=false"
        );
        assertThat(exitCode).isZero();

        String toml = Files.readString(configFolder.resolve("gocfl.toml"));
        assertThat(toml).contains("init.storagerootextensions");
        assertThat(toml).contains("add.objectextensions");
        assertThat(toml).contains("init.ocflversion");
        assertThat(toml).contains("log.level");
        assertThat(toml).contains("initconfig.storagerootextensions");
        assertThat(toml).contains("initconfig.objectextensions");
    }
}
