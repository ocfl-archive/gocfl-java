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
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Demonstrates how to load an existing OCFL Object and create a subsequent version (version 2)
 * with updated, renamed, and deleted content.
 * <p>
 * This example corresponds to the {@code object_upd} example in gocfl.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.object.ObjectUpdateExample -path <storage_root_path> -id <object_id>
 *   or:
 * java org.objectspace.gocfl.examples.object.ObjectUpdateExample -objectpath <object_path> [-id <object_id>]
 * }</pre>
 */
public class ObjectUpdateExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "my-object-id");
        String objectPathStr = cli.get("objectpath");

        if ((pathStr == null && objectPathStr == null) || (pathStr != null && idStr == null)) {
            System.err.println("Usage: java ObjectUpdateExample -path <storage_root_path> -id <object_id>");
            System.err.println("   or: java ObjectUpdateExample -objectpath <object_path> [-id <object_id>]");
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

            System.out.println("Loading OCFL Object from: " + objectPath);

            // Step 1: Load the existing object
            OcflObject obj = Ocfl.loadObject(objectPath);
            System.out.println("Object loaded. Current head version: " + obj.getInventory().getHead());

            // Step 2: Start a new version update
            try (VersionWriter writer = obj.startUpdate(
                "Updating object: renaming, removing, and adding files",
                "GOCFL",
                "mailto:ocfl@ocflarchive",
                false
            )) {
                // Step 2a: Rename a file
                writer.renameFile("file1.txt", "README.txt", null);
                System.out.println("  Renamed: file1.txt -> README.txt");

                // Step 2b: Remove a file
                writer.deleteFile("docs/note.md", null);
                System.out.println("  Removed: docs/note.md");

                // Step 2c: Add new and updated files
                Map<String, String> filesToUpdate = new LinkedHashMap<>();
                filesToUpdate.put("notes/summary.txt", "This is a new summary file added in the second version.");
                filesToUpdate.put("config.json", "{\"status\": \"active\", \"version\": 2, \"updated\": true}");

                for (Map.Entry<String, String> entry : filesToUpdate.entrySet()) {
                    byte[] data = entry.getValue().getBytes(StandardCharsets.UTF_8);
                    writer.addData(data, entry.getKey(), true, "", false, false);
                    System.out.println("  Added/Updated: " + entry.getKey());
                }

                // Step 3: Writer closes and commits the new version automatically
            }

            System.out.println("Successfully updated OCFL Object '" + idStr + "' to new version: " + obj.getInventory().getHead());
        } catch (Exception e) {
            System.err.println("Failed to update OCFL object: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
