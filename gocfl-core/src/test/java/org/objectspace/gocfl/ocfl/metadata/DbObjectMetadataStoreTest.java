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
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DbObjectMetadataStore Tests")
class DbObjectMetadataStoreTest {

    private DataSource dataSource;
    private String tableName;

    @BeforeEach
    void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:ocfl_meta_test_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        this.dataSource = ds;
        this.tableName = "ocfl_meta_test";
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS " + tableName);
        }
    }

    private ObjectMetadata sampleMeta(String id, int head, String digest) {
        return new ObjectMetadata(
                id,
                VersionNumber.of(head),
                OcflVersion.V1_1,
                digest,
                DigestAlgorithm.SHA512,
                Instant.now(),
                "storage/root/" + id
        );
    }

    @Test
    @DisplayName("Auto-creates table, performs upserts, queries, and streams metadata")
    void testDbMetadataStoreOperations() throws IOException {
        DbObjectMetadataStore store = DbObjectMetadataStore.builder()
                .withDataSource(dataSource)
                .withTableName(tableName)
                .withAutoCreateTable(true)
                .build();

        ObjectMetadata m1 = sampleMeta("ark:/12345/book1", 1, "sha512-digest-1");
        ObjectMetadata m2 = sampleMeta("ark:/12345/book2", 2, "sha512-digest-2");

        // Insert
        store.putMetadata(m1);
        store.putMetadata(m2);

        assertThat(store.containsObject("ark:/12345/book1")).isTrue();
        assertThat(store.containsObject("ark:/12345/book2")).isTrue();
        assertThat(store.containsObject("ark:/12345/book3")).isFalse();

        // Query
        Optional<ObjectMetadata> fetched = store.getMetadata("ark:/12345/book1");
        assertThat(fetched).isPresent();
        assertThat(fetched.get().objectId()).isEqualTo("ark:/12345/book1");
        assertThat(fetched.get().headVersion()).isEqualTo(VersionNumber.of(1));
        assertThat(fetched.get().inventoryDigest()).isEqualTo("sha512-digest-1");
        assertThat(fetched.get().digestAlgorithm()).isEqualTo(DigestAlgorithm.SHA512);

        // Update (upsert)
        ObjectMetadata m1Updated = sampleMeta("ark:/12345/book1", 2, "sha512-digest-1-v2");
        store.putMetadata(m1Updated);

        Optional<ObjectMetadata> fetchedUpdated = store.getMetadata("ark:/12345/book1");
        assertThat(fetchedUpdated).isPresent();
        assertThat(fetchedUpdated.get().headVersion()).isEqualTo(VersionNumber.of(2));
        assertThat(fetchedUpdated.get().inventoryDigest()).isEqualTo("sha512-digest-1-v2");

        // Stream IDs
        List<String> ids = store.streamObjectIds().toList();
        assertThat(ids).containsExactlyInAnyOrder("ark:/12345/book1", "ark:/12345/book2");

        // Stream Records
        List<ObjectMetadata> allMeta = store.streamMetadata().toList();
        assertThat(allMeta).hasSize(2);

        // Delete
        store.deleteMetadata("ark:/12345/book1");
        assertThat(store.containsObject("ark:/12345/book1")).isFalse();
        assertThat(store.streamObjectIds().toList()).containsExactly("ark:/12345/book2");

        // Clear
        store.clear();
        assertThat(store.streamObjectIds().toList()).isEmpty();
    }
}
