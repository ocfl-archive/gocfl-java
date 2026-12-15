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
package org.objectspace.gocfl.ocfl.extension;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.ocfl.extension.config.ManagerConfig;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectContentPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStorageRootPath;
import org.objectspace.gocfl.extensions.initial.InitialExtensionImpl;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("GocflExtensionManager Tests")
public class GocflExtensionManagerTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // Mock extension implementing ExtensionObjectContentPath
    private static class DummyContentPathExtension implements ExtensionObjectContentPath {
        private final String name;

        DummyContentPathExtension(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getConfig() {
            return Map.of("extensionName", name);
        }

        @Override
        public void load(JsonNode data, ExtensionFileSystem extFS) {}

        @Override
        public void setParams(Map<String, String> params) {}

        @Override
        public void writeConfig(ExtensionFileSystem fsys) throws IOException {
            fsys.writeString("config.json", "{\"extensionName\": \"" + name + "\"}");
        }

        @Override
        public boolean isRegistered() {
            return true;
        }

        @Override
        public void terminate() {}

        @Override
        public Extension withLogger(OcflLogger logger) {
            return this;
        }

        @Override
        public OcflLogger getLogger() {
            return OcflLogger.nop();
        }

        @Override
        public String buildObjectManifestPath(String originalPath, String area) {
            return name + "/" + originalPath;
        }
    }

    // Mock extension implementing ExtensionStorageRootPath
    private static class DummyLayoutExtension implements ExtensionStorageRootPath {
        private final String name;

        DummyLayoutExtension(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getConfig() {
            return Map.of("extensionName", name);
        }

        @Override
        public void load(JsonNode data, ExtensionFileSystem extFS) {}

        @Override
        public void setParams(Map<String, String> params) {}

        @Override
        public void writeConfig(ExtensionFileSystem fsys) throws IOException {
            fsys.writeString("config.json", "{\"extensionName\": \"" + name + "\"}");
        }

        @Override
        public boolean isRegistered() {
            return true;
        }

        @Override
        public void terminate() {}

        @Override
        public Extension withLogger(OcflLogger logger) {
            return this;
        }

        @Override
        public OcflLogger getLogger() {
            return OcflLogger.nop();
        }

        @Override
        public String buildStorageRootPath(Object storageRoot, String objectId) {
            return "pairtree/" + objectId;
        }

        @Override
        public void writeLayout(ExtensionFileSystem fsys) throws IOException {
            fsys.writeString("ocfl_layout.json", "{\"extension\": \"" + name + "\"}");
        }
    }

    @Test
    @DisplayName("Should sort extensions according to sort configuration")
    void testSortingExtensions() throws IOException {
        ManagerConfig config = new ManagerConfig();
        config.addSort(ExtensionObjectContentPath.HOOK_NAME, List.of("ext-second", "ext-first"));

        GocflExtensionManager manager = new GocflExtensionManager(config);

        manager.add(new DummyContentPathExtension("ext-first"));
        manager.add(new DummyContentPathExtension("ext-second"));

        manager.finalizeManager();

        List<ExtensionObjectContentPath> hooks = manager.getObjectContentPathExtensions();
        assertThat(hooks).extracting(Extension::getName)
                .containsExactly("ext-second", "ext-first");

        String transformed = manager.buildObjectManifestPath("file.txt", "content");
        assertThat(transformed).isEqualTo("ext-first/ext-second/file.txt");
    }

    @Test
    @DisplayName("Should exclude conflicting extensions based on exclusion groups")
    void testExclusionRules() {
        ManagerConfig config = new ManagerConfig();
        config.addExclusion(ExtensionObjectContentPath.HOOK_NAME, List.of("ext-clean-path", "ext-direct-path"));

        GocflExtensionManager manager = new GocflExtensionManager(config);

        manager.add(new DummyContentPathExtension("ext-direct-path"));
        manager.add(new DummyContentPathExtension("ext-clean-path"));
        manager.add(new DummyContentPathExtension("ext-unrelated"));

        manager.finalizeManager();

        List<ExtensionObjectContentPath> hooks = manager.getObjectContentPathExtensions();
        assertThat(hooks).extracting(Extension::getName)
                .containsExactly("ext-clean-path", "ext-unrelated");
    }

    @Test
    @DisplayName("Should write ocfl_layout.json when single layout extension is active")
    void testSingleLayoutWriting() throws IOException {
        GocflExtensionManager manager = new GocflExtensionManager();
        manager.add(new DummyLayoutExtension("0002-flat-direct-storage-layout"));
        manager.finalizeManager();

        ExtensionFileSystem fs = ExtensionFileSystem.inMemory();
        manager.writeLayout(fs);

        assertThat(fs.exists("ocfl_layout.json")).isTrue();
        assertThat(fs.readString("ocfl_layout.json")).contains("0002-flat-direct-storage-layout");
    }

    @Test
    @DisplayName("Should write manager layout when multiple layout extensions are active")
    void testMultipleLayoutWriting() throws IOException {
        GocflExtensionManager manager = new GocflExtensionManager();
        manager.add(new DummyLayoutExtension("layout-1"));
        manager.add(new DummyLayoutExtension("layout-2"));
        manager.finalizeManager();

        ExtensionFileSystem fs = ExtensionFileSystem.inMemory();
        manager.writeLayout(fs);

        assertThat(fs.exists("ocfl_layout.json")).isTrue();
        String json = fs.readString("ocfl_layout.json");
        assertThat(json).contains("NNNN-gocfl-extension-manager");
    }

    @Test
    @DisplayName("Should persist configs for all extensions, initial, and manager")
    void testWriteConfigAll() throws IOException {
        GocflExtensionManager manager = new GocflExtensionManager();
        manager.setInitial(new InitialExtensionImpl());
        manager.add(new DummyContentPathExtension("ext-content"));

        ExtensionFileSystem fs = ExtensionFileSystem.inMemory();
        manager.writeConfig(fs);

        assertThat(fs.exists("ext-content/config.json")).isTrue();
        assertThat(fs.exists("initial/config.json")).isTrue();
        assertThat(fs.exists("NNNN-gocfl-extension-manager/config.json")).isTrue();
    }

    @Test
    @DisplayName("Should reject adding manager to itself")
    void testCannotAddSelf() {
        GocflExtensionManager manager = new GocflExtensionManager();
        assertThatThrownBy(() -> manager.add(new GocflExtensionManager()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
