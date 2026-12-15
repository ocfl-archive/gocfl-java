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

package org.objectspace.gocfl.ocfl.metadata;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InMemoryObjectMetadataStore Tests")
class InMemoryObjectMetadataStoreTest {

    private ObjectMetadata sampleMeta(String id, int head) {
        return new ObjectMetadata(
                id,
                VersionNumber.of(head),
                OcflVersion.V1_1,
                "a1b2c3d4",
                DigestAlgorithm.SHA512,
                Instant.now(),
                "some/path/" + id
        );
    }

    @Test
    @DisplayName("Puts, retrieves, and checks existence of object metadata")
    void testBasicMetadataOperations() throws IOException {
        ObjectMetadataStore store = ObjectMetadataStore.inMemory();

        ObjectMetadata m1 = sampleMeta("obj-100", 1);
        ObjectMetadata m2 = sampleMeta("obj-200", 3);

        store.putMetadata(m1);
        store.putMetadata(m2);

        assertThat(store.containsObject("obj-100")).isTrue();
        assertThat(store.containsObject("obj-200")).isTrue();
        assertThat(store.containsObject("obj-300")).isFalse();

        Optional<ObjectMetadata> fetched = store.getMetadata("obj-100");
        assertThat(fetched).isPresent();
        assertThat(fetched.get().objectId()).isEqualTo("obj-100");
        assertThat(fetched.get().headVersion()).isEqualTo(VersionNumber.of(1));
        assertThat(fetched.get().inventoryDigest()).isEqualTo("a1b2c3d4");

        List<String> ids = store.streamObjectIds().toList();
        assertThat(ids).containsExactlyInAnyOrder("obj-100", "obj-200");

        store.deleteMetadata("obj-100");
        assertThat(store.containsObject("obj-100")).isFalse();
        assertThat(store.streamObjectIds().toList()).containsExactly("obj-200");

        store.clear();
        assertThat(store.streamObjectIds().toList()).isEmpty();
    }
}
