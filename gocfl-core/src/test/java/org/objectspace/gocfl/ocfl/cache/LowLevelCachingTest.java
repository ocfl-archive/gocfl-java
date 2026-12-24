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

package org.objectspace.gocfl.ocfl.cache;

import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Low-Level Ocfl.loadObject InventoryCache Integration Tests")
class LowLevelCachingTest {

    @Test
    @DisplayName("Populates passed InventoryCache when loading an object via Ocfl.loadObject")
    void testLowLevelLoadObjectWithCache(@TempDir Path tempDir) throws Exception {
        Path objPath = tempDir.resolve("low-level-obj");
        WritableFileSystem objFS = FileSystemUtils.openLocal(objPath);

        // 1. Create an object
        String objId = "urn:item:lowlevel:001";
        OcflObject obj = Ocfl.initObject(objFS, OcflVersion.V1_1, objId, DigestAlgorithm.SHA512, null, null, null);
        try (VersionWriter writer = obj.startUpdate("v1", "Author", "author@example.org")) {
            writer.addData("Low level data content", "data/file.txt");
        }

        // 2. Prepare an in-memory cache
        InMemoryInventoryCache cache = new InMemoryInventoryCache(50, Duration.ofMinutes(10));
        assertThat(cache.get(objId)).isEmpty();

        // 3. Load object passing the cache
        OcflObject loadedObj = Ocfl.loadObject(objFS, cache, null);
        assertThat(loadedObj.getInventory()).isNotNull();
        assertThat(loadedObj.getInventory().getId()).isEqualTo(objId);

        // 4. Verify that the cache was populated during loadObject
        assertThat(cache.get(objId)).isPresent();
        Inventory cached = cache.get(objId).get();
        assertThat(cached.getId()).isEqualTo(objId);
        assertThat(cached.getHead().toString()).isEqualTo("v1");
    }
}
