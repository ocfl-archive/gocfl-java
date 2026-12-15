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
package org.objectspace.gocfl.examples;

import org.objectspace.gocfl.examples.create.FullLifecycleCreateExample;
import org.objectspace.gocfl.examples.object.ObjectAddExample;
import org.objectspace.gocfl.examples.object.ObjectExtractExample;
import org.objectspace.gocfl.examples.object.ObjectMetadataExample;
import org.objectspace.gocfl.examples.object.ObjectUpdateExample;
import org.objectspace.gocfl.examples.object.ObjectValidateExample;
import org.objectspace.gocfl.examples.repository.RepositoryInitExample;
import org.objectspace.gocfl.examples.repository.RepositoryInspectExample;
import org.objectspace.gocfl.examples.repository.RepositoryLifecycleExample;
import org.objectspace.gocfl.examples.repository.RepositoryPurgeExample;
import org.objectspace.gocfl.examples.repository.RepositoryPutExample;
import org.objectspace.gocfl.examples.repository.RepositoryReadExample;
import org.objectspace.gocfl.examples.repository.RepositoryUpdateExample;
import org.objectspace.gocfl.examples.storageroot.StorageRootInitExample;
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

    @Test
    @DisplayName("Should execute OcflRepository example pipeline sequentially")
    public void testRepositoryExamplePipeline(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("repo-root");
        String objectId = "item-pipeline-test-01";
        Path extractDest = tempDir.resolve("repo-extracted");

        // 1. RepositoryInitExample
        RepositoryInitExample.main(new String[]{"-path", repoPath.toString()});
        assertThat(repoPath.resolve("0=ocfl_1.1")).exists();

        // 2. RepositoryPutExample (v1)
        RepositoryPutExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId});
        Path objPath = repoPath.resolve(objectId);
        assertThat(objPath.resolve("0=ocfl_object_1.1")).exists();
        assertThat(objPath.resolve("inventory.json")).exists();
        assertThat(objPath.resolve("v1/content/README.md")).exists();

        // 3. RepositoryUpdateExample (v2)
        RepositoryUpdateExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId});
        assertThat(objPath.resolve("v2/content/reports/summary.txt")).exists();
        assertThat(objPath.resolve("v2/content/metadata/status.json")).exists();

        // 4. RepositoryReadExample
        RepositoryReadExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId, "-file", "reports/summary.txt", "-dest", extractDest.toString()});
        assertThat(extractDest.resolve("reports/summary.txt")).exists();
        assertThat(extractDest.resolve("metadata/status.json")).exists();

        // 5. RepositoryInspectExample
        RepositoryInspectExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId});

        // 6. RepositoryPurgeExample
        RepositoryPurgeExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId});
        assertThat(objPath).doesNotExist();
    }

    @Test
    @DisplayName("Should execute RepositoryLifecycleExample end-to-end")
    public void testRepositoryLifecycleExample(@TempDir Path tempDir) throws Exception {
        Path repoPath = tempDir.resolve("lifecycle-repo");
        String objectId = "item-lifecycle-test";

        RepositoryLifecycleExample.main(new String[]{"-path", repoPath.toString(), "-id", objectId});
        assertThat(repoPath.resolve("0=ocfl_1.1")).exists();
        assertThat(repoPath.resolve(objectId)).doesNotExist(); // Purged at end of lifecycle
    }
}
