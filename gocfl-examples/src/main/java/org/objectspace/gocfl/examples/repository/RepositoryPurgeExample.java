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

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Demonstrates purging (permanently deleting) an OCFL Object from an {@link OcflRepository}.
 * <p>
 * {@code purgeObject(id)} completely deletes the object's folder hierarchy, inventories,
 * and payload files from the storage root while leaving surrounding objects unaffected.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryPurgeExample -path <storage_root_path> -id <object_id>
 * }</pre>
 */
public class RepositoryPurgeExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "disposable-item-001");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryPurgeExample -path <storage_root_path> -id <object_id>");
            System.err.println("Example: java RepositoryPurgeExample -path ./my-repository -id item-123");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Purge Object Example");
        System.out.println("=================================================");
        System.out.println("Repository Path : " + repositoryPath);
        System.out.println("Target Object ID: " + idStr);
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
                // Ensure object exists to demonstrate purging
                if (!repository.containsObject(idStr)) {
                    System.out.println("[Bootstrap] Object '" + idStr + "' does not exist. Creating a temporary object for purge demo...");
                    repository.updateObject(idStr, VersionInfo.of("Temporary item to purge"), updater -> {
                        updater.addData("Temporary data file to be purged.", "temp/data.txt");
                    });
                    System.out.println("  Temporary object created.");
                    System.out.println();
                }

                // Step 2: Check object state before purge
                System.out.println("[Step 1] Object status before purge:");
                ObjectDetails details = repository.describeObject(idStr);
                System.out.println("  Object ID    : " + details.objectId());
                System.out.println("  Head Version : " + details.headVersion());
                System.out.println("  File Count   : " + details.getFileCount());
                System.out.println("  Exists in DB : " + repository.containsObject(idStr));
                System.out.println();

                // Step 3: Purge object
                System.out.println("[Step 2] Purging object '" + idStr + "'...");
                repository.purgeObject(idStr);
                System.out.println("  Object purged successfully from storage root.");
                System.out.println();

                // Step 4: Verify object no longer exists
                System.out.println("[Step 3] Verifying post-purge state:");
                boolean stillExists = repository.containsObject(idStr);
                System.out.println("  Contains Object: " + stillExists);
                if (!stillExists) {
                    System.out.println("  Confirmed: Object has been permanently removed.");
                } else {
                    System.err.println("  Warning: Object still reports as present!");
                }
            }

            System.out.println();
            System.out.println("Purge operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to purge object: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
