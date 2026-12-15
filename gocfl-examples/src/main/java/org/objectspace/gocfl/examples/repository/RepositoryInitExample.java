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
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Demonstrates how to initialize or load an {@link OcflRepository} using the high-level repository API.
 * <p>
 * {@link OcflRepository} provides an ergonomic, object-centric facade on top of an OCFL Storage Root.
 * It manages storage layout routing, object locks for thread safety, version history, and validation.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryInitExample -path <storage_root_path> [-version <1.0|1.1>] [-digest <sha512|sha256>]
 * }</pre>
 */
public class RepositoryInitExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryInitExample -path <storage_root_path> [-version <1.0|1.1>] [-digest <sha512|sha256>]");
            System.err.println("Example: java RepositoryInitExample -path ./my-repository");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();
        String versionStr = cli.getOrDefault("version", "1.1");
        String digestStr = cli.getOrDefault("digest", "sha512");

        OcflVersion version = "1.0".equals(versionStr) ? OcflVersion.V1_0 : OcflVersion.V1_1;
        DigestAlgorithm digestAlgorithm = "sha256".equalsIgnoreCase(digestStr) ? DigestAlgorithm.SHA256 : DigestAlgorithm.SHA512;

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Initialization Example");
        System.out.println("=================================================");
        System.out.println("Repository Path : " + repositoryPath);
        System.out.println("Default Version : " + version.getVersion());
        System.out.println("Digest Algorithm: " + digestAlgorithm.getIdentifier());
        System.out.println();

        try {
            boolean exists = Files.exists(repositoryPath) && Files.exists(repositoryPath.resolve(version.getStorageRootNamasteFileName()));

            OcflRepository repository;
            if (exists) {
                System.out.println("[Step 1] Loading existing OCFL Repository...");
                repository = OcflRepository.builder()
                        .withPath(repositoryPath)
                        .withDefaultVersion(version)
                        .withDefaultDigestAlgorithm(digestAlgorithm)
                        .upgradeObjectsOnWrite(true)
                        .build();
                System.out.println("  Repository loaded successfully.");
            } else {
                System.out.println("[Step 1] Initializing new OCFL Repository...");
                repository = Ocfl.createRepository(repositoryPath, version, digestAlgorithm);
                System.out.println("  Storage Root and Namaste conformance file (" + version.getStorageRootNamasteFileName() + ") created.");
            }

            try (repository) {
                StorageRoot storageRoot = repository.getStorageRoot();

                System.out.println();
                System.out.println("[Step 2] Repository Configuration Summary:");
                System.out.println("  Storage Root Path     : " + repositoryPath);
                System.out.println("  OCFL Specification    : " + storageRoot.getVersion().getVersion());
                System.out.println("  Object Lock Provider  : " + repository.getObjectLock().getClass().getSimpleName());
                System.out.println("  Upgrade On Write      : " + repository.isUpgradeObjectsOnWrite());
                System.out.println("  Current Object Count  : " + repository.listObjectIds().size());

                System.out.println();
                System.out.println("[Step 3] Validating Repository Conformance...");
                ValidationStatus status = repository.validateRepository();
                if (status.isValid()) {
                    System.out.println("  Validation Result: VALID (0 errors, " + status.getWarnings().size() + " warnings)");
                } else {
                    System.out.println("  Validation Result: INVALID (" + status.getErrors().size() + " errors)");
                    status.getErrors().forEach(err -> System.err.println("    - Error: " + err.getMessage()));
                }
            }

            System.out.println();
            System.out.println("Repository operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to initialize repository: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
