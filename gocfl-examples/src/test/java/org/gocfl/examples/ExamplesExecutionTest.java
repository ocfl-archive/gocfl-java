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
package org.gocfl.examples;

import org.gocfl.examples.create.FullLifecycleCreateExample;
import org.gocfl.examples.object.ObjectAddExample;
import org.gocfl.examples.object.ObjectExtractExample;
import org.gocfl.examples.object.ObjectMetadataExample;
import org.gocfl.examples.object.ObjectUpdateExample;
import org.gocfl.examples.object.ObjectValidateExample;
import org.gocfl.examples.storageroot.StorageRootInitExample;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GOCFL Examples Execution Tests")
public class ExamplesExecutionTest {

    @Test
    @DisplayName("Should execute StorageRootInitExample, ObjectAddExample, ObjectUpdateExample, ObjectValidateExample, ObjectExtractExample, ObjectMetadataExample sequentially")
    public void testSequentialExamplePipeline(@TempDir Path tempDir) throws Exception {
        Path srPath = tempDir.resolve("storage-root");
        String objectId = "test-object-1";
        Path destExtractPath = tempDir.resolve("extracted");

        // 1. StorageRootInitExample
        StorageRootInitExample.main(new String[]{"-path", srPath.toString()});
        assertThat(srPath.resolve("0=ocfl_1.1")).exists();

        // 2. ObjectAddExample
        ObjectAddExample.main(new String[]{"-path", srPath.toString(), "-id", objectId});
        Path objPath = srPath.resolve(objectId);
        assertThat(objPath.resolve("0=ocfl_object_1.1")).exists();
        assertThat(objPath.resolve("inventory.json")).exists();
        assertThat(objPath.resolve("v1/content/file1.txt")).exists();

        // 3. ObjectUpdateExample (v2)
        ObjectUpdateExample.main(new String[]{"-path", srPath.toString(), "-id", objectId});
        assertThat(objPath.resolve("v2/content/notes/summary.txt")).exists();
        assertThat(objPath.resolve("v2/content/config.json")).exists();

        // 4. ObjectValidateExample
        ObjectValidateExample.main(new String[]{"-path", srPath.toString(), "-id", objectId});

        // 5. ObjectMetadataExample
        ObjectMetadataExample.main(new String[]{"-path", srPath.toString(), "-id", objectId});

        // 6. ObjectExtractExample
        ObjectExtractExample.main(new String[]{"-path", srPath.toString(), "-dest", destExtractPath.toString(), "-id", objectId});
        assertThat(destExtractPath.resolve("README.txt")).exists();
        assertThat(destExtractPath.resolve("notes/summary.txt")).exists();
        assertThat(destExtractPath.resolve("config.json")).exists();
        assertThat(destExtractPath.resolve("docs/note.md")).doesNotExist(); // deleted in v2
    }

    @Test
    @DisplayName("Should execute FullLifecycleCreateExample end-to-end")
    public void testFullLifecycleCreateExample(@TempDir Path tempDir) throws Exception {
        Path srPath = tempDir.resolve("full-lifecycle-root");
        String objectId = "demo-lifecycle-obj";

        FullLifecycleCreateExample.main(new String[]{"-path", srPath.toString(), "-id", objectId});

        assertThat(srPath.resolve("0=ocfl_1.1")).exists();
        Path objPath = srPath.resolve(objectId);
        assertThat(objPath.resolve("0=ocfl_object_1.1")).exists();
        assertThat(objPath.resolve("inventory.json")).exists();
        assertThat(objPath.resolve("v1/content/README.md")).exists();
        assertThat(objPath.resolve("v1/content/data/info.txt")).exists();
    }
}
