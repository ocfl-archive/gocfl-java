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
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Demonstrates reading file contents and extracting version payloads from an {@link OcflRepository}.
 * <p>
 * Highlights high-level reading conveniences:
 * <ul>
 *   <li>{@code readString(objectId, logicalPath)}: Direct UTF-8 string retrieval</li>
 *   <li>{@code readBytes(objectId, logicalPath)}: Direct byte array retrieval</li>
 *   <li>{@code readFile(objectId, logicalPath, reader)}: Scoped stream processor</li>
 *   <li>{@code openFile(objectId, logicalPath)}: Raw input stream access</li>
 *   <li>{@code getObject(objectId, version, destinationDir)}: Full object or historical version extraction</li>
 * </ul>
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.repository.RepositoryReadExample -path <storage_root_path> -id <object_id> [-file <logical_path>] [-dest <dest_dir>] [-version <v1|v2>]
 * }</pre>
 */
public class RepositoryReadExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "item-001");
        String fileStr = cli.get("file");
        String destStr = cli.get("dest");
        String versionStr = cli.get("version");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java RepositoryReadExample -path <storage_root_path> -id <object_id> [-file <logical_path>] [-dest <dest_dir>] [-version <v1|v2>]");
            System.err.println("Example: java RepositoryReadExample -path ./my-repository -id item-123 -file docs/README.txt");
            System.exit(1);
        }

        Path repositoryPath = Path.of(pathStr).toAbsolutePath().normalize();

        System.out.println("=================================================");
        System.out.println("  OCFL Repository Read & Extract Example");
        System.out.println("=================================================");
        System.out.println("Repository Path : " + repositoryPath);
        System.out.println("Object ID       : " + idStr);
        System.out.println("Target File     : " + (fileStr != null ? fileStr : "(auto-detect first file)"));
        System.out.println("Target Version  : " + (versionStr != null ? versionStr : "HEAD (latest)"));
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
                // Ensure object exists
                if (!repository.containsObject(idStr)) {
                    System.out.println("[Bootstrap] Object '" + idStr + "' does not exist. Initializing with sample content...");
                    repository.updateObject(idStr, VersionInfo.of("Initial read demo content"), updater -> {
                        updater.addData("# Welcome\nThis is a sample document in OCFL.", "docs/README.txt");
                        updater.addData("{\"status\":\"active\",\"code\":200}", "config/app.json");
                    });
                    System.out.println("  Sample object created.");
                    System.out.println();
                }

                ObjectDetails details = repository.describeObject(idStr);
                VersionNumber targetVersion = (versionStr != null && !versionStr.isBlank()) ? VersionNumber.from(versionStr) : null;

                // Step 2: Read file as String
                String targetLogicalPath = fileStr;
                if (targetLogicalPath == null || targetLogicalPath.isBlank()) {
                    targetLogicalPath = details.files().keySet().stream().findFirst().orElse("docs/README.txt");
                }

                System.out.println("[Step 1] Reading file as String: '" + targetLogicalPath + "'...");
                String content = repository.readString(idStr, targetVersion, targetLogicalPath);
                System.out.println("--- Content Start ---");
                System.out.println(content);
                System.out.println("--- Content End ---");
                System.out.println();

                // Step 3: Read file with Scoped InputStream Function
                System.out.println("[Step 2] Reading file via functional InputStream processor...");
                long byteCount = repository.readFile(idStr, targetVersion, targetLogicalPath, in -> {
                    long count = 0;
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        count += read;
                    }
                    return count;
                });
                System.out.println("  Read " + byteCount + " bytes successfully.");
                System.out.println();

                // Step 4: Extract Version Payload (if destination specified or using temp dir)
                Path destinationDir;
                boolean isTempDest = false;
                if (destStr != null && !destStr.isBlank()) {
                    destinationDir = Path.of(destStr).toAbsolutePath().normalize();
                } else {
                    destinationDir = Files.createTempDirectory("ocfl-extracted-");
                    isTempDest = true;
                }

                System.out.println("[Step 3] Extracting version files to: " + destinationDir);
                repository.getObject(idStr, targetVersion, destinationDir);
                System.out.println("  Extraction complete. Files on disk:");
                try (var stream = Files.walk(destinationDir)) {
                    stream.filter(Files::isRegularFile).forEach(p -> {
                        Path rel = destinationDir.relativize(p);
                        System.out.println("    - " + rel.toString().replace('\\', '/') + " (" + p.toFile().length() + " bytes)");
                    });
                }

                // Cleanup temp dir if created
                if (isTempDest) {
                    try (var stream = Files.walk(destinationDir)) {
                        stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                            try {
                                Files.deleteIfExists(p);
                            } catch (Exception ignored) {}
                        });
                    }
                }
            }

            System.out.println();
            System.out.println("Read operation finished successfully.");
        } catch (Exception e) {
            System.err.println("Failed to read from repository: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
