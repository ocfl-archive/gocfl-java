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

import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.filesystem.memory.MemoryFileSystem;
import org.objectspace.gocfl.extensions.initial.InitialExtensionImpl;
import org.objectspace.gocfl.ocfl.extension.config.InitialConfig;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("InitialExtension Tests")
public class InitialExtensionTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @DisplayName("Should initialize with default manager name")
    void testDefaultInitialization() {
        InitialExtension initial = new InitialExtensionImpl();

        assertThat(initial.getName()).isEqualTo("initial");
        assertThat(initial.getExtension()).isEqualTo("NNNN-gocfl-extension-manager");
        assertThat(initial.isRegistered()).isTrue();
    }

    @Test
    @DisplayName("Should serialize and deserialize config correctly")
    void testConfigSerialization() throws IOException {
        InitialExtension initial = new InitialExtensionImpl(new InitialConfig("custom-extension-manager"));

        WritableFileSystem fs = new MemoryFileSystem();
        initial.writeConfig(fs);

        assertThat(FileSystemUtils.exists(fs, "config.json")).isTrue();
        String json = FileSystemUtils.readString(fs, "config.json");
        assertThat(json).contains("\"extensionName\" : \"initial\"");
        assertThat(json).contains("\"extension\" : \"custom-extension-manager\"");

        InitialExtension loaded = new InitialExtensionImpl();
        loaded.load(MAPPER.readTree(json), fs);
        assertThat(loaded.getExtension()).isEqualTo("custom-extension-manager");
    }

    @Test
    @DisplayName("Should support external parameter overriding")
    void testSetParams() {
        InitialExtension initial = new InitialExtensionImpl();
        initial.setParams(Map.of("ext-initial-extension", "overridden-manager"));

        assertThat(initial.getExtension()).isEqualTo("overridden-manager");
    }

    @Test
    @DisplayName("Should have embedded specification documentation")
    void testSpecificationDoc() {
        assertThat(InitialExtensionImpl.SPECIFICATION_DOC).isNotEmpty();
        assertThat(InitialExtensionImpl.SPECIFICATION_DOC).contains("OCFL Community Extension `initial`");
    }

    @Test
    @DisplayName("Should support logger binding")
    void testWithLogger() {
        InitialExtension initial = new InitialExtensionImpl();
        initial.withLogger(OcflLogger.nop());
        assertThat(initial.getLogger()).isNotNull();
    }
}
