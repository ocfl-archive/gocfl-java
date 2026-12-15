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
package org.objectspace.gocfl.examples.create;

import org.objectspace.gocfl.examples.common.CliArgs;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Demonstrates a complete end-to-end OCFL workflow: initializing a Storage Root,
 * determining object path routing, bootstrapping an OCFL Object, adding version 1 files,
 * and performing automated specification validation.
 * <p>
 * This example corresponds to the {@code create} example in gocfl.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.create.FullLifecycleCreateExample -path <storage_root_path> [-id <object_id>]
 * }</pre>
 */
public class FullLifecycleCreateExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "my-object-id");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java FullLifecycleCreateExample -path <storage_root_path> [-id <object_id>]");
            System.err.println("Example: java FullLifecycleCreateExample -path ./my-storage-root -id demo-obj-01");
            System.exit(1);
        }

        Path storageRootPath = Path.of(pathStr).toAbsolutePath().normalize();

        try {
            System.out.println("=================================================");
            System.out.println("  OCFL Full Lifecycle Creation Demo (Java 21)");
            System.out.println("=================================================");
            System.out.println("Storage Root Path: " + storageRootPath);
            System.out.println("Object ID        : " + idStr);
            System.out.println();

            // Step 1: Initialize Storage Root
            System.out.println("[Step 1/5] Initializing Storage Root...");
            StorageRoot storageRoot = Ocfl.initStorageRoot(
                storageRootPath,
                OcflVersion.V1_1,
                DigestAlgorithm.SHA512
            );
            System.out.println("  Storage Root initialized: " + storageRoot.getVersion().getVersion());

            // Step 2: Determine object routing folder
            System.out.println("[Step 2/5] Calculating Object Path within Storage Root...");
            String relFolder = storageRoot.idToFolder(idStr);
            Path objectPath = storageRootPath.resolve(relFolder).normalize();
            System.out.println("  Mapped relative folder: " + relFolder);
            System.out.println("  Absolute object path  : " + objectPath);

            // Step 3: Initialize OCFL Object
            System.out.println("[Step 3/5] Bootstrapping OCFL Object...");
            OcflObject obj = Ocfl.initObject(
                objectPath,
                OcflVersion.V1_1,
                idStr,
                DigestAlgorithm.SHA512
            );
            System.out.println("  Object structure created.");

            // Step 4: Add Version 1 Files
            System.out.println("[Step 4/5] Adding files and committing Version 1...");
            try (VersionWriter writer = obj.startUpdate(
                "Initial version with sample content",
                "GOCFL-Java Demo",
                "mailto:gocfl@example.com",
                false
            )) {
                Map<String, String> files = new LinkedHashMap<>();
                files.put("README.md", "# My OCFL Object\nThis is an automatically created OCFL object in Java.");
                files.put("data/info.txt", "Example content for data payload file.");
                files.put("metadata/catalog.json", "{\"status\": \"initialized\", \"version\": 1}");

                for (Map.Entry<String, String> entry : files.entrySet()) {
                    byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
                    writer.addData(bytes, entry.getKey(), true, "", false, false);
                    System.out.println("    + Added: " + entry.getKey());
                }
            }
            System.out.println("  Version 1 committed successfully.");

            // Step 5: Validate Object
            System.out.println("[Step 5/5] Running OCFL Specification Validation...");
            ValidationStatus status = Ocfl.validateObject(objectPath);

            if (status.isValid()) {
                System.out.println("  SUCCESS: Object '" + idStr + "' is 100% compliant with OCFL v1.1.");
            } else {
                System.err.println("  FAILED: Validation errors detected:");
                for (ValidationError err : status.getErrors()) {
                    System.err.println("    - [" + err.getCode() + "] " + err.getMessage());
                }
                System.exit(1);
            }

            System.out.println("\nAll operations finished successfully!");
        } catch (Exception e) {
            System.err.println("Lifecycle execution failed: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
