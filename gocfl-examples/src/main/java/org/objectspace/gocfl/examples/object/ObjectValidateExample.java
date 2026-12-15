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
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;

import java.nio.file.Path;

/**
 * Demonstrates how to validate an existing OCFL Object against the OCFL Specification.
 * <p>
 * This example corresponds to the {@code object_validate} example in gocfl.
 * It checks conformance declarations (Namaste), version sequence integrity,
 * inventory hashes, sidecar checksums, and manifest file fixity digests.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.object.ObjectValidateExample -path <storage_root_path> -id <object_id>
 *   or:
 * java org.objectspace.gocfl.examples.object.ObjectValidateExample -objectpath <object_path> [-id <object_id>]
 * }</pre>
 */
public class ObjectValidateExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");
        String idStr = cli.getOrDefault("id", "my-object-id");
        String objectPathStr = cli.get("objectpath");

        if ((pathStr == null && objectPathStr == null) || (pathStr != null && idStr == null)) {
            System.err.println("Usage: java ObjectValidateExample -path <storage_root_path> -id <object_id>");
            System.err.println("   or: java ObjectValidateExample -objectpath <object_path> [-id <object_id>]");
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

            System.out.println("Validating OCFL Object '" + idStr + "' at: " + objectPath);

            // Execute comprehensive validation via the high-level facade
            ValidationStatus status = Ocfl.validateObject(objectPath);

            if (!status.isValid()) {
                System.out.println("\nValidation failed with errors:");
                for (ValidationError err : status.getErrors()) {
                    System.out.println("  - [" + err.getCode() + "] " + err.getMessage());
                }
            }

            if (status.hasWarnings()) {
                System.out.println("\nValidation warnings:");
                for (ValidationError warn : status.getWarnings()) {
                    System.out.println("  - [" + warn.getCode() + "] " + warn.getMessage());
                }
            }

            if (status.isValid()) {
                System.out.println("\nOCFL Object '" + idStr + "' is VALID (0 errors, " + status.getWarnings().size() + " warnings).");
            } else {
                System.exit(1);
            }
        } catch (Exception e) {
            System.err.println("Validation execution failed: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
