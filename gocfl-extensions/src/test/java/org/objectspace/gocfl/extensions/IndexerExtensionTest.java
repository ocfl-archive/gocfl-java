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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectspace.gocfl.extensions.indexer.IndexerConfig;
import org.objectspace.gocfl.extensions.indexer.IndexerExtension;
import org.objectspace.gocfl.extensions.indexer.IndexerLine;
import org.objectspace.gocfl.extensions.indexer.IndexerResult;
import org.objectspace.gocfl.ocfl.extension.AutoconfigResult;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.indexer.model.ResultV2;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IndexerExtension (NNNN-indexer) Tests")
public class IndexerExtensionTest {

    @Nested
    @DisplayName("Registry Tests")
    class RegistryTests {

        @Test
        @DisplayName("NNNN-indexer is registered in default factory")
        void testFactoryRegistration() throws IOException {
            ExtensionFactory factory = GocflExtensions.createFactory();
            assertThat(factory.getExtensionDocs()).containsKey(IndexerExtension.NAME);

            Extension ext = factory.loadExtensionData("{\"extensionName\": \"" + IndexerExtension.NAME + "\"}", null);
            assertThat(ext).isInstanceOf(IndexerExtension.class);
            assertThat(ext.getName()).isEqualTo(IndexerExtension.NAME);
            assertThat(ext.isRegistered()).isFalse();
        }
    }

    @Nested
    @DisplayName("Configuration & Lifecycle Tests")
    class ConfigTests {

        @Test
        @DisplayName("IndexerConfig defaults and custom properties")
        void testConfigProperties() {
            IndexerConfig config = new IndexerConfig();
            assertThat(config.getExtensionName()).isEqualTo(IndexerExtension.NAME);
            assertThat(config.getStorageType()).isEqualTo("extension");
            assertThat(config.getStorageName()).isEqualTo("metadata");
            assertThat(config.getCompress()).isEqualTo("none");
            assertThat(config.getActions()).isEmpty();

            config.setStorageType("area");
            config.setStorageName("idx");
            config.setCompress("gzip");
            config.setActions(List.of("siegfried", "checksum", "tika"));

            assertThat(config.getStorageType()).isEqualTo("area");
            assertThat(config.getStorageName()).isEqualTo("idx");
            assertThat(config.getCompress()).isEqualTo("gzip");
            assertThat(config.getActions()).containsExactly("siegfried", "checksum", "tika");
        }

        @Test
        @DisplayName("Autoconfig returns structured Java-specific probe parameters and notices")
        void testAutoconfig() throws IOException {
            IndexerExtension ext = new IndexerExtension();
            AutoconfigResult auto = ext.autoconfig(OcflLogger.nop());
            assertThat(auto).isNotNull();
            assertThat(auto.getValues()).containsEntry("enabled", "true");
            assertThat(auto.getValues()).containsEntry("siegfried.enabled", "true");
            assertThat(auto.getValues()).containsEntry("tika.enabled", "true");
            assertThat(auto.getNotices()).anyMatch(n -> "tika".equals(n.component()) && n.message().contains("in-process"));
            assertThat(auto.getNotices()).anyMatch(n -> "droid".equals(n.component()) && n.message().contains("fallback"));
        }
    }

    @Nested
    @DisplayName("Obfuscation Tests")
    class ObfuscationTests {

        @Test
        @DisplayName("Obfuscate clears metadata and errors while preserving technical formats and checksums")
        void testObfuscate() {
            ResultV2 raw = new ResultV2();
            raw.setMimetype("text/plain");
            raw.setPronom("x-fmt/111");
            raw.addChecksum("sha256", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
            raw.setMetadata("secret", "sensitive path /var/data/private.txt");
            raw.addError("clamav", "connection timeout to /private/socket");

            IndexerResult result = new IndexerResult(raw);
            assertThat(result.getMetadata()).containsKey("secret");
            assertThat(result.getErrors()).containsKey("clamav");
            assertThat(result.getMimetype()).isEqualTo("text/plain");

            result.obfuscate();

            assertThat(result.getMetadata()).isEmpty();
            assertThat(result.getErrors()).isEmpty();
            assertThat(result.getMimetype()).isEqualTo("text/plain");
            assertThat(result.getPronom()).isEqualTo("x-fmt/111");
            assertThat(result.getChecksum()).containsKey("sha256");
        }
    }

    @Nested
    @DisplayName("Indexing & Metadata Tests")
    class IndexingTests {

        @Test
        @DisplayName("Index local file and verify JSONL entries and metadata extraction")
        void testIndexLocalFile(@TempDir Path tempDir) throws Exception {
            IndexerConfig config = new IndexerConfig();
            config.setActions(List.of("siegfried", "checksum"));

            IndexerExtension extension = new IndexerExtension(config);

            Path sampleFile = tempDir.resolve("sample.txt");
            Files.writeString(sampleFile, "Hello OCFL Indexer World!", StandardCharsets.UTF_8);

            ResultV2 result = extension.recordIndexedFile("v1", "content/sample.txt", sampleFile);

            assertThat(result).isNotNull();
            assertThat(result.getChecksum()).isNotEmpty();
            assertThat(result.getChecksum()).containsKey("sha256");

            Map<String, Object> meta = extension.getMetadata(null, null);
            assertThat(meta).containsKey("indexer");

            @SuppressWarnings("unchecked")
            Map<String, IndexerResult> files = (Map<String, IndexerResult>) meta.get("indexer");
            assertThat(files).containsKey("content/sample.txt");
            IndexerResult idxRes = files.get("content/sample.txt");
            assertThat(idxRes.getChecksum()).containsKey("sha256");
        }

        @Test
        @DisplayName("Index stream on-the-fly and verify metadata")
        void testStreamIndexing() throws Exception {
            IndexerConfig config = new IndexerConfig();
            config.setActions(List.of("checksum"));

            IndexerExtension extension = new IndexerExtension(config);

            byte[] data = "{\"key\": \"value\", \"ocfl\": 1.1}".getBytes(StandardCharsets.UTF_8);
            try (ByteArrayInputStream in = new ByteArrayInputStream(data)) {
                ResultV2 res = extension.recordIndexedStream("v1", "data.json", in);
                assertThat(res).isNotNull();
                assertThat(res.getSize()).isEqualTo(data.length);
                assertThat(res.getChecksum()).containsKey("sha256");
            }

            Map<String, Object> meta = extension.getMetadata(null, null);
            @SuppressWarnings("unchecked")
            Map<String, IndexerResult> files = (Map<String, IndexerResult>) meta.get("indexer");
            assertThat(files).containsKey("data.json");
        }

        @Test
        @DisplayName("IndexerLine model equality and getters")
        void testIndexerLine() {
            ResultV2 res = new ResultV2();
            res.setMimetype("application/json");
            IndexerLine line1 = new IndexerLine("v1/content/doc.json", res);
            IndexerLine line2 = new IndexerLine("v1/content/doc.json", res);

            assertThat(line1).isEqualTo(line2);
            assertThat(line1.getPath()).isEqualTo("v1/content/doc.json");
            assertThat(line1.getIndexer().getMimetype()).isEqualTo("application/json");
            assertThat(line1.toString()).contains("v1/content/doc.json");
        }
    }
}
