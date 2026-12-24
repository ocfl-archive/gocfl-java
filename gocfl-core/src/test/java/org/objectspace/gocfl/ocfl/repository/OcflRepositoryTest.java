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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("OcflRepository High-Level Abstraction Tests")
public class OcflRepositoryTest {

    @Test
    @DisplayName("Complete Ingest, Update, Stream, Query, and Purge Lifecycle")
    public void testRepositoryLifecycle(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("my-storage-root");

        // 1. Initialize repository
        OcflRepository repo = Ocfl.createRepository(repoPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        assertThat(repo).isNotNull();

        String obj1Id = "item-123-456";
        assertThat(repo.containsObject(obj1Id)).isFalse();

        // 2. PutObject (Initial ingest from folder)
        Path stagingDir = tempDir.resolve("staging-v1");
        Files.createDirectories(stagingDir.resolve("sub"));
        Files.writeString(stagingDir.resolve("readme.txt"), "Welcome to OCFL v1", StandardCharsets.UTF_8);
        Files.writeString(stagingDir.resolve("sub/doc.txt"), "Document content v1", StandardCharsets.UTF_8);

        repo.putObject(obj1Id, stagingDir, VersionInfo.of("Initial ingest", "Alice", "alice@example.org"));
        assertThat(repo.containsObject(obj1Id)).isTrue();

        // 3. Describe Object at v1
        ObjectDetails detailsV1 = repo.describeObject(obj1Id);
        assertThat(detailsV1.objectId()).isEqualTo(obj1Id);
        assertThat(detailsV1.ocflVersion()).isEqualTo(OcflVersion.V1_1);
        assertThat(detailsV1.headVersion()).isEqualTo(VersionNumber.of(1));
        assertThat(detailsV1.getFileCount()).isEqualTo(2);
        assertThat(detailsV1.hasFile("readme.txt")).isTrue();
        assertThat(detailsV1.hasFile("sub/doc.txt")).isTrue();
        assertThat(detailsV1.getVersionCount()).isEqualTo(1);
        assertThat(detailsV1.versions().get(0).message()).isEqualTo("Initial ingest");
        assertThat(detailsV1.versions().get(0).userName()).isEqualTo("Alice");

        // 4. Open and read file at v1
        try (InputStream in = repo.openFile(obj1Id, "readme.txt")) {
            String content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertThat(content).isEqualTo("Welcome to OCFL v1");
        }

        // 5. UpdateObject (Version 2 with granular updates: add data, add stream, remove file)
        repo.updateObject(obj1Id, VersionInfo.of("Second release", "Bob", "bob@example.org"), updater -> {
            updater.addData("Welcome to OCFL v2 updated", "readme.txt");
            updater.addStream(new ByteArrayInputStream("Streamed log data".getBytes(StandardCharsets.UTF_8)), "logs/app.log");
            updater.removeFile("sub/doc.txt");
        });

        // 6. Describe Object at v2 and verify Java 21 Sequenced Collections & Optionals
        ObjectDetails detailsV2 = repo.describeObject(obj1Id);
        assertThat(detailsV2.headVersion()).isEqualTo(VersionNumber.of(2));
        assertThat(detailsV2.getVersionCount()).isEqualTo(2);
        assertThat(detailsV2.hasFile("readme.txt")).isTrue();
        assertThat(detailsV2.hasFile("logs/app.log")).isTrue();
        assertThat(detailsV2.hasFile("sub/doc.txt")).isFalse();

        // Optional and Sequenced Collections (Java 21)
        assertThat(repo.findObject(obj1Id)).isPresent().contains(detailsV2);
        assertThat(repo.findObject("non-existing-item")).isEmpty();
        assertThat(detailsV2.findDigest("readme.txt")).isPresent();
        assertThat(detailsV2.findDigest("unknown.txt")).isEmpty();
        assertThat(detailsV2.latestVersion()).isPresent()
                .hasValueSatisfying(v -> assertThat(v.versionNumber()).isEqualTo(VersionNumber.of(2)));
        assertThat(detailsV2.initialVersion()).isPresent()
                .hasValueSatisfying(v -> assertThat(v.versionNumber()).isEqualTo(VersionNumber.of(1)));
        assertThat(detailsV2.findVersion(VersionNumber.of(1))).isPresent()
                .hasValueSatisfying(v -> assertThat(v.userName()).isEqualTo("Alice"));
        assertThat(detailsV2.findVersion(VersionNumber.of(99))).isEmpty();

        // 7. Read HEAD vs V1 versioned files (both streams and ergonomic readString/readBytes/readFile)
        try (InputStream inHead = repo.openFile(obj1Id, "readme.txt")) {
            assertThat(new String(inHead.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("Welcome to OCFL v2 updated");
        }
        try (InputStream inV1 = repo.openFile(obj1Id, VersionNumber.of(1), "readme.txt")) {
            assertThat(new String(inV1.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("Welcome to OCFL v1");
        }
        try (InputStream inV1Doc = repo.openFile(obj1Id, VersionNumber.of(1), "sub/doc.txt")) {
            assertThat(new String(inV1Doc.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("Document content v1");
        }

        // Ergonomic reads
        assertThat(repo.readString(obj1Id, "readme.txt")).isEqualTo("Welcome to OCFL v2 updated");
        assertThat(repo.readString(obj1Id, VersionNumber.of(1), "readme.txt")).isEqualTo("Welcome to OCFL v1");
        assertThat(repo.readBytes(obj1Id, "readme.txt"))
                .isEqualTo("Welcome to OCFL v2 updated".getBytes(StandardCharsets.UTF_8));
        String readWithFunction = repo.readFile(obj1Id, "logs/app.log", in -> new String(in.readAllBytes(), StandardCharsets.UTF_8));
        assertThat(readWithFunction).isEqualTo("Streamed log data");

        // Specific Domain Exceptions
        assertThatThrownBy(() -> repo.openFile(obj1Id, "sub/doc.txt"))
                .isInstanceOf(OcflFileNotFoundException.class)
                .isInstanceOf(FileNotFoundException.class)
                .satisfies(e -> {
                    OcflFileNotFoundException fe = (OcflFileNotFoundException) e;
                    assertThat(fe.getObjectId()).isEqualTo(obj1Id);
                    assertThat(fe.getLogicalPath()).isEqualTo("sub/doc.txt");
                });

        assertThatThrownBy(() -> repo.describeObject("non-existing-item"))
                .isInstanceOf(OcflObjectNotFoundException.class)
                .isInstanceOf(FileNotFoundException.class)
                .satisfies(e -> {
                    OcflObjectNotFoundException oe = (OcflObjectNotFoundException) e;
                    assertThat(oe.getObjectId()).isEqualTo("non-existing-item");
                });

        // 8. Extract object to destination
        Path extractDir = tempDir.resolve("extracted");
        repo.getObject(obj1Id, extractDir);
        assertThat(extractDir.resolve("readme.txt")).hasContent("Welcome to OCFL v2 updated");
        assertThat(extractDir.resolve("logs/app.log")).hasContent("Streamed log data");
        assertThat(extractDir.resolve("sub/doc.txt")).doesNotExist();

        // 9. Add second object and test listObjectIds
        String obj2Id = "item-789-012";
        repo.updateObject(obj2Id, VersionInfo.of("Create obj2"), updater -> {
            updater.addData("Object 2 content", "data.json");
        });

        List<String> ids = repo.listObjectIds();
        assertThat(ids).containsExactlyInAnyOrder(obj1Id, obj2Id);

        // Lazy streaming (Java 21 Stream API)
        try (Stream<String> stream = repo.streamObjectIds()) {
            assertThat(stream.toList()).containsExactlyInAnyOrder(obj1Id, obj2Id);
        }

        // 10. Validation (uses Java 21 Virtual Threads)
        ValidationStatus valObj1 = repo.validateObject(obj1Id);
        assertThat(valObj1.isValid()).isTrue();
        assertThat(valObj1.getErrors()).isEmpty();

        ValidationStatus valRepo = repo.validateRepository();
        assertThat(valRepo.isValid()).isTrue();
        assertThat(valRepo.getErrors()).isEmpty();

        // 11. Purge object
        repo.purgeObject(obj2Id);
        assertThat(repo.containsObject(obj2Id)).isFalse();
        assertThat(repo.listObjectIds()).containsExactly(obj1Id);

        assertThatThrownBy(() -> repo.purgeObject(obj2Id))
                .isInstanceOf(OcflObjectNotFoundException.class);

        repo.close();
    }

    @Test
    @DisplayName("In-Memory Virtual FileSystem Repository")
    public void testInMemoryRepository() throws Exception {
        WritableFileSystem memFS = new MemoryFileSystem();
        OcflRepository repo = Ocfl.createRepository(memFS, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        String id = "mem-obj1";
        repo.updateObject(id, VersionInfo.of("Mem commit"), updater -> {
            updater.addData("Memory test data", "file.txt");
        });

        assertThat(repo.containsObject(id)).isTrue();
        ObjectDetails details = repo.describeObject(id);
        assertThat(details.getFileCount()).isEqualTo(1);
        assertThat(details.hasFile("file.txt")).isTrue();

        try (InputStream in = repo.openFile(id, "file.txt")) {
            assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("Memory test data");
        }

        repo.close();
        memFS.close();
    }
}
