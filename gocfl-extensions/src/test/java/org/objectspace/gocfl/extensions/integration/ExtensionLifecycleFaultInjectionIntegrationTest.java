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
package org.objectspace.gocfl.extensions.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Config;
import org.objectspace.gocfl.extensions.layout0003.HashAndIdNTupleStorageLayout0003Extension;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Config;
import org.objectspace.gocfl.extensions.layout0004.HashedNTupleStorageLayout0004Extension;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Config;
import org.objectspace.gocfl.extensions.layout0007.NTupleOmitPrefixStorageLayout0007Extension;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Fault injection and edge-case integration tests for extension loading, invalid configs, and layout fallbacks.
 *
 * @author Juergen Enge
 */
@DisplayName("Extension Lifecycle & Fault Injection Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class ExtensionLifecycleFaultInjectionIntegrationTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @DisplayName("Should fall back to default ID mapping when no layout extension is registered")
    public void testStorageRootDefaultFallback(@TempDir Path tempDir) throws Exception {
        Path rootPath = tempDir.resolve("sr-default");

        ExtensionFactory extFactory = GocflExtensions.createFactory();
        var srFactory = OcflFactory.createStorageRootFactory(OcflVersion.V1_1, extFactory, OcflLogger.nop());
        StorageRoot sr = srFactory.newStorageRoot();
        WritableFileSystem rootFS = FileSystemUtils.openLocal(rootPath);
        sr.withWriteFS(rootFS).withReadFS(rootFS);
        sr.getInitializer().init();

        // When no layout extension is configured, idToFolder must return id unchanged
        assertThat(sr.idToFolder("my-sample-id")).isEqualTo("my-sample-id");
        assertThat(sr.idToFolder("ark:/12345/bcd987")).isEqualTo("ark:/12345/bcd987");
    }

    @Test
    @DisplayName("Should reject negative or invalid tuple configurations with IllegalArgumentException")
    public void testInvalidTupleConfigs() {
        // Layout 0003 with negative tuple size / numberOfTuples
        HashAndIdNTupleStorageLayout0003Config config0003 = new HashAndIdNTupleStorageLayout0003Config(
                HashAndIdNTupleStorageLayout0003Extension.NAME, "sha256", -1, -1
        );
        HashAndIdNTupleStorageLayout0003Extension ext0003 = new HashAndIdNTupleStorageLayout0003Extension(config0003);
        assertThatThrownBy(() -> ext0003.buildStorageRootPath(null, "obj1"))
                .isInstanceOf(IllegalArgumentException.class);

        // Layout 0004 with negative tuple size
        HashedNTupleStorageLayout0004Config config0004 = new HashedNTupleStorageLayout0004Config(
                HashedNTupleStorageLayout0004Extension.NAME, "sha256", -2, -2, false
        );
        HashedNTupleStorageLayout0004Extension ext0004 = new HashedNTupleStorageLayout0004Extension(config0004);
        assertThatThrownBy(() -> ext0004.buildStorageRootPath(null, "obj1"))
                .isInstanceOf(IllegalArgumentException.class);

        // Layout 0007 with negative numberOfTuples
        NTupleOmitPrefixStorageLayout0007Config config0007 = new NTupleOmitPrefixStorageLayout0007Config(
                NTupleOmitPrefixStorageLayout0007Extension.NAME, "urn:item:", -1, -1, "left", false
        );
        NTupleOmitPrefixStorageLayout0007Extension ext0007 = new NTupleOmitPrefixStorageLayout0007Extension(config0007);
        assertThatThrownBy(() -> ext0007.buildStorageRootPath(null, "urn:item:42"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Should handle extension factory loading of corrupted JSON configs")
    public void testFactoryCorruptedConfigLoading() {
        ExtensionFactory extFactory = GocflExtensions.createFactory();

        // Unparseable JSON
        assertThatThrownBy(() -> extFactory.loadExtensionData("{ this is not valid json", null))
                .isInstanceOf(IOException.class);

        // JSON missing extensionName
        assertThatThrownBy(() -> extFactory.loadExtensionData("{\"description\": \"missing name\"}", null))
                .isInstanceOf(IOException.class);

        // Unknown extension name
        assertThatThrownBy(() -> extFactory.loadExtensionData("{\"extensionName\": \"9999-non-existent-extension\"}", null))
                .isInstanceOf(IOException.class);
    }

    @Test
    @DisplayName("Should write and reload extension configs via MemoryFileSystem")
    public void testExtensionFileSystemRoundTrip() throws Exception {
        WritableFileSystem fs = new MemoryFileSystem();

        HashedNTupleStorageLayout0004Config config = new HashedNTupleStorageLayout0004Config(
                HashedNTupleStorageLayout0004Extension.NAME, "sha512", 2, 4, true
        );
        HashedNTupleStorageLayout0004Extension ext = new HashedNTupleStorageLayout0004Extension(config);

        ext.writeConfig(fs);
        assertThat(FileSystemUtils.exists(fs, "config.json")).isTrue();

        String json = FileSystemUtils.readString(fs, "config.json");
        assertThat(json).contains("0004-hashed-n-tuple-storage-layout");
        assertThat(json).contains("sha512");

        // Reload into a new instance
        HashedNTupleStorageLayout0004Extension reloaded = new HashedNTupleStorageLayout0004Extension();
        reloaded.load(MAPPER.readTree(json), fs);

        assertThat(reloaded.getConfig()).isEqualTo(config);
    }
}
