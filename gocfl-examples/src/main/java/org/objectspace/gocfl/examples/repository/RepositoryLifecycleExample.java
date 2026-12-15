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
package org.objectspace.gocfl.examples.repository;

import org.objectspace.gocfl.examples.common.CliArgs;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Comprehensive all-in-one demonstration of the {@link OcflRepository} lifecycle.
 * <p>
 * Walks through the complete developer workflow:
 * <ol>
 *   <li>Repository initialization with storage root and in-memory locking</li>
 *   <li>Initial directory ingestion committing Version 1 ({@code v1})</li>
 *   <li>Granular transactional update committing Version 2 ({@code v2}) with file additions, renames, and deletions</li>
 *   <li>Direct file reading and stream processing</li>
 *   <li>Metadata inspection and version history exploration</li>
 *   <li>Specification conformance validation (object and storage root)</li>
 *   <li>Version payload extraction to local disk</li>
 *   <li>Object listing and final object purging</li>
 * </ol>
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryLifecycleExample -path <storage_root_path> [-id <object_id>]
 * }</pre>
 */
public class RepositoryLifecycleExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "lifecycle-demo-001");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryLifecycleExample -path <storage_root_path> [-id <object_id>]");
            System.err.println("Example: java RepositoryLifecycleExample -path ./my-repository -id demo-item");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Full Lifecycle Walkthrough");
        System.out.println("=================================================");
        System.out.println("Repository Path : " + repositoryPath);
        System.out.println("Object ID       : " + idStr);
        System.out.println();

        try {
            // [1] Initialize Repository
            System.out.println("[Step 1/8] Initializing OCFL Repository...");
            OcflRepository repository = Ocfl.createRepository(repositoryPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);

            try (repository) {
                System.out.println("  Storage Root initialized at: " + repositoryPath);
                System.out.println("  OCFL Version               : " + repository.getStorageRoot().getVersion().getVersion());
                System.out.println();

                // [2] Ingest Initial Directory (v1)
                System.out.println("[Step 2/8] Creating Object & Committing Version 1 (v1)...");
                Path v1Source = Files.createTempDirectory("ocfl-v1-src-");
                try {
                    Files.writeString(v1Source.resolve("README.md"), "# Lifecycle Demo\nInitial deposit of files.", StandardCharsets.UTF_8);
                    Files.createDirectories(v1Source.resolve("data"));
                    Files.writeString(v1Source.resolve("data/records.csv"), "id,val\n1,100\n2,200\n", StandardCharsets.UTF_8);
                    Files.createDirectories(v1Source.resolve("config"));
                    Files.writeString(v1Source.resolve("config/app.json"), "{\"env\":\"prod\",\"version\":1}", StandardCharsets.UTF_8);

                    repository.putObject(idStr, v1Source, VersionInfo.of("Version 1 initial commit", "Archivist Alice", "alice@example.org"));
                    System.out.println("  v1 committed successfully.");
                } finally {
                    try (var s = Files.walk(v1Source)) {
                        s.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                            try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                        });
                    }
                }
                System.out.println();

                // [3] Apply Staged Mutations (v2)
                System.out.println("[Step 3/8] Applying Granular Mutations for Version 2 (v2)...");
                repository.updateObject(idStr, VersionInfo.of("Version 2: updates and renames", "Curator Bob", "bob@example.org"), updater -> {
                    updater.addData("# Lifecycle Demo (Revised)\nUpdated in version 2.", "docs/README.md");
                    updater.renameFile("README.md", "docs/README.old.md");
                    updater.removeFile("data/records.csv");
                    updater.addData("{\"env\":\"prod\",\"version\":2,\"status\":\"active\"}", "config/app.json");
                    updater.withFixity(DigestAlgorithm.MD5, DigestAlgorithm.SHA1);
                });
                System.out.println("  v2 committed with additions, renames, removals, and auxiliary fixities.");
                System.out.println();

                // [4] Direct Reading
                System.out.println("[Step 4/8] Reading File Contents Directly...");
                String readmeV2 = repository.readString(idStr, VersionNumber.from("v2"), "docs/README.md");
                System.out.println("  Content of docs/README.md in v2: \"" + readmeV2.replace("\n", " \\ ") + "\"");
                String readmeV1 = repository.readString(idStr, VersionNumber.V1, "README.md");
                System.out.println("  Content of README.md in v1     : \"" + readmeV1.replace("\n", " \\ ") + "\"");
                System.out.println();

                // [5] Metadata & History Inspection
                System.out.println("[Step 5/8] Inspecting Object Metadata & Version History...");
                ObjectDetails details = repository.describeObject(idStr);
                System.out.println("  Object ID        : " + details.objectId());
                System.out.println("  Head Version     : " + details.headVersion());
                System.out.println("  Total Versions   : " + details.getVersionCount());
                System.out.println("  Active Files     : " + details.getFileCount());
                for (ObjectDetails.VersionDetail v : details.versions()) {
                    System.out.println("    * " + v.versionNumber() + " (" + v.created() + ") by " + v.userName() + ": " + v.message());
                }
                System.out.println();

                // [6] Specification Validation
                System.out.println("[Step 6/8] Validating Object and Repository...");
                ValidationStatus objValidation = repository.validateObject(idStr);
                System.out.println("  Object Validation Status    : " + (objValidation.isValid() ? "VALID" : "INVALID"));
                ValidationStatus repoValidation = repository.validateRepository();
                System.out.println("  Repository Validation Status: " + (repoValidation.isValid() ? "VALID" : "INVALID"));
                System.out.println();

                // [7] Version Extraction
                System.out.println("[Step 7/8] Extracting Head Version Payload...");
                Path extractDest = Files.createTempDirectory("ocfl-extracted-lifecycle-");
                try {
                    repository.getObject(idStr, extractDest);
                    System.out.println("  Extracted HEAD files to: " + extractDest);
                    try (var s = Files.walk(extractDest)) {
                        s.filter(Files::isRegularFile).forEach(p ->
                                System.out.println("    - " + extractDest.relativize(p).toString().replace('\\', '/')));
                    }
                } finally {
                    try (var s = Files.walk(extractDest)) {
                        s.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                            try { Files.deleteIfExists(p); } catch (Exception ignored) {}
                        });
                    }
                }
                System.out.println();

                // [8] Listing and Purging
                System.out.println("[Step 8/8] Listing Objects & Purging Lifecycle Item...");
                System.out.println("  Objects before purge: " + repository.listObjectIds());
                repository.purgeObject(idStr);
                System.out.println("  Object purged. Contains object: " + repository.containsObject(idStr));
                System.out.println("  Objects after purge : " + repository.listObjectIds());
            }

            System.out.println();
            System.out.println("Full repository lifecycle walkthrough finished successfully!");
        } catch (Exception e) {
            System.err.println("Lifecycle example failed: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
