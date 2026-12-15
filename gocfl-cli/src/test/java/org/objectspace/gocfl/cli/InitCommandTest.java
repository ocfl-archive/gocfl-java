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

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for the {@code init} command of {@link GocflCli}.
 *
 * @author Juergen Enge
 */
@DisplayName("CLI Init Command Tests")
public class InitCommandTest {

    @Test
    @DisplayName("Should initialize OCFL 1.1 storage root with default options")
    public void testInitDefaultStorageRoot(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-11");

        int exitCode = GocflCli.execute("init", rootPath.toString());
        assertThat(exitCode).isEqualTo(0);

        // Verify Storage Root artifacts
        assertThat(Files.exists(rootPath)).isTrue();
        assertThat(Files.exists(rootPath.resolve("0=ocfl_1.1"))).isTrue();
        assertThat(Files.exists(rootPath.resolve("ocfl_spec_1.1.md"))).isTrue();

        // Verify loaded via Ocfl facade
        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_1);
    }

    @Test
    @DisplayName("Should initialize OCFL 1.0 storage root when specified")
    public void testInitOcfl10StorageRoot(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-10");

        int exitCode = GocflCli.execute("init", rootPath.toString(), "--ocfl-version", "1.0", "-d", "sha256");
        assertThat(exitCode).isEqualTo(0);

        assertThat(Files.exists(rootPath.resolve("0=ocfl_1.0"))).isTrue();
        assertThat(Files.exists(rootPath.resolve("ocfl_spec_1.0.md"))).isTrue();

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_0);
    }

    @Test
    @DisplayName("Should initialize OCFL 2.0 storage root when specified")
    public void testInitOcfl20StorageRoot(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-20");

        int exitCode = GocflCli.execute("init", rootPath.toString(), "-v", "2.0");
        assertThat(exitCode).isEqualTo(0);

        assertThat(Files.exists(rootPath.resolve("0=ocfl_2.0"))).isTrue();

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V2_0);
    }

    @Test
    @DisplayName("Should fail when invalid OCFL version is provided")
    public void testInitInvalidVersion(@TempDir Path tempDir) {
        Path rootPath = tempDir.resolve("repo-invalid");

        int exitCode = GocflCli.execute("init", rootPath.toString(), "--ocfl-version", "9.9");
        assertThat(exitCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should fail when invalid digest algorithm is provided")
    public void testInitInvalidDigest(@TempDir Path tempDir) {
        Path rootPath = tempDir.resolve("repo-invalid-digest");

        int exitCode = GocflCli.execute("init", rootPath.toString(), "--digest", "unknown-algo");
        assertThat(exitCode).isNotEqualTo(0);
    }

    @Test
    @DisplayName("Should display root CLI help output")
    public void testRootHelpOutput() {
        StringWriter out = new StringWriter();
        CommandLine cmd = GocflCli.createCommandLine();
        cmd.setOut(new PrintWriter(out));

        int exitCode = cmd.execute("--help");
        assertThat(exitCode).isEqualTo(0);
        assertThat(out.toString()).contains("Usage: gocfl", "init", "Commands:");
    }

    @Test
    @DisplayName("Should display init command help output without version option")
    public void testInitHelpOutput() {
        StringWriter out = new StringWriter();
        CommandLine cmd = GocflCli.createCommandLine();
        cmd.setOut(new PrintWriter(out));

        int exitCode = cmd.execute("init", "--help");
        assertThat(exitCode).isEqualTo(0);
        String helpOutput = out.toString();
        assertThat(helpOutput).contains("Usage: gocfl init", "--ocfl-version", "--digest", "--s3-endpoint", "--s3-region");
        assertThat(helpOutput).doesNotContain("-V", "--version");
    }

    @Test
    @DisplayName("Should reject --version on subcommand")
    public void testInitVersionNotSupported() {
        StringWriter err = new StringWriter();
        CommandLine cmd = GocflCli.createCommandLine();
        cmd.setErr(new PrintWriter(err));

        int exitCode = cmd.execute("init", "some/path", "--version");
        assertThat(exitCode).isNotEqualTo(0);
        assertThat(err.toString()).contains("Unknown option: '--version'");
    }

    @Test
    @DisplayName("Should accept S3 options during init")
    public void testInitWithS3Options(@TempDir Path tempDir) {
        Path rootPath = tempDir.resolve("repo-s3-flags");

        int exitCode = GocflCli.execute(
                "init",
                rootPath.toString(),
                "--s3-endpoint", "http://localhost:9000",
                "--s3-region", "us-east-1",
                "--s3-access-key-id", "minioadmin",
                "--s3-secret-access-key", "minioadmin"
        );

        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(rootPath.resolve("0=ocfl_1.1"))).isTrue();
        assertThat(System.getProperty("aws.endpointUrl.s3")).isEqualTo("http://localhost:9000");
        assertThat(System.getProperty("aws.region")).isEqualTo("us-east-1");
    }

    @Test
    @DisplayName("Should display CLI version information")
    public void testVersionOutput() {
        StringWriter out = new StringWriter();
        CommandLine cmd = GocflCli.createCommandLine();
        cmd.setOut(new PrintWriter(out));

        int exitCode = cmd.execute("--version");
        assertThat(exitCode).isEqualTo(0);
        assertThat(out.toString()).contains("gocfl-java", "OCFL Specification:");
    }

    @Test
    @DisplayName("Should initialize storage root with initial extension directory")
    public void testInitWithDefaultStorageRootExtensions(@TempDir Path tempDir) throws Exception {
        Path extDir = tempDir.resolve("ext-configs");
        Path pairTreeDir = extDir.resolve("0002-flat-direct-storage-layout");
        Files.createDirectories(pairTreeDir);
        Files.writeString(pairTreeDir.resolve("config.json"), "{\"extensionName\": \"0002-flat-direct-storage-layout\"}");

        Path rootPath = tempDir.resolve("repo-ext");

        int exitCode = GocflCli.execute(
                "init",
                rootPath.toString(),
                "--default-storageroot-extensions", extDir.toString()
        );

        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(rootPath.resolve("0=ocfl_1.1"))).isTrue();
        assertThat(Files.exists(rootPath.resolve("ocfl_layout.json"))).isTrue();
        assertThat(Files.readString(rootPath.resolve("ocfl_layout.json"))).contains("0002-flat-direct-storage-layout");
    }

    @Test
    @DisplayName("Should initialize storage root using settings from custom TOML config file")
    public void testInitWithConfigFile(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("repo-toml-init");
        Path configFile = tempDir.resolve("init-config.toml");

        Files.writeString(configFile, """
                [Init]
                OCFLVersion = "1.0"
                DigestAlgorithm = "sha256"
                """);

        int exitCode = GocflCli.execute(
                "init",
                rootPath.toString(),
                "-c", configFile.toString()
        );

        assertThat(exitCode).isEqualTo(0);
        assertThat(Files.exists(rootPath.resolve("0=ocfl_1.0"))).isTrue();

        StorageRoot storageRoot = Ocfl.loadStorageRoot(rootPath);
        assertThat(storageRoot.getVersion()).isEqualTo(OcflVersion.V1_0);
    }
}
