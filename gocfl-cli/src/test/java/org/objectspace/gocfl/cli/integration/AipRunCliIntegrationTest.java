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
package org.objectspace.gocfl.cli.integration;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests using {@code run-cli} scripts ({@code run-cli.ps1} / {@code run-cli.sh})
 * to validate OCFL workflows with {@code data/aiptest} test datasets, area metadata,
 * payload files, and various storage root and object extension configurations.
 *
 * @author Juergen Enge
 */
@DisplayName("AIP Run-CLI Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class AipRunCliIntegrationTest {

    private static Path repoRoot;
    private static Path aipTestDataDir;
    private static Path payloadDir;
    private static Path metaDir;
    private static Path extensionsDir;
    private static Path outputDir;

    @BeforeAll
    public static void setUpAll() throws Exception {
        repoRoot = findRepoRoot();
        aipTestDataDir = repoRoot.resolve("data").resolve("aiptest");
        payloadDir = aipTestDataDir.resolve("payload");
        metaDir = aipTestDataDir.resolve("meta");
        extensionsDir = aipTestDataDir.resolve("extensions");
        outputDir = aipTestDataDir.resolve("output");

        assertThat(Files.isDirectory(payloadDir)).isTrue();
        assertThat(Files.isDirectory(metaDir)).isTrue();
        assertThat(Files.isDirectory(extensionsDir)).isTrue();

        Files.createDirectories(outputDir);
    }

    private static Path findRepoRoot() {
        Path current = Path.of(".").toAbsolutePath().normalize();
        while (current != null) {
            if (Files.exists(current.resolve("pom.xml")) && Files.exists(current.resolve("gocfl-cli"))) {
                return current;
            }
            current = current.getParent();
        }
        return Path.of(".").toAbsolutePath().normalize();
    }

    private static void cleanDirectory(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (var stream = Files.walk(dir)) {
                stream.sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            }
        }
        Files.createDirectories(dir);
    }

    public record ProcessResult(int exitCode, String stdout, String stderr) {}

    public static ProcessResult executeRunCli(String... args) throws Exception {
        if (repoRoot == null) {
            repoRoot = findRepoRoot();
        }
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
        List<String> command = new ArrayList<>();
        if (isWindows) {
            Path script = repoRoot.resolve("gocfl-cli").resolve("run-cli.ps1");
            command.add("powershell.exe");
            command.add("-NoProfile");
            command.add("-ExecutionPolicy");
            command.add("Bypass");
            command.add("-File");
            command.add(script.toAbsolutePath().toString());
        } else {
            Path script = repoRoot.resolve("gocfl-cli").resolve("run-cli.sh");
            command.add("bash");
            command.add(script.toAbsolutePath().toString());
        }
        command.addAll(Arrays.asList(args));

        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(repoRoot.toFile());
        Process process = pb.start();

        String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        return new ProcessResult(exitCode, stdout, stderr);
    }

    @Test
    @DisplayName("Should create OCFL storage root with area metadata and subpath extension via run-cli")
    public void testCreateWithAreaMetadataAndSubpath() throws Exception {
        Path targetRepo = outputDir.resolve("repo-create-area");
        cleanDirectory(targetRepo);

        String objectId = "aip-object-001";
        Path objExt = extensionsDir.resolve("object-area-metafile");
        Path metaSource = aipTestDataDir.resolve("info.json");

        ProcessResult result = executeRunCli(
                "create",
                targetRepo.toString(),
                payloadDir.toString(),
                "-i", objectId,
                "-m", "Initial ingest with area metadata",
                "-u", "AIP Test User",
                "-a", "mailto:aip@unibas.ch",
                "--default-object-extensions", objExt.toString(),
                "--ext-NNNN-metafile-source", metaSource.toString()
        );

        assertThat(result.exitCode()).as("run-cli create failed: " + result.stderr()).isEqualTo(0);

        // Verify Storage Root
        StorageRoot storageRoot = Ocfl.loadStorageRoot(targetRepo, GocflExtensions.createFactory(), OcflLogger.nop());
        assertThat(storageRoot.objectExists(objectId)).isTrue();

        String relPath = storageRoot.idToFolder(objectId);
        Path objPath = targetRepo.resolve(relPath);

        // Verify Object Validity
        ValidationStatus status = Ocfl.validateObject(objPath);
        assertThat(status.isValid()).as("Validation errors: " + status.getErrors()).isTrue();

        // Verify Area Subpaths: payload in 'data', metadata in 'meta'
        Path v1Content = objPath.resolve("v1").resolve("content");
        assertThat(Files.isDirectory(v1Content.resolve("data"))).isTrue();
        assertThat(Files.exists(v1Content.resolve("meta").resolve("info.json"))).isTrue();

        // Validate via run-cli validate
        ProcessResult valResult = executeRunCli("validate", targetRepo.toString());
        assertThat(valResult.exitCode()).isEqualTo(0);
        assertThat(valResult.stdout()).contains("valid");
    }

    @Test
    @DisplayName("Should initialize storage root, add object with default extensions, update and extract via run-cli")
    public void testInitAddUpdateExtractLifecycle() throws Exception {
        Path targetRepo = outputDir.resolve("repo-lifecycle");
        Path extractDir = outputDir.resolve("extracted-lifecycle");
        cleanDirectory(targetRepo);
        cleanDirectory(extractDir);

        String objectId = "bel-123456";
        Path rootExt = extensionsDir.resolve("storageroot");
        Path objExt = extensionsDir.resolve("object");
        Path metaSource = aipTestDataDir.resolve("info.json");

        // 1. Init
        ProcessResult initRes = executeRunCli(
                "init",
                targetRepo.toString(),
                "--default-storageroot-extensions", rootExt.toString()
        );
        assertThat(initRes.exitCode()).as("run-cli init failed: " + initRes.stderr()).isEqualTo(0);

        // 2. Add
        ProcessResult addRes = executeRunCli(
                "add",
                targetRepo.toString(),
                payloadDir.resolve("text").toString(),
                "-i", objectId,
                "-m", "v1 commit with text payload",
                "--default-object-extensions", objExt.toString(),
                "--ext-NNNN-metafile-source", metaSource.toString()
        );
        assertThat(addRes.exitCode()).as("run-cli add failed: " + addRes.stderr()).isEqualTo(0);

        // 3. Update
        ProcessResult updRes = executeRunCli(
                "update",
                targetRepo.toString(),
                payloadDir.resolve("vector").toString(),
                "-i", objectId,
                "-m", "v2 update with vector payload",
                "--ext-NNNN-metafile-source", metaSource.toString()
        );
        assertThat(updRes.exitCode()).as("run-cli update failed: " + updRes.stderr()).isEqualTo(0);

        // 4. Extract
        ProcessResult extRes = executeRunCli(
                "extract",
                targetRepo.toString(),
                extractDir.toString(),
                "-i", objectId
        );
        assertThat(extRes.exitCode()).as("run-cli extract failed: " + extRes.stderr()).isEqualTo(0);

        // Verify extracted files exist
        assertThat(Files.list(extractDir).count()).isGreaterThan(0);

        // 5. Validate
        ProcessResult valRes = executeRunCli("validate", targetRepo.toString(), "-i", objectId);
        assertThat(valRes.exitCode()).isEqualTo(0);
        assertThat(valRes.stdout()).contains("valid");
    }

    @Test
    @DisplayName("Should test diverse storage root layout extensions individually via run-cli")
    public void testIndividualStorageRootLayoutExtensions() throws Exception {
        String[] layouts = {
                "storageroot-flat-direct",
                "storageroot-flat-omit-prefix",
                "storageroot-direct-clean",
                "storageroot-hashed-n-tuple"
        };

        for (String layoutName : layouts) {
            Path targetRepo = outputDir.resolve("repo-" + layoutName);
            cleanDirectory(targetRepo);

            Path layoutExt = extensionsDir.resolve(layoutName);
            String objectId = layoutName.contains("omit-prefix")
                    ? "namespace:layout-obj-" + layoutName.replace("storageroot-", "")
                    : "layout-obj-" + layoutName.replace("storageroot-", "");

            ProcessResult createRes = executeRunCli(
                    "create",
                    targetRepo.toString(),
                    payloadDir.resolve("text").toString(),
                    "-i", objectId,
                    "-m", "Testing layout " + layoutName,
                    "--default-storageroot-extensions", layoutExt.toString()
            );

            assertThat(createRes.exitCode()).as("Layout test failed for " + layoutName + ": " + createRes.stderr()).isEqualTo(0);

            StorageRoot storageRoot = Ocfl.loadStorageRoot(targetRepo, GocflExtensions.createFactory(), OcflLogger.nop());
            assertThat(storageRoot.objectExists(objectId)).isTrue();

            ProcessResult valRes = executeRunCli("validate", targetRepo.toString());
            assertThat(valRes.exitCode()).isEqualTo(0);
            assertThat(valRes.stdout()).contains("valid");
        }
    }

    @Test
    @DisplayName("Should test diverse object extensions individually via run-cli")
    public void testIndividualObjectExtensions() throws Exception {
        String[] objectExtensions = {
                "object-filesystem",
                "object-indexer",
                "object-digest-algorithms",
                "object-path-metafile"
        };

        for (String extName : objectExtensions) {
            Path targetRepo = outputDir.resolve("repo-" + extName);
            cleanDirectory(targetRepo);

            Path objExt = extensionsDir.resolve(extName);
            String objectId = "ext-obj-" + extName.replace("object-", "");

            List<String> args = new ArrayList<>(List.of(
                    "create",
                    targetRepo.toString(),
                    payloadDir.resolve("text").toString(),
                    "-i", objectId,
                    "-m", "Testing object extension " + extName,
                    "--default-object-extensions", objExt.toString()
            ));

            if (extName.contains("metafile")) {
                args.add("--ext-NNNN-metafile-source");
                args.add(aipTestDataDir.resolve("info.json").toString());
            }

            ProcessResult createRes = executeRunCli(args.toArray(new String[0]));
            assertThat(createRes.exitCode()).as("Extension test failed for " + extName + ": " + createRes.stderr()).isEqualTo(0);

            StorageRoot storageRoot = Ocfl.loadStorageRoot(targetRepo, GocflExtensions.createFactory(), OcflLogger.nop());
            assertThat(storageRoot.objectExists(objectId)).isTrue();

            ProcessResult valRes = executeRunCli("validate", targetRepo.toString(), "-i", objectId);
            assertThat(valRes.exitCode()).isEqualTo(0);
            assertThat(valRes.stdout()).contains("valid");
        }
    }
}
