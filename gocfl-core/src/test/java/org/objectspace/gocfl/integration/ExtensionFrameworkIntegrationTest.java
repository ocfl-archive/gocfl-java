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

import com.fasterxml.jackson.databind.JsonNode;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStorageRootPath;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test verifying the Extension SPI, Manager orchestration, and custom layout hook execution:
 * <ul>
 *     <li>Implementation and registration of a custom Storage Layout Extension (PairTree)</li>
 *     <li>Execution of {@link ExtensionStorageRootPath#buildStorageRootPath(Object, String)} to encode object IDs into directory hierarchies</li>
 *     <li>Writing and reading extension configs ({@code config.json}) and layout manifests ({@code ocfl_layout.json})</li>
 *     <li>Orchestration and hook dispatching via {@link GocflExtensionManager}</li>
 * </ul>
 */
@DisplayName("Extension Framework Integration Tests")
@DisabledIfEnvironmentVariable(named = "CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITHUB_ACTIONS", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
@DisabledIfEnvironmentVariable(named = "GITLAB_CI", matches = "true", disabledReason = "Disabled on CI / GitHub Actions / GitLab CI")
public class ExtensionFrameworkIntegrationTest {

    /**
     * Mock implementation of the 0002-layout-pairtree OCFL extension.
     */
    public static class PairTreeLayoutExtension implements Extension, ExtensionStorageRootPath {

        public static final String NAME = "0002-layout-pairtree";
        private String prefix = "";
        private OcflLogger logger = OcflLogger.nop();

        public PairTreeLayoutExtension() {}

        public PairTreeLayoutExtension(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public String getName() {
            return NAME;
        }

        @Override
        public Object getConfig() {
            return Map.of("extensionName", NAME, "prefix", prefix);
        }

        @Override
        public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
            if (data != null && data.has("prefix")) {
                this.prefix = data.get("prefix").asText();
            }
        }

        @Override
        public void writeConfig(WritableFileSystem fsys) throws IOException {
            FileSystemUtils.writeString(fsys, "config.json", "{\"extensionName\": \"" + NAME + "\", \"prefix\": \"" + prefix + "\"}");
        }

        @Override
        public boolean isRegistered() {
            return true;
        }

        @Override
        public void terminate() {}

        @Override
        public Extension withLogger(OcflLogger logger) {
            this.logger = logger != null ? logger : OcflLogger.nop();
            return this;
        }

        @Override
        public OcflLogger getLogger() {
            return logger;
        }

        @Override
        public String buildStorageRootPath(Object storageRoot, String id) {
            String cleanId = id.startsWith(prefix) ? id.substring(prefix.length()) : id;
            // Pairtree algorithm: group characters in pairs
            StringBuilder sb = new StringBuilder("pairtree_root/");
            for (int i = 0; i < cleanId.length(); i += 2) {
                int end = Math.min(i + 2, cleanId.length());
                sb.append(cleanId, i, end).append("/");
            }
            sb.append(cleanId);
            return sb.toString();
        }

        @Override
        public void writeLayout(WritableFileSystem fsys) throws IOException {
            FileSystemUtils.writeString(fsys, "ocfl_layout.json", """
            {
              "extension": "0002-layout-pairtree",
              "description": "PairTree Storage Root Layout"
            }
            """);
        }
    }

    @Test
    @DisplayName("Should register, persist, and execute custom layout extension through ExtensionFactory and Manager")
    public void testCustomExtensionLifecycle(@TempDir Path tempDir) throws IOException {
        ExtensionFactory factory = ExtensionFactory.create();

        // 1. Register custom extension with documentation
        factory.registerExtension(
            PairTreeLayoutExtension.NAME,
            PairTreeLayoutExtension::new,
            "# PairTree Extension\nEncodes object IDs into pairtree paths."
        );

        assertThat(factory.getExtensionDocs()).containsKey(PairTreeLayoutExtension.NAME);

        // 2. Initialize Extension in Storage Root FileSystem
        WritableFileSystem rootFS = FileSystemUtils.openLocal(tempDir);
        PairTreeLayoutExtension layoutExt = new PairTreeLayoutExtension("urn:pairtree:");

        WritableFileSystem extFS = FileSystemUtils.subWrite(rootFS, "extensions/" + PairTreeLayoutExtension.NAME);
        layoutExt.writeConfig(extFS);
        layoutExt.writeLayout(rootFS);

        assertThat(FileSystemUtils.exists(rootFS, "ocfl_layout.json")).isTrue();
        assertThat(FileSystemUtils.exists(rootFS, "extensions/0002-layout-pairtree/config.json")).isTrue();

        // 3. Load extension via Factory
        Extension loadedExt = factory.loadExtensionFile(extFS);
        assertThat(loadedExt).isInstanceOf(PairTreeLayoutExtension.class);

        // 4. Test ID-to-Path translation hook
        PairTreeLayoutExtension pairTree = (PairTreeLayoutExtension) loadedExt;
        String mappedPath = pairTree.buildStorageRootPath(null, "urn:pairtree:ab12cd34");
        assertThat(mappedPath).isEqualTo("pairtree_root/ab/12/cd/34/ab12cd34");

        // 5. Test GocflExtensionManager orchestration
        GocflExtensionManager manager = new GocflExtensionManager();
        manager.add(loadedExt);
        manager.finalizeManager();

        assertThat(manager.hasExtension(PairTreeLayoutExtension.NAME)).isTrue();
        String managerMappedPath = manager.buildStorageRootPath(null, "urn:pairtree:xy99");
        assertThat(managerMappedPath).isEqualTo("pairtree_root/xy/99/xy99");
    }
}
