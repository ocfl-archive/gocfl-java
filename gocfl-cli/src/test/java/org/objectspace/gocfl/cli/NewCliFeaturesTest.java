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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("VFS, Global Flags, Stat, ExtractMeta, and Test Command Tests")
public class NewCliFeaturesTest {

    @Test
    @DisplayName("Should run create, validate, stat, extractmeta via vfs:/ URI and global --config")
    public void testEndToEndVfsWorkflow(@TempDir Path tempDir) throws Exception {
        Path vfsBase = tempDir.resolve("vfs-root");
        Files.createDirectories(vfsBase);
        Path sourceDir = tempDir.resolve("source");
        Files.createDirectories(sourceDir);
        Files.writeString(sourceDir.resolve("hello.txt"), "Hello VFS OCFL!", StandardCharsets.UTF_8);

        Path configFile = tempDir.resolve("gocfl.toml");
        String baseForward = vfsBase.toAbsolutePath().toString().replace("\\", "/");
        Files.writeString(configFile, """
                [log]
                level = "WARN"

                [vfs.archive]
                type = "os"
                readonly = false

                [vfs.archive.os]
                basedir = "%s"
                """.formatted(baseForward), StandardCharsets.UTF_8);

        // create storage root & initial object via vfs:/archive/repo
        int createExit = GocflCli.execute(
                "--config", configFile.toString(),
                "create",
                "vfs:/archive/repo",
                sourceDir.toString(),
                "-i", "obj-vfs-1",
                "-q"
        );
        assertThat(createExit).isZero();

        // validate via vfs://archive/repo with global --log-level override
        int validateExit = GocflCli.execute(
                "--config", configFile.toString(),
                "--log-level", "ERROR",
                "validate",
                "vfs://archive/repo",
                "-q"
        );
        assertThat(validateExit).isZero();

        // stat via alias info
        ByteArrayOutputStream statOut = new ByteArrayOutputStream();
        PrintStream origOut = System.out;
        int statExit;
        try {
            System.setOut(new PrintStream(statOut, true, StandardCharsets.UTF_8));
            statExit = GocflCli.execute(
                    "--config", configFile.toString(),
                    "info",
                    "vfs:/archive/repo",
                    "-i", "obj-vfs-1",
                    "--stat-info", "Objects,ObjectVersions",
                    "-q"
            );
        } finally {
            System.setOut(origOut);
        }
        assertThat(statExit).isZero();
        assertThat(statOut.toString(StandardCharsets.UTF_8)).isNotBlank();

        // extractmeta JSON to file + obfuscated
        Path metaFile = tempDir.resolve("meta.json");
        int metaExit = GocflCli.execute(
                "--config", configFile.toString(),
                "extractmeta",
                "vfs:/archive/repo",
                "-i", "obj-vfs-1",
                "--format", "json",
                "--output", metaFile.toString(),
                "-q"
        );
        assertThat(metaExit).isZero();
        String json = Files.readString(metaFile, StandardCharsets.UTF_8);
        assertThat(json).contains("obj-vfs-1");

        Path obfMetaFile = tempDir.resolve("meta-obf.json");
        int obfExit = GocflCli.execute(
                "--config", configFile.toString(),
                "extractmeta",
                "vfs:/archive/repo",
                "-i", "obj-vfs-1",
                "--obfuscate",
                "--output", obfMetaFile.toString(),
                "-q"
        );
        assertThat(obfExit).isZero();
        String obfJson = Files.readString(obfMetaFile, StandardCharsets.UTF_8);
        assertThat(obfJson).doesNotContain("obj-vfs-1");
    }

    @Test
    @DisplayName("Should execute test command on fixture directory and write markdown report")
    public void testFixtureCommand(@TempDir Path tempDir) throws Exception {
        Path fixtures = tempDir.resolve("fixtures");
        Path goodObj = fixtures.resolve("good-objects").resolve("sample-good");
        Files.createDirectories(tempDir.resolve("src"));
        Files.writeString(tempDir.resolve("src").resolve("a.txt"), "content", StandardCharsets.UTF_8);

        Path sr = tempDir.resolve("sr");
        assertThat(GocflCli.execute("create", sr.toString(), tempDir.resolve("src").toString(), "-i", "sample-good", "-q")).isZero();
        // Copy created object folder into good-objects/sample-good
        try (var stream = Files.walk(sr)) {
            Path objRoot = stream
                    .filter(p -> p.getFileName().toString().equals("0=ocfl_object_1.1"))
                    .findFirst()
                    .orElseThrow()
                    .getParent();
            Files.createDirectories(goodObj);
            try (var copyStream = Files.walk(objRoot)) {
                copyStream.forEach(srcPath -> {
                    try {
                        Path dest = goodObj.resolve(objRoot.relativize(srcPath));
                        if (Files.isDirectory(srcPath)) {
                            Files.createDirectories(dest);
                        } else {
                            Files.copy(srcPath, dest);
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
            }
        }

        Path reportFile = tempDir.resolve("report.md");
        int testExit = GocflCli.execute(
                "test",
                fixtures.toString(),
                "--report-md", reportFile.toString(),
                "-q"
        );
        assertThat(testExit).isZero();
        String report = Files.readString(reportFile, StandardCharsets.UTF_8);
        assertThat(report).contains("PASS").contains("sample-good");
    }
}
