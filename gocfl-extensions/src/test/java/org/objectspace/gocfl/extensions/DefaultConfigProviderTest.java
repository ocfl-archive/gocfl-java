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
package org.objectspace.gocfl.extensions;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectspace.gocfl.extensions.metafile.MetafileExtension;
import org.objectspace.gocfl.extensions.thumbnail.ThumbnailExtension;
import org.objectspace.gocfl.ocfl.extension.AutoconfigResult;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.RegisteredExtension;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DefaultConfigProvider & InitConfig Tests")
public class DefaultConfigProviderTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    @DisplayName("Every registered extension provides valid embedded default configs")
    void testAllRegisteredExtensionsProvideDefaults() throws IOException {
        ExtensionFactory factory = GocflExtensions.createFactory();
        List<RegisteredExtension> registered = factory.getRegisteredExtensions(OcflLogger.nop());
        assertThat(registered).isNotEmpty();

        for (RegisteredExtension entry : registered) {
            assertThat(entry.extension())
                    .as("Extension %s should implement DefaultConfigProvider", entry.name())
                    .isInstanceOf(DefaultConfigProvider.class);

            DefaultConfigProvider provider = (DefaultConfigProvider) entry.extension();
            Map<String, byte[]> configs = provider.getDefaultConfigs();
            assertThat(configs)
                    .as("Default configs for %s must not be empty", entry.name())
                    .isNotEmpty();

            for (Map.Entry<String, byte[]> file : configs.entrySet()) {
                String path = file.getKey();
                assertThat(path)
                        .as("Template path for %s must start with object/ or storageroot/", entry.name())
                        .matches("^(object|storageroot)/.+");

                String json = new String(file.getValue(), StandardCharsets.UTF_8);
                JsonNode node = MAPPER.readTree(json);
                assertThat(node.isObject()).isTrue();
                if (path.endsWith("/config.json")) {
                    assertThat(node.get("extensionName").asText()).isEqualTo(entry.extension().getName());
                }
            }
        }
    }

    @Test
    @DisplayName("MetafileExtension provides JSON schema alongside config.json")
    void testMetafileSchemaIncluded() throws IOException {
        MetafileExtension metafile = new MetafileExtension();
        Map<String, byte[]> configs = metafile.getDefaultConfigs();
        assertThat(configs).containsKeys(
                "object/NNNN-metafile/config.json",
                "object/NNNN-metafile/gocfl-info-1.0.json"
        );
    }

    @Test
    @DisplayName("ThumbnailExtension initConfig extracts scripts and returns notices")
    void testThumbnailInitConfig(@TempDir Path tempDir) throws IOException {
        ThumbnailExtension ext = new ThumbnailExtension();
        Path scriptsDir = tempDir.resolve("scripts");
        AutoconfigResult res = ext.initConfig(scriptsDir.toString(), OcflLogger.nop());

        assertThat(res.getValues()).containsEntry("enable", "true");
        assertThat(res.getValues()).containsKey("scriptfolder");
        assertThat(res.getNotices()).anyMatch(n -> "scripts".equals(n.component()));

        assertThat(Files.exists(scriptsDir.resolve("pdf2thumb.ps1"))).isTrue();
        assertThat(Files.exists(scriptsDir.resolve("pdf2thumb.sh"))).isTrue();
        assertThat(Files.exists(scriptsDir.resolve("video2thumb.ps1"))).isTrue();
        assertThat(Files.exists(scriptsDir.resolve("video2thumb.sh"))).isTrue();
    }
}
