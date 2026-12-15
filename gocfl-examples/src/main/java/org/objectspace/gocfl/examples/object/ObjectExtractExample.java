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
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.file.Path;

/**
 * Demonstrates how to extract the content of an OCFL Object version to a destination directory.
 * <p>
 * This example corresponds to the {@code object_extract} example in gocfl.
 * By default, it extracts the latest (head) version of the object.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.object.ObjectExtractExample -path <storage_root_path> -dest <dest_path> [-id <object_id>]
 *   or:
 * java org.objectspace.gocfl.examples.object.ObjectExtractExample -objectpath <object_path> -dest <dest_path>
 * }</pre>
 */
public class ObjectExtractExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String destStr = cli.get("dest");
        String idStr = cli.getOrDefault("id", "my-object-id");
        String objectPathStr = cli.get("objectpath");
        String versionStr = cli.get("version");

        if (destStr == null || (pathStr == null && objectPathStr == null)) {
            System.err.println("Usage: java ObjectExtractExample -path <storage_root_path> -dest <destination_path> [-id <object_id>]");
            System.err.println("   or: java ObjectExtractExample -objectpath <object_path> -dest <destination_path>");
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

            Path destPath = Path.of(destStr).toAbsolutePath().normalize();
            VersionNumber targetVersion = versionStr != null ? VersionNumber.from(versionStr) : VersionNumber.LATEST;

            System.out.println("Extracting OCFL Object '" + idStr + "' from: " + objectPath);
            System.out.println("  Destination: " + destPath);
            System.out.println("  Version    : " + (VersionNumber.LATEST.equals(targetVersion) ? "Head (latest)" : targetVersion.toString()));

            // Extract object files to destination directory
            Ocfl.extract(objectPath, destPath, targetVersion);

            System.out.println("Extraction completed successfully.");
        } catch (Exception e) {
            System.err.println("Extraction failed: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
