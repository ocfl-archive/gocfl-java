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
package org.objectspace.gocfl.examples.storageroot;

import org.objectspace.gocfl.examples.common.CliArgs;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.nio.file.Path;

/**
 * Demonstrates how to initialize a new OCFL Storage Root on the local filesystem.
 * <p>
 * This example corresponds to the {@code storageroot_init} example in gocfl.
 * It creates the root conformance declaration file (Namaste {@code 0=ocfl_1.1})
 * and the default storage root layout configuration.
 * </p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 * java org.objectspace.gocfl.examples.storageroot.StorageRootInitExample -path <storage_root_path>
 * }</pre>
 */
public class StorageRootInitExample {

    public static void main(String[] args) {
        CliArgs cli = CliArgs.parse(args);
        String pathStr = cli.get("path");

        if (pathStr == null || pathStr.isBlank()) {
            System.err.println("Usage: java StorageRootInitExample -path <storage_root_path>");
            System.err.println("Example: java StorageRootInitExample -path ./my-storage-root");
            System.exit(1);
        }

        Path storageRootPath = Path.of(pathStr).toAbsolutePath().normalize();
        System.out.println("Initializing OCFL Storage Root at: " + storageRootPath);

        try {
            // Initialize storage root with OCFL v1.1 and SHA-512 digest algorithm
            StorageRoot storageRoot = Ocfl.initStorageRoot(
                storageRootPath,
                OcflVersion.V1_1,
                DigestAlgorithm.SHA512
            );

            System.out.println("OCFL Storage Root successfully initialized.");
            System.out.println("  Location    : " + (storageRoot.getReadFS() != null ? storageRoot.getReadFS().getRootPath() : storageRootPath));
            System.out.println("  OCFL Version: " + storageRoot.getVersion().getVersion());
            System.out.println("  Conformance : " + storageRoot.getVersion().getStorageRootNamasteFileName());
        } catch (Exception e) {
            System.err.println("Failed to initialize storage root: " + e.getMessage());
            e.printStackTrace(System.err);
            System.exit(1);
        }
    }
}
