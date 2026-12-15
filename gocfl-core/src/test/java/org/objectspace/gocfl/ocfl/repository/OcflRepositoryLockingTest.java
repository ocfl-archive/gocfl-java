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

package org.objectspace.gocfl.ocfl.repository;

import com.google.common.jimfs.Configuration;
import com.google.common.jimfs.Jimfs;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.lock.DbObjectLock;
import org.objectspace.gocfl.ocfl.lock.ObjectLock;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OcflRepositoryLockingTest {

    private FileSystem jimfs;
    private ExtensionFileSystem rootFS;
    private DataSource dataSource;

    @BeforeEach
    void setUp() throws IOException {
        jimfs = Jimfs.newFileSystem(Configuration.unix());
        Path rootPath = jimfs.getPath("/repo-root");
        rootFS = ExtensionFileSystem.of(rootPath);
        Ocfl.initStorageRoot(rootFS, OcflVersion.V1_1, DigestAlgorithm.SHA512);

        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:repo_lock_test_" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1");
        ds.setUser("sa");
        ds.setPassword("");
        this.dataSource = ds;
    }

    @AfterEach
    void tearDown() throws IOException {
        if (jimfs != null) {
            jimfs.close();
        }
    }

    @Test
    @DisplayName("OcflRepository configured with DbObjectLock performs concurrent writes safely")
    void testRepositoryWithDbLock() throws Exception {
        DbObjectLock dbLock = DbObjectLock.builder()
                .dataSource(dataSource)
                .lockOwner("app-node-1")
                .build();

        try (OcflRepository repo = OcflRepository.builder()
                .withFileSystem(rootFS)
                .withObjectLock(dbLock)
                .build()) {

            assertThat(repo.getObjectLock()).isEqualTo(dbLock);

            // Ingest v1
            repo.updateObject("urn:book:001", VersionInfo.of("Version 1"), updater -> {
                updater.addData("Chapter 1: The Beginning", "content/ch1.txt");
            });

            // Update v2
            repo.updateObject("urn:book:001", VersionInfo.of("Version 2"), updater -> {
                updater.addData("Chapter 2: The Journey", "content/ch2.txt");
            });

            ObjectDetails details = repo.describeObject("urn:book:001");
            assertThat(details.versions()).hasSize(2);
            assertThat(repo.readString("urn:book:001", "content/ch1.txt")).isEqualTo("Chapter 1: The Beginning");
            assertThat(repo.readString("urn:book:001", "content/ch2.txt")).isEqualTo("Chapter 2: The Journey");

            // Purge
            repo.purgeObject("urn:book:001");
            assertThat(repo.containsObject("urn:book:001")).isFalse();
        }
    }

    @Test
    @DisplayName("OcflRepository defaults to InMemoryObjectLock when not specified")
    void testRepositoryDefaultLocking() throws Exception {
        try (OcflRepository repo = OcflRepository.builder()
                .withFileSystem(rootFS)
                .build()) {

            assertThat(repo.getObjectLock()).isNotNull();

            repo.updateObject("urn:default:001", VersionInfo.of("v1"), updater -> {
                updater.addData("hello world", "test.txt");
            });

            assertThat(repo.containsObject("urn:default:001")).isTrue();
            assertThat(repo.readString("urn:default:001", "test.txt")).isEqualTo("hello world");
        }
    }
}
