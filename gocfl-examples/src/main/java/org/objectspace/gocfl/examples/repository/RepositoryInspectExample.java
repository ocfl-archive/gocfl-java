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
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Demonstrates inspecting objects, version histories, manifests, and validation reports in an {@link OcflRepository}.
 * <p>
 * Uses {@code listObjectIds()}, {@code describeObject(id)}, {@code validateObject(id)}, and {@code validateRepository()}
 * to explore repository contents and check spec conformance.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryInspectExample -path <storage_root_path> [-id <object_id>]
 * }</pre>
 */
public class RepositoryInspectExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.get("id");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryInspectExample -path <storage_root_path> [-id <object_id>]");
            System.err.println("Example: java RepositoryInspectExample -path ./my-repository [-id item-123]");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Inspect & Validate Example");
        System.out.println("=================================================");
        System.out.println("Repository Path: " + repositoryPath);
        if (idStr != null) {
            System.out.println("Target Object  : " + idStr);
        }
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
                // Ensure at least one object exists for inspection if repository is empty
                List<String> objectIds = repository.listObjectIds();
                if (objectIds.isEmpty() && (idStr == null || idStr.isBlank())) {
                    String sampleId = "sample-item-001";
                    System.out.println("[Bootstrap] Repository is empty. Creating sample object '" + sampleId + "'...");
                    repository.updateObject(sampleId, VersionInfo.of("Initial sample object"), updater -> {
                        updater.addData("# Sample Dataset\nSample content for inspection.", "README.md");
                        updater.addData("{\"status\":\"ok\"}", "config/status.json");
                    });
                    objectIds = repository.listObjectIds();
                    System.out.println("  Sample object created.");
                    System.out.println();
                }

                // Step 2: List all object identifiers
                System.out.println("[Step 1] Object Identifiers in Repository (" + objectIds.size() + " total):");
                for (String oid : objectIds) {
                    System.out.println("  * " + oid);
                }
                System.out.println();

                // Step 3: Inspect specific object or all objects
                List<String> targetIds = (idStr != null && !idStr.isBlank()) ? List.of(idStr) : objectIds;

                for (String oid : targetIds) {
                    if (!repository.containsObject(oid)) {
                        System.out.println("Object '" + oid + "' does not exist in repository.");
                        continue;
                    }

                    System.out.println("=================================================");
                    System.out.println("  Object Details: " + oid);
                    System.out.println("=================================================");
                    ObjectDetails details = repository.describeObject(oid);
                    System.out.println("  OCFL Spec Version : " + details.ocflVersion().getVersion());
                    System.out.println("  Head Version      : " + details.headVersion());
                    System.out.println("  Digest Algorithm  : " + details.digestAlgorithm().getIdentifier());
                    System.out.println("  Total Versions    : " + details.getVersionCount());
                    System.out.println("  Active Files      : " + details.getFileCount());
                    System.out.println();

                    System.out.println("  Version History:");
                    for (ObjectDetails.VersionDetail v : details.versions()) {
                        System.out.println("    [" + v.versionNumber() + "] Created: " + v.created());
                        System.out.println("        Author : " + v.userName() + " <" + v.userAddress() + ">");
                        System.out.println("        Message: " + v.message());
                    }
                    System.out.println();

                    System.out.println("  Active File Manifest (HEAD):");
                    details.files().forEach((logicalPath, digest) ->
                            System.out.println("    - " + logicalPath + " -> " + digest));
                    System.out.println();

                    // Step 4: Validate Object
                    System.out.println("  Object Validation:");
                    ValidationStatus objStatus = repository.validateObject(oid);
                    if (objStatus.isValid()) {
                        System.out.println("    Status: VALID (0 errors, " + objStatus.getWarnings().size() + " warnings)");
                    } else {
                        System.out.println("    Status: INVALID (" + objStatus.getErrors().size() + " errors)");
                        objStatus.getErrors().forEach(e -> System.out.println("      - Error: " + e.getMessage()));
                    }
                    System.out.println();
                }

                // Step 5: Validate Repository Storage Root
                System.out.println("[Step 2] Repository Storage Root Conformance:");
                ValidationStatus repoStatus = repository.validateRepository();
                System.out.println("  Valid: " + repoStatus.isValid() + " (Errors: " + repoStatus.getErrors().size() + ", Warnings: " + repoStatus.getWarnings().size() + ")");
            }

            System.out.println();
            System.out.println("Inspection operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to inspect repository: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
