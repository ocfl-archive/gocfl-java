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
import org.objectspace.gocfl.ocfl.repository.ObjectDetails;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.repository.VersionInfo;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Demonstrates granular, transactional mutations on an OCFL Object in an {@link OcflRepository}.
 * <p>
 * Uses {@code repository.updateObject(...)} and the {@link org.objectspace.gocfl.ocfl.repository.ObjectUpdater} callback
 * to add, update, rename, and remove files within a new sequential version.
 * Also demonstrates configuring auxiliary fixity digests (e.g. MD5 and SHA-1).
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryUpdateExample -path <storage_root_path> -id <object_id> [-message <msg>]
 * }</pre>
 */
public class RepositoryUpdateExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "item-001");
        String messageStr = cli.getOrDefault("message", "Apply updates: rename README, add summary, remove obsolete data");
        String userStr = cli.getOrDefault("user", "Curator Bob");
        String addressStr = cli.getOrDefault("address", "mailto:bob@example.org");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryUpdateExample -path <storage_root_path> -id <object_id> [-message <msg>]");
            System.err.println("Example: java RepositoryUpdateExample -path ./my-repository -id item-123");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Update Object Example");
        System.out.println("=================================================");
        System.out.println("Repository Path : " + repositoryPath);
        System.out.println("Object ID       : " + idStr);
        System.out.println("Commit Message  : " + messageStr);
        System.out.println("Committer       : " + userStr + " <" + addressStr + ">");
        System.out.println();

        try {
            // Step 1: Open or initialize repository
            OcflRepository repository;
            if (Files.exists(repositoryPath) && Files.exists(repositoryPath.resolve("0=ocfl_1.1"))) {
                repository = OcflRepository.of(repositoryPath);
            } else {
                repository = Ocfl.createRepository(repositoryPath, OcflVersion.V1_1, DigestAlgorithm.SHA512);
            }

            try (repository) {
                // Ensure object exists (create initial v1 if missing)
                if (!repository.containsObject(idStr)) {
                    System.out.println("[Bootstrap] Object '" + idStr + "' does not exist yet. Initializing with v1...");
                    repository.updateObject(idStr, VersionInfo.of("Initial v1 bootstrap"), updater -> {
                        updater.addData("# Initial Readme\nCreated prior to update demo.", "README.md");
                        updater.addData("id,item\n1,OldData\n", "data/records.csv");
                    });
                    System.out.println("  Initial v1 committed.");
                    System.out.println();
                }

                ObjectDetails beforeDetails = repository.describeObject(idStr);
                System.out.println("[Step 1] Current object state before update:");
                System.out.println("  Head Version : " + beforeDetails.headVersion());
                System.out.println("  File Count   : " + beforeDetails.getFileCount());

                // Step 2: Apply granular mutations in a new version commit
                System.out.println();
                System.out.println("[Step 2] Staging mutations via ObjectUpdater callback...");
                VersionInfo versionInfo = VersionInfo.of(messageStr, userStr, addressStr);

                repository.updateObject(idStr, versionInfo, updater -> {
                    // 1. Add new files from String content
                    updater.addData("{\"status\":\"published\",\"revised\":true}", "metadata/status.json");
                    System.out.println("  + Added file: metadata/status.json");

                    // 2. Add new files from InputStream
                    byte[] streamContent = "Executive Summary Report\nAll checks passed.\n".getBytes(StandardCharsets.UTF_8);
                    updater.addStream(new ByteArrayInputStream(streamContent), "reports/summary.txt");
                    System.out.println("  + Streamed file: reports/summary.txt");

                    // 3. Rename existing file
                    if (beforeDetails.hasFile("README.md")) {
                        updater.renameFile("README.md", "docs/README.txt");
                        System.out.println("  ~ Renamed file: README.md -> docs/README.txt");
                    }

                    // 4. Remove obsolete file
                    if (beforeDetails.hasFile("data/records.csv")) {
                        updater.removeFile("data/records.csv");
                        System.out.println("  - Removed file: data/records.csv");
                    }

                    // 5. Configure auxiliary fixity algorithms
                    updater.withFixity(DigestAlgorithm.MD5, DigestAlgorithm.SHA1);
                    System.out.println("  * Configured auxiliary fixity digests: MD5, SHA-1");
                });

                // Step 3: Verify new version state
                System.out.println();
                System.out.println("[Step 3] Verifying new version state:");
                ObjectDetails afterDetails = repository.describeObject(idStr);
                System.out.println("  New Head Version : " + afterDetails.headVersion());
                System.out.println("  Total Versions   : " + afterDetails.getVersionCount());
                System.out.println("  Active Files in Head State:");
                afterDetails.files().forEach((logicalPath, digest) ->
                        System.out.println("    - " + logicalPath + " (hash: " + digest.substring(0, Math.min(16, digest.length())) + "...)"));
            }

            System.out.println();
            System.out.println("Update operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to update object in repository: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
