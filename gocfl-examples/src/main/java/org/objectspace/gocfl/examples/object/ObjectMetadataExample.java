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
package org.objectspace.gocfl.examples.object;

import org.objectspace.gocfl.examples.common.CliArgs;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.FileMetadata;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionMetadata;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.file.Path;
import java.util.Map;

/**
 * Demonstrates how to extract and display structural and cryptographic metadata from an OCFL Object.
 * <p>
 * This example corresponds to the {@code object_metadata} example in gocfl.
 * It reads the object inventory and extracts high-level metadata, version histories, and file mappings.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.object.ObjectMetadataExample -path <storage_root_path> -id <object_id>
 *   or:
 * java org.objectspace.gocfl.examples.object.ObjectMetadataExample -objectpath <object_path> [-id <object_id>]
 * }</pre>
 */
public class ObjectMetadataExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "my-object-id");
        String objectPathStr = cli.get("objectpath");

        if ((pathStr == null && objectPathStr == null) || (pathStr != null && idStr == null)) {
            System.err.println("Usage: java ObjectMetadataExample -path <storage_root_path> -id <object_id>");
            System.err.println("   or: java ObjectMetadataExample -objectpath <object_path> [-id <object_id>]");
            System.exit(1);
        }

        try {
            Path objectPath;
            if (objectPathStr != null && !objectPathStr.isBlank()) {
                objectPath = Path.of(objectPathStr).toAbsolutePath().normalize();
            } else {
                Path storageRootPath = Path.of(pathStr).toAbsolutePath().normalize();
                StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
                String relFolder = storageRoot.idToFolder(idStr);
                objectPath = storageRootPath.resolve(relFolder).normalize();
            }

            System.out.println("Extracting metadata for OCFL Object from: " + objectPath);
            System.out.println();

            // Extract metadata record
            Metadata meta = Ocfl.extractMetadata(objectPath);

            System.out.println("--- OCFL Object Metadata ---");
            System.out.println("Object ID        : " + meta.getId());
            System.out.println("Digest Algorithm : " + meta.getDigestAlgorithm().getAlgorithmName());
            System.out.println("Head Version     : " + meta.getHead());
            System.out.println("Total Files      : " + meta.getFiles().size());
            System.out.println("Total Versions   : " + meta.getVersions().size());

            System.out.println("\n--- Versions ---");
            for (Map.Entry<String, VersionMetadata> entry : meta.getVersions().entrySet()) {
                VersionMetadata vm = entry.getValue();
                System.out.println("  Version: " + entry.getKey());
                System.out.println("    Created: " + vm.getCreated());
                System.out.println("    Message: " + vm.getMessage());
                if (vm.getName() != null && !vm.getName().isBlank()) {
                    System.out.println("    Author : " + vm.getName() + " <" + vm.getAddress() + ">");
                }
            }

            System.out.println("\n--- Files in Object ---");
            for (Map.Entry<String, FileMetadata> entry : meta.getFiles().entrySet()) {
                String digest = entry.getKey();
                FileMetadata fm = entry.getValue();
                System.out.println("  Digest: " + digest);
                System.out.println("    Physical Path: " + fm.getInternalName());
                System.out.println("    Logical Names: " + fm.getVersionName());
            }
        } catch (Exception e) {
            System.err.println("Failed to extract metadata: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
