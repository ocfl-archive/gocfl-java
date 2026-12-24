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
package org.objectspace.gocfl.extensions.integration;

import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.extensions.digest0001.DigestAlgorithms0001Extension;
import org.objectspace.gocfl.extensions.digest0009.DigestAlgorithms0009Extension;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.objectspace.gocfl.utils.checksum.DigestRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end integration tests for {@code 0001-digest-algorithms} and {@code 0009-digest-algorithms}
 * extensions, covering all supported fixity digest algorithms, standard-compliant algorithm selection,
 * multi-version streaming, and fault injection.
 *
 * @author Juergen Enge
 */
@DisplayName("Fixity & Digest Algorithms Extensions Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class FixityDigestIntegrationTest {

    @Nested
    @DisplayName("0001-digest-algorithms Full Lifecycle & Verification")
    public class Extension0001LifecycleTests {

        @Test
        @DisplayName("Should populate all 5 algorithms in fixity block when all are requested (0001)")
        public void test0001AllAlgorithmsIntegration(@TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-0001");

            // 1. Create factory with 0001 extension
            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0001Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);
            obj.getInitializer().init("urn:uuid:0001-test-obj", DigestAlgorithm.SHA512, List.of());

            // 2. Commit Version 1 with multiple files
            try (VersionWriter writer = obj.startUpdate("v1 with 0001 fixities", "Fixity Tester", "mailto:test@example.org")) {
                writer.addData("Hello OCFL 0001 Extension!", "file1.txt");
                writer.addData("Second file with different content\nLine 2", "docs/file2.txt");
            }

            // 3. Inspect inventory.json fixity block
            Inventory inventory = obj.getInventory();
            assertThat(inventory).isNotNull();
            Fixity fixity = inventory.getFixity();
            assertThat(fixity).isNotNull();

            // All 5 algorithms from 0001 must be present
            List<DigestAlgorithm> expected0001Algorithms = List.of(
                    DigestAlgorithm.BLAKE2B_160,
                    DigestAlgorithm.BLAKE2B_256,
                    DigestAlgorithm.BLAKE2B_384,
                    DigestAlgorithm.SHA512,
                    DigestAlgorithm.SHA256
            );

            for (DigestAlgorithm alg : expected0001Algorithms) {
                Map<String, List<String>> digestMap = fixity.getMap().get(alg);
                assertThat(digestMap)
                        .as("Fixity block must contain entries for algorithm %s", alg.getIdentifier())
                        .isNotNull()
                        .isNotEmpty();
                assertThat(digestMap.size()).isEqualTo(2); // file1.txt and docs/file2.txt
            }

            // 4. Validate object
            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();

            // 5. Commit Version 2 with updates
            try (VersionWriter writer = obj.startUpdate("v2 with modified file", "Fixity Tester", "mailto:test@example.org")) {
                writer.addData("Updated content for file1 in version 2", "file1.txt");
                writer.addData("Brand new third file", "extra/file3.txt");
            }

            ValidationStatus statusV2 = Ocfl.validateObject(objectPath);
            assertThat(statusV2.isValid()).isTrue();
            assertThat(statusV2.getErrors()).isEmpty();
        }

        @Test
        @DisplayName("Should allow selecting a specific subset of algorithms via init() (0001)")
        public void test0001ConfigurableAlgorithmSubset(@TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-0001-subset");

            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0001Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);

            // Select only BLAKE2B-256 and SHA-256 for this object
            obj.getInitializer().init("urn:uuid:0001-subset", DigestAlgorithm.SHA512, List.of(
                    DigestAlgorithm.BLAKE2B_256, DigestAlgorithm.SHA256
            ));

            try (VersionWriter writer = obj.startUpdate("v1 subset", "Fixity Tester", "mailto:test@example.org")) {
                writer.addData("Subset payload", "data.txt");
            }

            Fixity fixity = obj.getInventory().getFixity();
            assertThat(fixity).isNotNull();

            // Only configured algorithms must be present
            assertThat(fixity.getMap().get(DigestAlgorithm.BLAKE2B_256)).isNotNull().isNotEmpty();
            assertThat(fixity.getMap().get(DigestAlgorithm.SHA256)).isNotNull().isNotEmpty();
            assertThat(fixity.getMap().get(DigestAlgorithm.BLAKE2B_160)).isNull();
            assertThat(fixity.getMap().get(DigestAlgorithm.BLAKE2B_384)).isNull();

            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();
        }

        @Test
        @DisplayName("Should reject algorithms not permitted by 0001 extension (e.g. SIZE or MD5)")
        public void test0001ForbiddenAlgorithmRejection(@TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-0001-forbidden");

            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0001Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);

            // 0001 does not allow SIZE
            assertThatThrownBy(() -> obj.getInitializer().init("urn:uuid:0001-forbidden", DigestAlgorithm.SHA512, List.of(DigestAlgorithm.SIZE)))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("Forbidden digest algorithm for fixity");
        }
    }

    @Nested
    @DisplayName("0009-digest-algorithms Full Lifecycle & Verification")
    public class Extension0009LifecycleTests {

        @Test
        @DisplayName("Should populate all 9 algorithms in fixity block when all are requested (0009)")
        public void test0009AllAlgorithmsIntegration(@TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-0009");

            // 1. Create factory with 0009 extension
            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);
            obj.getInitializer().init("urn:uuid:0009-test-obj", DigestAlgorithm.SHA512, List.of());

            String file1Content = "The quick brown fox jumps over the lazy dog";
            String file2Content = "Multi-line payload content for testing fixity digest calculation\nSecond line here\nThird line.";

            // 2. Commit Version 1
            try (VersionWriter writer = obj.startUpdate("v1 with 0009 fixities", "Fixity Tester", "mailto:test@example.org")) {
                writer.addData(file1Content, "fox.txt");
                writer.addData(file2Content, "payload.txt");
            }

            // 3. Inspect inventory.json fixity block
            Inventory inventory = obj.getInventory();
            assertThat(inventory).isNotNull();
            Fixity fixity = inventory.getFixity();
            assertThat(fixity).isNotNull();

            // All 9 algorithms from 0009 must be present
            List<DigestAlgorithm> expected0009Algorithms = List.of(
                    DigestAlgorithm.BLAKE2B_160,
                    DigestAlgorithm.BLAKE2B_256,
                    DigestAlgorithm.BLAKE2B_384,
                    DigestAlgorithm.BLAKE2B_512,
                    DigestAlgorithm.MD5,
                    DigestAlgorithm.SHA512,
                    DigestAlgorithm.SHA256,
                    DigestAlgorithm.SHA1,
                    DigestAlgorithm.SIZE
            );

            for (DigestAlgorithm alg : expected0009Algorithms) {
                Map<String, List<String>> digestMap = fixity.getMap().get(alg);
                assertThat(digestMap)
                        .as("Fixity block must contain entries for algorithm %s", alg.getIdentifier())
                        .isNotNull()
                        .isNotEmpty();
                assertThat(digestMap.size()).isEqualTo(2);
            }

            // 4. Verify exact hash values for known input "The quick brown fox jumps over the lazy dog"
            // MD5 of "The quick brown fox jumps over the lazy dog" = 9e107d9d372bb6826bd81d3542a419d6
            assertThat(fixity.getJsonMap().get("md5")).containsKey("9e107d9d372bb6826bd81d3542a419d6");

            // SHA-1 = 2fd4e1c67a2d28fced849ee1bb76e7391b93eb12
            assertThat(fixity.getJsonMap().get("sha1")).containsKey("2fd4e1c67a2d28fced849ee1bb76e7391b93eb12");

            // SHA-256 = d7a8fbb307d7809469ca9abcb0082e4f8d5651e46d3cdb762d02d0bf37c9e592
            assertThat(fixity.getJsonMap().get("sha256")).containsKey("d7a8fbb307d7809469ca9abcb0082e4f8d5651e46d3cdb762d02d0bf37c9e592");

            // Size in bytes = 43
            assertThat(fixity.getJsonMap().get("size")).containsKey("43");

            // 5. Validate object completely
            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();
        }

        @Test
        @DisplayName("Should allow selecting a specific subset of algorithms via init() (0009)")
        public void test0009ConfigurableAlgorithmSubset(@TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-0009-subset");

            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);

            // Select only MD5 and SIZE for this object
            obj.getInitializer().init("urn:uuid:0009-subset", DigestAlgorithm.SHA512, List.of(
                    DigestAlgorithm.MD5, DigestAlgorithm.SIZE
            ));

            try (VersionWriter writer = obj.startUpdate("v1 subset", "Fixity Tester", "mailto:test@example.org")) {
                writer.addData("Subset content for md5 and size", "data.txt");
            }

            Fixity fixity = obj.getInventory().getFixity();
            assertThat(fixity).isNotNull();

            assertThat(fixity.getMap().get(DigestAlgorithm.MD5)).isNotNull().isNotEmpty();
            assertThat(fixity.getMap().get(DigestAlgorithm.SIZE)).isNotNull().isNotEmpty();
            assertThat(fixity.getMap().get(DigestAlgorithm.SHA1)).isNull();
            assertThat(fixity.getMap().get(DigestAlgorithm.SHA256)).isNull();
            assertThat(fixity.getMap().get(DigestAlgorithm.BLAKE2B_512)).isNull();

            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();
        }
    }

    @Nested
    @DisplayName("Algorithm Matrix Verification & JCA Cross-Check")
    public class IndividualAlgorithmTests {

        @ParameterizedTest(name = "Algorithm: {0}")
        @EnumSource(value = DigestAlgorithm.class, names = {
                "BLAKE2B_160", "BLAKE2B_256", "BLAKE2B_384", "BLAKE2B_512",
                "MD5", "SHA1", "SHA256", "SHA512", "SIZE"
        })
        @DisplayName("Should compute correct fixity hash and pass validation for each algorithm")
        public void testEachAlgorithmIndividually(DigestAlgorithm algorithm, @TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-alg-" + algorithm.getIdentifier());

            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);
            obj.getInitializer().init("urn:uuid:test-" + algorithm.getIdentifier(), DigestAlgorithm.SHA512, List.of(algorithm));

            String testContent = "Test payload for algorithm " + algorithm.getIdentifier() + " with 1234567890 bytes.";
            byte[] bytes = testContent.getBytes(StandardCharsets.UTF_8);

            try (VersionWriter writer = obj.startUpdate("v1", "User", "mailto:u@example.org")) {
                writer.addData(testContent, "sample.txt");
            }

            // Verify fixity calculation
            Fixity fixity = obj.getInventory().getFixity();
            assertThat(fixity).isNotNull();
            Map<String, List<String>> digests = fixity.getMap().get(algorithm);
            assertThat(digests).isNotNull().hasSize(1);

            String actualCalculatedDigest = digests.keySet().iterator().next();

            // Compare with independently computed digest via JCA / DigestRegistry
            if (algorithm == DigestAlgorithm.SIZE) {
                assertThat(actualCalculatedDigest).isEqualTo(String.valueOf(bytes.length));
            } else {
                MessageDigest md = DigestRegistry.getDigest(algorithm.getIdentifier());
                byte[] expectedHashBytes = md.digest(bytes);
                String expectedHex = HexFormat.of().formatHex(expectedHashBytes);
                assertThat(actualCalculatedDigest).isEqualTo(expectedHex);
            }

            // Validate object
            ValidationStatus status = Ocfl.validateObject(objectPath);
            assertThat(status.isValid()).isTrue();
            assertThat(status.getErrors()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Fixity Corruption & Fault Injection Tests")
    public class FixityCorruptionFaultInjectionTests {

        @ParameterizedTest(name = "Corrupt Algorithm: {0}")
        @EnumSource(value = DigestAlgorithm.class, names = {
                "BLAKE2B_160", "BLAKE2B_256", "BLAKE2B_384", "BLAKE2B_512",
                "MD5", "SHA1", "SHA256", "SHA512", "SIZE"
        })
        @DisplayName("Should detect fixity digest corruption with ErrorCode E056")
        public void testFixityCorruptionDetection(DigestAlgorithm algorithm, @TempDir Path tempDir) throws Exception {
            Path objectPath = tempDir.resolve("obj-corrupt-" + algorithm.getIdentifier());

            ExtensionFactory extFactory = GocflExtensions.createFactory();
            extFactory.addObjectDefaultExtension(new DigestAlgorithms0009Extension());

            var objFactory = OcflFactory.createObjectFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
            OcflObject obj = objFactory.newObject();
            WritableFileSystem objFS = FileSystemUtils.openLocal(objectPath);
            obj.withWriteFS(objFS).withReadFS(objFS);
            obj.getInitializer().init("urn:uuid:corrupt-" + algorithm.getIdentifier(), DigestAlgorithm.SHA512, List.of());

            try (VersionWriter writer = obj.startUpdate("v1", "User", "mailto:u@example.org")) {
                writer.addData("Important data file needing fixity validation", "data.txt");
            }

            // Verify clean validation first
            ValidationStatus cleanStatus = Ocfl.validateObject(objectPath);
            assertThat(cleanStatus.isValid()).isTrue();

            // Sabotage: Corrupt the specific algorithm entry in inventory.json
            Path inventoryPath = objectPath.resolve("inventory.json");
            String originalInventory = Files.readString(inventoryPath, StandardCharsets.UTF_8);

            // Replace a valid digest with a corrupted one
            Fixity fixity = obj.getInventory().getFixity();
            Map<String, List<String>> digestMap = fixity.getMap().get(algorithm);
            String originalDigest = digestMap.keySet().iterator().next();
            String corruptedDigest = algorithm == DigestAlgorithm.SIZE ? "999999" : originalDigest.substring(0, originalDigest.length() - 1) + (originalDigest.endsWith("0") ? "1" : "0");

            String sabotagedInventory = originalInventory.replace("\"" + originalDigest + "\"", "\"" + corruptedDigest + "\"");
            Files.writeString(inventoryPath, sabotagedInventory, StandardCharsets.UTF_8);

            // Update sidecar to match modified inventory.json so that sidecar test passes and fixity check fails
            MessageDigest sha512 = MessageDigest.getInstance("SHA-512");
            String newSidecarHash = HexFormat.of().formatHex(sha512.digest(sabotagedInventory.getBytes(StandardCharsets.UTF_8)));
            Files.writeString(objectPath.resolve("inventory.json.sha512"), newSidecarHash + " inventory.json", StandardCharsets.UTF_8);

            // Validate and assert E056 (Fixity digest mismatch)
            ValidationStatus corruptedStatus = Ocfl.validateObject(objectPath);
            assertThat(corruptedStatus.isValid()).isFalse();
            assertThat(corruptedStatus.getErrors())
                    .anyMatch(err -> err.getCode() == ErrorCode.E056);
        }
    }
}
