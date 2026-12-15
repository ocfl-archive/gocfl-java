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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Demonstrates how to ingest an entire directory into an {@link OcflRepository} using {@code putObject}.
 * <p>
 * If the object does not yet exist, {@code putObject} automatically bootstraps the OCFL object directory,
 * places the Namaste declaration, and commits the files into Version 1 ({@code v1}).
 * If the object already exists, a new sequential version is committed containing the directory content.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryPutExample -path <storage_root_path> -id <object_id> [-source <source_dir>] [-message <msg>]
 * }</pre>
 */
public class RepositoryPutExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "item-001");
        String sourceStr = cli.get("source");
        String messageStr = cli.getOrDefault("message", "Ingest directory payload into OCFL object");
        String userStr = cli.getOrDefault("user", "Archivist Alice");
        String addressStr = cli.getOrDefault("address", "mailto:alice@example.org");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryPutExample -path <storage_root_path> -id <object_id> [-source <source_dir>] [-message <msg>]");
            System.err.println("Example: java RepositoryPutExample -path ./my-repository -id item-123 -source ./my-data");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Put Object Example");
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
                // Step 2: Prepare payload directory
                Path sourceDir;
                boolean tempSourceCreated = false;
                if (sourceStr != null && !sourceStr.isBlank()) {
                    sourceDir = Path.of(sourceStr).toAbsolutePath().normalize();
                    if (!Files.isDirectory(sourceDir)) {
                        throw new IllegalArgumentException("Specified source path is not a directory: " + sourceDir);
                    }
                } else {
                    sourceDir = Files.createTempDirectory("ocfl-put-sample-");
                    tempSourceCreated = true;
                    Files.writeString(sourceDir.resolve("README.md"), "# Dataset Readme\nInitial deposit of research data.", StandardCharsets.UTF_8);
                    Files.createDirectories(sourceDir.resolve("data"));
                    Files.writeString(sourceDir.resolve("data/records.csv"), "id,name,value\n1,Alpha,100\n2,Beta,200\n", StandardCharsets.UTF_8);
                    Files.createDirectories(sourceDir.resolve("metadata"));
                    Files.writeString(sourceDir.resolve("metadata/catalog.json"), "{\"title\":\"Sample Dataset\",\"version\":1}", StandardCharsets.UTF_8);
                    System.out.println("Created sample ingest payload directory at: " + sourceDir);
                }

                // Step 3: Put directory into the repository
                System.out.println("[Step 1] Ingesting directory into object '" + idStr + "'...");
                VersionInfo versionInfo = VersionInfo.of(messageStr, userStr, addressStr);
                repository.putObject(idStr, sourceDir, versionInfo);
                System.out.println("  Directory successfully committed to object.");

                // Step 4: Describe object to verify committed state
                System.out.println();
                System.out.println("[Step 2] Verifying object state:");
                ObjectDetails details = repository.describeObject(idStr);
                System.out.println("  Object ID      : " + details.objectId());
                System.out.println("  Head Version   : " + details.headVersion());
                System.out.println("  OCFL Spec      : " + details.ocflVersion().getVersion());
                System.out.println("  Digest Algo    : " + details.digestAlgorithm().getIdentifier());
                System.out.println("  Total Files    : " + details.getFileCount());
                System.out.println("  Total Versions : " + details.getVersionCount());

                System.out.println("  Committed Files:");
                details.files().forEach((logicalPath, digest) ->
                        System.out.println("    - " + logicalPath + " (" + digest.substring(0, Math.min(16, digest.length())) + "...)"));

                // Clean up temporary sample directory if we created it
                if (tempSourceCreated) {
                    try (var stream = Files.walk(sourceDir)) {
                        stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (Exception ignored) {}
                        });
                    }
                }
            }

            System.out.println();
            System.out.println("Put operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to put object into repository: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
