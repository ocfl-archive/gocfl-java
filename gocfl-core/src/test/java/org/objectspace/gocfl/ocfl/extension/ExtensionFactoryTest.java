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
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.extensions.initial.InitialExtensionImpl;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ExtensionFactory Tests")
public class ExtensionFactoryTest {

    private static class CustomExtension implements Extension {
        private String name = "custom-extension-001";
        private String customParam = "";

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Object getConfig() {
            return Map.of("extensionName", name, "customParam", customParam);
        }

        @Override
        public void load(JsonNode data, ReadOnlyFileSystem extFS) {
            if (data != null && data.has("customParam")) {
                this.customParam = data.get("customParam").asText();
            }
        }

        @Override
        public void setParams(Map<String, String> params) {}

        @Override
        public void writeConfig(WritableFileSystem fsys) throws IOException {
            FileSystemUtils.writeString(fsys, "config.json", "{\"extensionName\": \"" + name + "\", \"customParam\": \"" + customParam + "\"}");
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
    }

    @Test
    @DisplayName("Should load default manager and initial from empty filesystem")
    void testLoadEmptyDirectory() throws IOException {
        ExtensionFactory factory = ExtensionFactory.create();
        WritableFileSystem fs = new MemoryFileSystem();

        ExtensionManager manager = factory.loadExtensionManager(fs);

        assertThat(manager).isNotNull();
        assertThat(manager.getName()).isEqualTo(GocflExtensionManager.NAME);
        assertThat(manager.getInitial()).isNotNull();
        assertThat(manager.getInitial().getName()).isEqualTo(InitialExtensionImpl.NAME);
        assertThat(manager.getInitial().getExtension()).isEqualTo(GocflExtensionManager.NAME);
    }

    @Test
    @DisplayName("Should register and load custom extensions")
    void testRegisterAndLoadCustomExtension() throws IOException {
        ExtensionFactory factory = ExtensionFactory.create();
        factory.registerExtension("custom-extension-001", CustomExtension::new, "Custom Doc");

        WritableFileSystem fs = new MemoryFileSystem();
        WritableFileSystem extSub = FileSystemUtils.subWrite(fs, "custom-extension-001");
        FileSystemUtils.writeString(extSub, "config.json", "{\"extensionName\": \"custom-extension-001\", \"customParam\": \"val123\"}");

        ExtensionManager manager = factory.loadExtensionManager(fs);

        assertThat(manager.getExtensions()).hasSize(1);
        Extension loaded = manager.getExtensions().get(0);
        assertThat(loaded.getName()).isEqualTo("custom-extension-001");
        assertThat(((CustomExtension) loaded).customParam).isEqualTo("val123");

        assertThat(factory.getExtensionDocs()).containsEntry("custom-extension-001", "Custom Doc");
    }

    @Test
    @DisplayName("Should report validation error E067 for non-directory files in extensions folder")
    void testNonDirectoryInExtensionsFolder() throws IOException {
        ValidationStatus status = new ValidationStatus();
        OcflLogger logger = OcflLogger.nop().withValidationStatus(status);
        ExtensionFactory factory = ExtensionFactory.create(Map.of(), logger);

        WritableFileSystem fs = new MemoryFileSystem();
        FileSystemUtils.writeString(fs, "invalid_file.txt", "not a folder");

        factory.loadExtensionManager(fs);

        assertThat(status.getErrors()).anyMatch(e -> e.getCode() == ErrorCode.E067);
    }

    @Test
    @DisplayName("Should reject unknown extension in strict mode")
    void testStrictUnknownExtension() {
        ValidationStatus status = new ValidationStatus();
        OcflLogger logger = OcflLogger.nop().withValidationStatus(status);
        ExtensionFactory factory = ExtensionFactory.create(Map.of(ExtensionFactory.PARAM_STRICT_EXTENSION_CONFIG, "true"), logger);

        assertThatThrownBy(() -> factory.loadExtensionData("{\"extensionName\": \"unknown-ext\"}", null))
                .isInstanceOf(IOException.class);

        assertThat(status.getErrors()).anyMatch(e -> e.getCode() == ErrorCode.E000);
    }

    @Test
    @DisplayName("Should report validation error E000 and fallback to folder name when extensionName is missing in non-strict mode")
    void testMissingExtensionNameNonStrict() throws IOException {
        ValidationStatus status = new ValidationStatus();
        OcflLogger logger = OcflLogger.nop().withValidationStatus(status);
        ExtensionFactory factory = ExtensionFactory.create(Map.of(), logger);
        factory.registerExtension("custom-extension-001", CustomExtension::new, "Custom Doc");

        WritableFileSystem fs = new MemoryFileSystem();
        WritableFileSystem extSub = FileSystemUtils.subWrite(fs, "custom-extension-001");
        FileSystemUtils.writeString(extSub, "config.json", "{\"customParam\": \"val456\"}");

        ExtensionManager manager = factory.loadExtensionManager(fs);

        assertThat(manager.getExtensions()).hasSize(1);
        Extension loaded = manager.getExtensions().get(0);
        assertThat(loaded.getName()).isEqualTo("custom-extension-001");
        assertThat(((CustomExtension) loaded).customParam).isEqualTo("val456");

        assertThat(status.getErrors()).anyMatch(e -> e.getCode() == ErrorCode.E000 && e.getMessage().contains("missing required property 'extensionName'"));
    }

    @Test
    @DisplayName("Should report validation error E000 and throw IOException when extensionName is missing in strict mode")
    void testMissingExtensionNameStrictMode() throws IOException {
        ValidationStatus status = new ValidationStatus();
        OcflLogger logger = OcflLogger.nop().withValidationStatus(status);
        ExtensionFactory factory = ExtensionFactory.create(Map.of(ExtensionFactory.PARAM_STRICT_EXTENSION_CONFIG, "true"), logger);
        factory.registerExtension("custom-extension-001", CustomExtension::new, "Custom Doc");

        WritableFileSystem fs = new MemoryFileSystem();
        WritableFileSystem extSub = FileSystemUtils.subWrite(fs, "custom-extension-001");
        FileSystemUtils.writeString(extSub, "config.json", "{\"customParam\": \"val456\"}");

        assertThatThrownBy(() -> factory.loadExtensionManager(fs))
                .isInstanceOf(IOException.class)
                .hasMessageContaining("Missing required property 'extensionName'");

        assertThat(status.getErrors()).anyMatch(e -> e.getCode() == ErrorCode.E000);
    }

    @Test
    @DisplayName("Should report validation error E068 when extensionName is missing under OCFL 1.0")
    void testMissingExtensionNameOcfl10() throws IOException {
        ValidationStatus status = new ValidationStatus();
        OcflLogger logger = OcflLogger.nop().withVersion(OcflVersion.V1_0).withValidationStatus(status);
        ExtensionFactory factory = ExtensionFactory.create(Map.of(), logger);
        factory.registerExtension("custom-extension-001", CustomExtension::new, "Custom Doc");

        WritableFileSystem fs = new MemoryFileSystem();
        WritableFileSystem extSub = FileSystemUtils.subWrite(fs, "custom-extension-001");
        FileSystemUtils.writeString(extSub, "config.json", "{\"customParam\": \"val456\"}");

        ExtensionManager manager = factory.loadExtensionManager(fs);

        assertThat(manager.getExtensions()).hasSize(1);
        assertThat(status.getErrors()).anyMatch(e -> e.getCode() == ErrorCode.E068 && e.getMessage().contains("missing required property 'extensionName'"));
    }

    @Test
    @DisplayName("Should support adding default storage root and object extensions")
    void testDefaultExtensions() {
        ExtensionFactory factory = ExtensionFactory.create();
        CustomExtension ext1 = new CustomExtension();
        CustomExtension ext2 = new CustomExtension();

        factory.addStorageRootDefaultExtension(ext1);
        factory.addObjectDefaultExtension(ext2);
    }
}
