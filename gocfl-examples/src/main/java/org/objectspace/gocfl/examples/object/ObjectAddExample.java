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
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Demonstrates how to create and initialize a new OCFL Object and add initial files (version 1).
 * <p>
 * This example corresponds to the {@code object_add} example in gocfl.
 * It can initialize an object either directly in a designated directory (via {@code -objectpath})
 * or dynamically routed inside an existing Storage Root (via {@code -path} and {@code -id}).
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.object.ObjectAddExample -path <storage_root_path> -id <object_id>
 *   or:
 * java org.objectspace.gocfl.examples.object.ObjectAddExample -objectpath <object_path> [-id <object_id>]
 * }</pre>
 */
public class ObjectAddExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "my-object-id");
        String objectPathStr = cli.get("objectpath");

        if ((pathStr == null && objectPathStr == null) || (pathStr != null && idStr == null)) {
            System.err.println("Usage: java ObjectAddExample -path <storage_root_path> -id <object_id>");
            System.err.println("   or: java ObjectAddExample -objectpath <object_path> [-id <object_id>]");
            System.exit(1);
        }

        try {
            Path objectPath;
            OcflVersion version = OcflVersion.DEFAULT;

            if (objectPathStr != null && !objectPathStr.isBlank()) {
                objectPath = Path.of(objectPathStr).toAbsolutePath().normalize();
            } else {
                Path storageRootPath = Path.of(pathStr).toAbsolutePath().normalize();
                StorageRoot storageRoot = Ocfl.loadStorageRoot(storageRootPath);
                version = storageRoot.getVersion();
                String relFolder = storageRoot.idToFolder(idStr);
                objectPath = storageRootPath.resolve(relFolder).normalize();
            }

            System.out.println("Initializing OCFL Object '" + idStr + "' at: " + objectPath);

            // Step 1: Initialize the OCFL Object structure on disk
            OcflObject obj = Ocfl.initObject(objectPath, version, idStr, DigestAlgorithm.SHA512);
            System.out.println("OCFL Object structure initialized successfully.");

            // Step 2: Start a new version update (v1)
            try (VersionWriter writer = obj.startUpdate(
                "Initial version with three files",
                "GOCFL",
                "mailto:ocfl@ocflarchive",
                false
            )) {
                Map<String, String> filesToAdd = new LinkedHashMap<>();
                filesToAdd.put("file1.txt", "This is the content of the first file.");
                filesToAdd.put("docs/note.md", "# Note\nThis is a markdown note in a subfolder.");
                filesToAdd.put("config.json", "{\"status\": \"active\", \"version\": 1}");

                for (Map.Entry<String, String> entry : filesToAdd.entrySet()) {
                    byte[] data = entry.getValue().getBytes(StandardCharsets.UTF_8);
                    writer.addData(data, entry.getKey(), true, "", false, false);
                    System.out.println("  Added file: " + entry.getKey());
                }

                // Step 3: Writer closes and commits version v1 automatically
            }

            System.out.println("Successfully committed version v1 for object '" + idStr + "'.");
        } catch (Exception e) {
            System.err.println("Failed to create OCFL object: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
