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
package org.objectspace.gocfl.integration;

import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test verifying concurrent thread-safety and virtual thread performance under Java 21:
 * <ul>
 *     <li>Concurrent creation of 20 OCFL objects in a shared storage root using Virtual Threads</li>
 *     <li>Parallel version mutations and inventory commitments</li>
 *     <li>Simultaneous concurrent validations and metadata extractions across virtual threads</li>
 * </ul>
 */
@DisplayName("Concurrent Virtual Threads Workload Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI due to long runtime")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI due to long runtime")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI due to long runtime")
public class ConcurrentWorkloadIntegrationTest {

    private static final int CONCURRENT_OBJECTS = 20;

    @Test
    @DisplayName("Should handle 20 concurrent object lifecycles using Java 21 Virtual Threads")
    public void testConcurrentObjectCreationAndValidation(@TempDir Path tempDir) throws Exception {
        Path rootDir = tempDir.resolve("concurrent-storage-root");

        // 1. Initialize Storage Root
        StorageRoot storageRoot = Ocfl.initStorageRoot(rootDir, OcflVersion.V1_1, DigestAlgorithm.SHA512);
        assertThat(storageRoot).isNotNull();

        // 2. Launch concurrent writers using Virtual Threads
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Callable<Boolean>> tasks = new ArrayList<>();

            for (int i = 1; i <= CONCURRENT_OBJECTS; i++) {
                final int index = i;
                tasks.add(() -> {
                    String objectId = "urn:concurrent:obj-" + index;
                    Path objectPath = rootDir.resolve("obj-" + index);

                    // A. Init Object
                    OcflObject obj = Ocfl.initObject(objectPath, objectId, OcflVersion.V1_1, DigestAlgorithm.SHA512);

                    // B. Commit Version 1
                    try (VersionWriter writer = obj.startUpdate("v1 init", "Worker-" + index, "worker" + index + "@test.org")) {
                        writer.addData("Payload data for object " + index + " v1", "data/content.txt");
                        writer.addData("{\"objectId\":\"" + objectId + "\",\"index\":" + index + "}", "config.json");
                    }

                    // C. Commit Version 2
                    try (VersionWriter writer = obj.startUpdate("v2 update", "Worker-" + index, "worker" + index + "@test.org")) {
                        writer.addData("Payload data for object " + index + " v2 - Updated!", "data/content.txt");
                        writer.addData("Additional file for v2", "extra/file.dat");
                    }

                    // D. Validate Object
                    ValidationStatus status = Ocfl.validateObject(objectPath);
                    if (!status.isValid()) {
                        return false;
                    }

                    // E. Extract Metadata
                    Metadata meta = Ocfl.extractMetadata(objectPath);
                    if (!objectId.equals(meta.getId()) || meta.getHead().number() != 2) {
                        return false;
                    }

                    // F. Extract Version 2 to isolated dir
                    Path extractTarget = tempDir.resolve("extract-" + index);
                    Ocfl.extract(objectPath, extractTarget, VersionNumber.of(2));
                    return extractTarget.resolve("data/content.txt").toFile().exists();
                });
            }

            List<Future<Boolean>> futures = executor.invokeAll(tasks);

            for (Future<Boolean> future : futures) {
                assertThat(future.get()).isTrue();
            }
        }

        // 3. Verify all 20 objects are discovered in storage root
        StorageRoot loadedRoot = Ocfl.loadStorageRoot(rootDir);
        List<String> objectFolders = loadedRoot.getObjectFolders();
        assertThat(objectFolders).hasSize(CONCURRENT_OBJECTS);
    }
}
