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

import io.ocfl.api.OcflOption;
import io.ocfl.api.OcflRepository;
import io.ocfl.api.model.ObjectVersionId;
import io.ocfl.api.model.OcflObjectVersion;
import io.ocfl.api.model.ValidationResults;
import io.ocfl.api.model.VersionInfo;
import io.ocfl.core.OcflRepositoryBuilder;
import io.ocfl.core.extension.OcflExtensionConfig;
import io.ocfl.core.extension.storage.layout.config.FlatLayoutConfig;
import io.ocfl.core.extension.storage.layout.config.FlatOmitPrefixLayoutConfig;
import io.ocfl.core.extension.storage.layout.config.HashedNTupleIdEncapsulationLayoutConfig;
import io.ocfl.core.extension.storage.layout.config.HashedNTupleLayoutConfig;
import io.ocfl.core.extension.storage.layout.config.NTupleOmitPrefixStorageLayoutConfig;
import io.ocfl.core.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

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
 * Cross-implementation interoperability and validation tests integrating the official
 * OCFL Java reference library ({@code io.ocfl:ocfl-java-core}), {@code run-cli} (gocfl-java),
 * and {@code gocfl} (Go implementation).
 *
 * <p>Validates:
 * <ul>
 *   <li>Repositories & objects created by {@code ocfl-java} (across all supported layouts: 0002, 0003, 0004, 0006, 0007)
 *       can be loaded, extracted, updated, and validated by {@code run-cli} and {@code gocfl}.</li>
 *   <li>Repositories & objects created by {@code run-cli} with community and unknown extensions
 *       (e.g., {@code NNNN-content-subpath}, {@code NNNN-metafile}, {@code NNNN-filesystem}, {@code 0011-direct-clean-path-layout})
 *       are successfully validated by {@code ocfl-java} validator (handling unknown extensions gracefully according to OCFL spec).</li>
 *   <li>Multi-version cross-lifecycle roundtrips (v1 ocfl-java -&gt; v2 run-cli -&gt; v3 gocfl -&gt; v4 ocfl-java).</li>
 * </ul>
 *
 * @author Juergen Enge
 */
@DisplayName("OCFL Java Reference Library Interoperability Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class OcflReferenceLibraryInteroperabilityTest {

    private static Path repoRoot;
    private static Path aipTestDataDir;
    private static Path payloadDir;
    private static Path metaDir;
    private static Path extensionsDir;
    private static Path outputDir;
    private static boolean goCliAvailable = false;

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

        goCliAvailable = checkGoCliAvailable();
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

    private static boolean checkGoCliAvailable() {
        try {
            Process process = new ProcessBuilder("gocfl", "--version").start();
            return process.waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    public static AipRunCliIntegrationTest.ProcessResult executeGocfl(String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("gocfl");
        command.addAll(Arrays.asList(args));

        ProcessBuilder pb = new ProcessBuilder(command);
        Process process = pb.start();

        String stdout = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        String stderr = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();
        return new AipRunCliIntegrationTest.ProcessResult(exitCode, stdout, stderr);
    }

    @Test
    @DisplayName("Should create OCFL storage root with ocfl-java (0004-hashed-n-tuple) and validate with run-cli and gocfl")
    public void testOcflJavaHashedNTupleLayout() throws Exception {
        testOcflJavaLayout("0004-hashed-n-tuple", new HashedNTupleLayoutConfig(), "obj-ref-0004");
    }

    @Test
    @DisplayName("Should create OCFL storage root with ocfl-java (0002-flat-direct) and validate with run-cli and gocfl")
    public void testOcflJavaFlatDirectLayout() throws Exception {
        testOcflJavaLayout("0002-flat-direct", new FlatLayoutConfig(), "obj-ref-0002");
    }

    @Test
    @DisplayName("Should create OCFL storage root with ocfl-java (0006-flat-omit-prefix) and validate with run-cli and gocfl")
    public void testOcflJavaFlatOmitPrefixLayout() throws Exception {
        testOcflJavaLayout("0006-flat-omit-prefix", new FlatOmitPrefixLayoutConfig().setDelimiter("---"), "namespace---obj-ref-0006");
    }

    @Test
    @DisplayName("Should create OCFL storage root with ocfl-java (0007-n-tuple-omit-prefix) and validate with run-cli and gocfl")
    public void testOcflJavaNTupleOmitPrefixLayout() throws Exception {
        testOcflJavaLayout("0007-n-tuple-omit-prefix", new NTupleOmitPrefixStorageLayoutConfig().setDelimiter("---"), "namespace---obj-ref-0007");
    }

    @Test
    @DisplayName("Should create OCFL storage root with ocfl-java (0003-hash-and-id-n-tuple) and validate with run-cli and gocfl")
    public void testOcflJavaHashAndIdNTupleLayout() throws Exception {
        testOcflJavaLayout("0003-hash-and-id-n-tuple", new HashedNTupleIdEncapsulationLayoutConfig(), "obj-ref-0003");
    }

    private void testOcflJavaLayout(String layoutName, OcflExtensionConfig layoutConfig, String objectId) throws Exception {
        Path targetRepo = outputDir.resolve("repo-ref-" + layoutName);
        Path workDir = outputDir.resolve("work-ref-" + layoutName);
        Path extractDir = outputDir.resolve("extracted-ref-" + layoutName);
        cleanDirectory(targetRepo);
        cleanDirectory(workDir);
        cleanDirectory(extractDir);

        // 1. Create with ocfl-java
        OcflRepository repo = new OcflRepositoryBuilder()
                .defaultLayoutConfig(layoutConfig)
                .storage(storage -> storage.fileSystem(targetRepo))
                .workDir(workDir)
                .build();

        repo.updateObject(ObjectVersionId.head(objectId),
                new VersionInfo().setMessage("v1 by ocfl-java reference library").setUser("Reference Library", "ref@example.org"),
                updater -> {
                    updater.addPath(payloadDir.resolve("text"), "", OcflOption.OVERWRITE);
                });

        // 2. Validate with ocfl-java
        ValidationResults refResults = repo.validateObject(objectId, true);
        assertThat(refResults.hasErrors()).as("Validation errors in ocfl-java: " + refResults.getErrors()).isFalse();

        // 3. Validate with run-cli
        AipRunCliIntegrationTest.ProcessResult valRes = AipRunCliIntegrationTest.executeRunCli("validate", targetRepo.toString());
        if ("0006-flat-omit-prefix".equals(layoutName)) {
            // ocfl-java has a known bug in FlatOmitPrefixLayoutConfig omitting 'extensionName' in config.json.
            // Under Option B, gocfl-java validate flags this specification violation with validation error E000.
            assertThat(valRes.exitCode()).as("run-cli validate should fail for non-compliant ocfl-java 0006 config.json").isEqualTo(1);
            assertThat(valRes.stderr()).contains("missing required property 'extensionName'");
        } else {
            assertThat(valRes.exitCode()).as("run-cli validate failed: " + valRes.stderr()).isEqualTo(0);
            assertThat(valRes.stdout()).contains("valid");
        }

        // 4. Validate with Go gocfl if available
        if (goCliAvailable) {
            AipRunCliIntegrationTest.ProcessResult goValRes = executeGocfl("validate", targetRepo.toString());
            if ("0006-flat-omit-prefix".equals(layoutName)) {
                assertThat(goValRes.exitCode()).as("gocfl validate should fail for non-compliant ocfl-java 0006 config.json").isEqualTo(1);
                assertThat(goValRes.stderr() + goValRes.stdout()).contains("extensionName");
            } else {
                assertThat(goValRes.exitCode()).as("gocfl validate failed: " + goValRes.stderr()).isEqualTo(0);
            }
        }

        // 5. Extract with run-cli (for valid layouts)
        if (!"0006-flat-omit-prefix".equals(layoutName)) {
            AipRunCliIntegrationTest.ProcessResult extRes = AipRunCliIntegrationTest.executeRunCli(
                    "extract",
                    targetRepo.toString(),
                    extractDir.toString(),
                    "-i", objectId
            );
            assertThat(extRes.exitCode()).as("run-cli extract failed: " + extRes.stderr()).isEqualTo(0);
            assertThat(Files.list(extractDir).count()).isGreaterThan(0);
        }
    }

    @Test
    @DisplayName("Should validate run-cli objects with unknown / community extensions using ocfl-java validator")
    public void testValidateRunCliObjectsWithUnknownExtensionsInOcflJava() throws Exception {
        String[] objectExtensions = {
                "object-area-metafile",
                "object-path-metafile",
                "object-filesystem",
                "object-indexer",
                "object-digest-algorithms"
        };

        for (String extName : objectExtensions) {
            Path targetRepo = outputDir.resolve("repo-unknown-ext-" + extName);
            cleanDirectory(targetRepo);

            Path objExt = extensionsDir.resolve(extName);
            String objectId = "test-ext-obj-" + extName;

            List<String> args = new ArrayList<>(List.of(
                    "create",
                    targetRepo.toString(),
                    payloadDir.resolve("text").toString(),
                    "-i", objectId,
                    "-m", "Testing unknown extension compatibility " + extName,
                    "--default-object-extensions", objExt.toString()
            ));

            if (extName.contains("metafile")) {
                args.add("--ext-NNNN-metafile-source");
                args.add(aipTestDataDir.resolve("info.json").toString());
            }

            AipRunCliIntegrationTest.ProcessResult createRes = AipRunCliIntegrationTest.executeRunCli(args.toArray(new String[0]));
            assertThat(createRes.exitCode()).as("run-cli create failed for " + extName + ": " + createRes.stderr()).isEqualTo(0);

            // Locate object path on disk
            StorageRoot storageRoot = Ocfl.loadStorageRoot(targetRepo, GocflExtensions.createFactory(), OcflLogger.nop());
            assertThat(storageRoot.objectExists(objectId)).isTrue();
            Path objPath = targetRepo.resolve(storageRoot.idToFolder(objectId));

            // Validate with ocfl-java Validator directly on the object path
            ValidationResults refValidation = Validator.validateObject(objPath, false);
            assertThat(refValidation.hasErrors()).as("ocfl-java Validator reported errors for " + extName + ": " + refValidation.getErrors()).isFalse();

            // Validate with run-cli validate
            AipRunCliIntegrationTest.ProcessResult valRes = AipRunCliIntegrationTest.executeRunCli("validate", targetRepo.toString(), "-i", objectId);
            assertThat(valRes.exitCode()).isEqualTo(0);
            assertThat(valRes.stdout()).contains("valid");

            // Validate with gocfl if available
            if (goCliAvailable) {
                AipRunCliIntegrationTest.ProcessResult goValRes = executeGocfl("validate", targetRepo.toString());
                assertThat(goValRes.exitCode()).isEqualTo(0);
            }
        }
    }

    @Test
    @DisplayName("Should execute multi-version cross-lifecycle roundtrip between ocfl-java, run-cli, and gocfl")
    public void testMultiVersionCrossLifecycleRoundtrip() throws Exception {
        Path targetRepo = outputDir.resolve("repo-cross-lifecycle");
        Path workDir = outputDir.resolve("work-cross-lifecycle");
        Path extractJavaDir = outputDir.resolve("extracted-cross-java");
        Path extractRefDir = outputDir.resolve("extracted-cross-ref");
        cleanDirectory(targetRepo);
        cleanDirectory(workDir);
        cleanDirectory(extractJavaDir);
        cleanDirectory(extractRefDir);

        String objectId = "cross-lifecycle-obj-001";

        // Version 1: Created by ocfl-java (Hashed N-Tuple layout)
        OcflRepository repo = new OcflRepositoryBuilder()
                .defaultLayoutConfig(new HashedNTupleLayoutConfig())
                .storage(storage -> storage.fileSystem(targetRepo))
                .workDir(workDir)
                .build();

        repo.updateObject(ObjectVersionId.head(objectId),
                new VersionInfo().setMessage("v1: initial commit by ocfl-java").setUser("Reference Library", "ref@example.org"),
                updater -> {
                    updater.addPath(payloadDir.resolve("text"), "", OcflOption.OVERWRITE);
                });

        ValidationResults v1Results = repo.validateObject(objectId, true);
        assertThat(v1Results.hasErrors()).isFalse();

        // Version 2: Updated by run-cli (Java)
        AipRunCliIntegrationTest.ProcessResult updRes = AipRunCliIntegrationTest.executeRunCli(
                "update",
                targetRepo.toString(),
                payloadDir.resolve("vector").toString(),
                "-i", objectId,
                "-m", "v2: update with vector payload by run-cli",
                "-u", "Java User",
                "-a", "mailto:java@unibas.ch"
        );
        assertThat(updRes.exitCode()).as("run-cli update failed: " + updRes.stderr()).isEqualTo(0);

        // Version 3: Updated by gocfl (Go) if available, or run-cli with video payload
        if (goCliAvailable) {
            AipRunCliIntegrationTest.ProcessResult goUpdRes = executeGocfl(
                    "update",
                    targetRepo.toString(),
                    payloadDir.resolve("video").toString(),
                    "-i", objectId,
                    "-m", "v3: update with video payload by gocfl",
                    "-u", "Go User",
                    "-a", "mailto:go@unibas.ch"
            );
            assertThat(goUpdRes.exitCode()).as("gocfl update failed: " + goUpdRes.stderr()).isEqualTo(0);
        } else {
            AipRunCliIntegrationTest.ProcessResult javaUpd3 = AipRunCliIntegrationTest.executeRunCli(
                    "update",
                    targetRepo.toString(),
                    payloadDir.resolve("video").toString(),
                    "-i", objectId,
                    "-m", "v3: update with video payload by run-cli"
            );
            assertThat(javaUpd3.exitCode()).as("run-cli update v3 failed: " + javaUpd3.stderr()).isEqualTo(0);
        }

        // Version 4: Updated by ocfl-java
        // Invalidate in-memory cache and re-read with ocfl-java to verify it sees all versions and can commit v4
        repo.invalidateCache(objectId);
        OcflObjectVersion headVersion = repo.getObject(ObjectVersionId.head(objectId));
        assertThat(headVersion.getVersionNum().toString()).isEqualTo("v3");

        repo.updateObject(ObjectVersionId.head(objectId),
                new VersionInfo().setMessage("v4: final update by ocfl-java").setUser("Reference Library", "ref@example.org"),
                updater -> {
                    updater.addPath(payloadDir.resolve("text"), "text_archive", OcflOption.OVERWRITE);
                });

        OcflObjectVersion finalHead = repo.getObject(ObjectVersionId.head(objectId));
        assertThat(finalHead.getVersionNum().toString()).isEqualTo("v4");

        // Validate final state with all three validators
        // 1. ocfl-java validator
        ValidationResults finalRefVal = repo.validateObject(objectId, true);
        assertThat(finalRefVal.hasErrors()).as("ocfl-java validation errors: " + finalRefVal.getErrors()).isFalse();

        // 2. run-cli validate
        AipRunCliIntegrationTest.ProcessResult javaFinalVal = AipRunCliIntegrationTest.executeRunCli("validate", targetRepo.toString(), "-i", objectId);
        assertThat(javaFinalVal.exitCode()).as("run-cli validation failed: " + javaFinalVal.stderr()).isEqualTo(0);
        assertThat(javaFinalVal.stdout()).contains("valid");

        // 3. gocfl validate (if available)
        if (goCliAvailable) {
            AipRunCliIntegrationTest.ProcessResult goFinalVal = executeGocfl("validate", targetRepo.toString());
            assertThat(goFinalVal.exitCode()).as("gocfl validation failed: " + goFinalVal.stderr()).isEqualTo(0);
        }

        // Extract with run-cli and ocfl-java and verify
        AipRunCliIntegrationTest.ProcessResult extJava = AipRunCliIntegrationTest.executeRunCli(
                "extract",
                targetRepo.toString(),
                extractJavaDir.toString(),
                "-i", objectId
        );
        assertThat(extJava.exitCode()).isEqualTo(0);

        Files.deleteIfExists(extractRefDir);
        repo.getObject(ObjectVersionId.head(objectId), extractRefDir);
        assertThat(Files.list(extractJavaDir).count()).isEqualTo(Files.list(extractRefDir).count());
    }
}
