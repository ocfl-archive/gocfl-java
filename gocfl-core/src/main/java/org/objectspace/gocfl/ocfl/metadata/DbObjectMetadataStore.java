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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

/**
 * Enterprise database-backed metadata store for OCFL repositories.
 * <p>
 * Persists object locations, HEAD versions, and digests in a relational database table (e.g. PostgreSQL,
 * MariaDB/MySQL, SQLite, H2, Oracle), providing strong read-after-write consistency and fast indexed lookups.
 */
public class DbObjectMetadataStore implements ObjectMetadataStore {

    private static final Logger LOG = LoggerFactory.getLogger(DbObjectMetadataStore.class);
    private static final String DEFAULT_TABLE_NAME = "ocfl_object_metadata";

    private final DataSource dataSource;
    private final String tableName;
    private final boolean autoCreateTable;
    private final AtomicBoolean tableInitialized = new AtomicBoolean(false);

    private DbObjectMetadataStore(Builder builder) {
        this.dataSource = Objects.requireNonNull(builder.dataSource, "dataSource must not be null");
        this.tableName = sanitizeTableName(builder.tableName != null ? builder.tableName : DEFAULT_TABLE_NAME);
        this.autoCreateTable = builder.autoCreateTable;

        if (this.autoCreateTable) {
            initTableIfNeeded();
        }
    }

    public static DbObjectMetadataStore of(DataSource dataSource) {
        return builder().withDataSource(dataSource).build();
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public Optional<ObjectMetadata> getMetadata(String objectId) throws IOException {
        if (objectId == null) {
            return Optional.empty();
        }
        ensureTable();

        String sql = "SELECT head_version, ocfl_version, inventory_digest, digest_algorithm, storage_path, last_modified " +
                     "FROM " + tableName + " WHERE object_id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, objectId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String headStr = rs.getString("head_version");
                    String ocflVerStr = rs.getString("ocfl_version");
                    String digest = rs.getString("inventory_digest");
                    String algStr = rs.getString("digest_algorithm");
                    String storagePath = rs.getString("storage_path");
                    Timestamp ts = rs.getTimestamp("last_modified");

                    VersionNumber head = VersionNumber.from(headStr);
                    OcflVersion ocflVersion = parseOcflVersion(ocflVerStr);
                    DigestAlgorithm algorithm = DigestAlgorithm.fromValue(algStr);
                    Instant lastModified = ts != null ? ts.toInstant() : Instant.now();

                    return Optional.of(new ObjectMetadata(
                            objectId,
                            head,
                            ocflVersion,
                            digest,
                            algorithm,
                            lastModified,
                            storagePath
                    ));
                }
            }
        } catch (SQLException e) {
            throw new IOException("Failed to query object metadata for '" + objectId + "': " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public void putMetadata(ObjectMetadata metadata) throws IOException {
        if (metadata == null || metadata.objectId() == null) {
            return;
        }
        ensureTable();

        String updateSql = "UPDATE " + tableName + " SET head_version = ?, ocfl_version = ?, inventory_digest = ?, " +
                           "digest_algorithm = ?, storage_path = ?, last_modified = ? WHERE object_id = ?";

        String insertSql = "INSERT INTO " + tableName + " (object_id, head_version, ocfl_version, inventory_digest, " +
                           "digest_algorithm, storage_path, last_modified) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dataSource.getConnection()) {
            boolean autoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                int updated = 0;
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setString(1, metadata.headVersion().toString());
                    updateStmt.setString(2, metadata.ocflVersion().getVersion());
                    updateStmt.setString(3, metadata.inventoryDigest());
                    updateStmt.setString(4, metadata.digestAlgorithm().getValue());
                    updateStmt.setString(5, metadata.storagePath());
                    updateStmt.setTimestamp(6, Timestamp.from(metadata.lastModified()));
                    updateStmt.setString(7, metadata.objectId());
                    updated = updateStmt.executeUpdate();
                }

                if (updated == 0) {
                    try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                        insertStmt.setString(1, metadata.objectId());
                        insertStmt.setString(2, metadata.headVersion().toString());
                        insertStmt.setString(3, metadata.ocflVersion().getVersion());
                        insertStmt.setString(4, metadata.inventoryDigest());
                        insertStmt.setString(5, metadata.digestAlgorithm().getValue());
                        insertStmt.setString(6, metadata.storagePath());
                        insertStmt.setTimestamp(7, Timestamp.from(metadata.lastModified()));
                        insertStmt.executeUpdate();
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(autoCommit);
            }
        } catch (SQLException e) {
            throw new IOException("Failed to put object metadata for '" + metadata.objectId() + "': " + e.getMessage(), e);
        }
    }

    @Override
    public void deleteMetadata(String objectId) throws IOException {
        if (objectId == null) {
            return;
        }
        ensureTable();

        String sql = "DELETE FROM " + tableName + " WHERE object_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, objectId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new IOException("Failed to delete object metadata for '" + objectId + "': " + e.getMessage(), e);
        }
    }

    @Override
    public boolean containsObject(String objectId) throws IOException {
        if (objectId == null) {
            return false;
        }
        ensureTable();

        String sql = "SELECT 1 FROM " + tableName + " WHERE object_id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, objectId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IOException("Failed to check existence for '" + objectId + "': " + e.getMessage(), e);
        }
    }

    @Override
    public Stream<String> streamObjectIds() throws IOException {
        ensureTable();
        String sql = "SELECT object_id FROM " + tableName;
        List<String> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString("object_id"));
            }
        } catch (SQLException e) {
            throw new IOException("Failed to stream object IDs from database: " + e.getMessage(), e);
        }
        return list.stream();
    }

    @Override
    public Stream<ObjectMetadata> streamMetadata() throws IOException {
        ensureTable();
        String sql = "SELECT object_id, head_version, ocfl_version, inventory_digest, digest_algorithm, storage_path, last_modified " +
                     "FROM " + tableName;
        List<ObjectMetadata> list = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                String objectId = rs.getString("object_id");
                String headStr = rs.getString("head_version");
                String ocflVerStr = rs.getString("ocfl_version");
                String digest = rs.getString("inventory_digest");
                String algStr = rs.getString("digest_algorithm");
                String storagePath = rs.getString("storage_path");
                Timestamp ts = rs.getTimestamp("last_modified");

                list.add(new ObjectMetadata(
                        objectId,
                        VersionNumber.from(headStr),
                        parseOcflVersion(ocflVerStr),
                        digest,
                        DigestAlgorithm.fromValue(algStr),
                        ts != null ? ts.toInstant() : Instant.now(),
                        storagePath
                ));
            }
        } catch (SQLException e) {
            throw new IOException("Failed to stream metadata from database: " + e.getMessage(), e);
        }
        return list.stream();
    }

    @Override
    public void clear() throws IOException {
        ensureTable();
        String sql = "DELETE FROM " + tableName;
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        } catch (SQLException e) {
            throw new IOException("Failed to clear object metadata table: " + e.getMessage(), e);
        }
    }

    private void ensureTable() {
        if (!tableInitialized.get() && autoCreateTable) {
            initTableIfNeeded();
        }
    }

    private synchronized void initTableIfNeeded() {
        if (tableInitialized.get()) {
            return;
        }

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            boolean exists = false;

            try (ResultSet rs = meta.getTables(null, null, tableName, null)) {
                if (rs.next()) exists = true;
            }
            if (!exists) {
                try (ResultSet rs = meta.getTables(null, null, tableName.toUpperCase(), null)) {
                    if (rs.next()) exists = true;
                }
            }
            if (!exists) {
                try (ResultSet rs = meta.getTables(null, null, tableName.toLowerCase(), null)) {
                    if (rs.next()) exists = true;
                }
            }

            if (!exists) {
                String createSql = "CREATE TABLE " + tableName + " (" +
                        "object_id VARCHAR(512) PRIMARY KEY, " +
                        "head_version VARCHAR(32) NOT NULL, " +
                        "ocfl_version VARCHAR(16) NOT NULL, " +
                        "inventory_digest VARCHAR(256) NOT NULL, " +
                        "digest_algorithm VARCHAR(32) NOT NULL, " +
                        "storage_path VARCHAR(1024) NOT NULL, " +
                        "last_modified TIMESTAMP NOT NULL" +
                        ")";

                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate(createSql);
                    LOG.info("Auto-created OCFL object metadata table '{}'", tableName);
                }
            }

            tableInitialized.set(true);
        } catch (SQLException e) {
            LOG.warn("Could not automatically verify or create metadata table '{}': {}", tableName, e.getMessage());
            tableInitialized.set(true);
        }
    }

    private static String sanitizeTableName(String name) {
        if (!name.matches("^[a-zA-Z0-9_.]+$")) {
            throw new IllegalArgumentException("Invalid table name: " + name);
        }
        return name;
    }

    private static OcflVersion parseOcflVersion(String ver) {
        if (ver == null) return OcflVersion.V1_1;
        if (ver.contains("1.0") || ver.equals("1") || ver.equalsIgnoreCase("V1_0")) return OcflVersion.V1_0;
        if (ver.contains("2.0") || ver.equals("2") || ver.equalsIgnoreCase("V2_0")) return OcflVersion.V2_0;
        return OcflVersion.V1_1;
    }

    public static class Builder {
        private DataSource dataSource;
        private String tableName = DEFAULT_TABLE_NAME;
        private boolean autoCreateTable = true;

        public Builder withDataSource(DataSource dataSource) {
            this.dataSource = dataSource;
            return this;
        }

        public Builder withTableName(String tableName) {
            this.tableName = tableName;
            return this;
        }

        public Builder withAutoCreateTable(boolean autoCreateTable) {
            this.autoCreateTable = autoCreateTable;
            return this;
        }

        public DbObjectMetadataStore build() {
            return new DbObjectMetadataStore(this);
        }
    }
}
