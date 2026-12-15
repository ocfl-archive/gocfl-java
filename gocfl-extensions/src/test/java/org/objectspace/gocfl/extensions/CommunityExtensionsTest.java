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
import org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathConfig;
import org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathEntry;
import org.objectspace.gocfl.extensions.contentsubpath.ContentSubpathExtension;
import org.objectspace.gocfl.extensions.filesystem.FilesystemConfig;
import org.objectspace.gocfl.extensions.filesystem.FilesystemExtension;
import org.objectspace.gocfl.extensions.filesystem.FilesystemMeta;
import org.objectspace.gocfl.extensions.metafile.MetafileConfig;
import org.objectspace.gocfl.extensions.metafile.MetafileExtension;
import org.objectspace.gocfl.extensions.mets.MetsConfig;
import org.objectspace.gocfl.extensions.mets.MetsExtension;
import org.objectspace.gocfl.extensions.thumbnail.ThumbnailConfig;
import org.objectspace.gocfl.extensions.thumbnail.ThumbnailExtension;
import org.objectspace.gocfl.extensions.thumbnail.ThumbnailResult;
import org.objectspace.gocfl.extensions.timestamp.TimestampConfig;
import org.objectspace.gocfl.extensions.timestamp.TimestampExtension;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.ManifestV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionsV11;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Community Extensions (content_subpath, filesystem, metafile, thumbnail, timestamp, mets) Tests")
public class CommunityExtensionsTest {

    @Nested
    @DisplayName("GocflExtensions Registry Tests")
    class RegistryTests {

        @Test
        @DisplayName("All 6 new community extensions are registered in the default factory")
        void testFactoryRegistration() throws IOException {
            ExtensionFactory factory = GocflExtensions.createFactory();
            Map<String, String> docs = factory.getExtensionDocs();
            assertThat(docs).containsKey(ContentSubpathExtension.NAME);
            assertThat(docs).containsKey(FilesystemExtension.NAME);
            assertThat(docs).containsKey(MetafileExtension.NAME);
            assertThat(docs).containsKey(ThumbnailExtension.NAME);
            assertThat(docs).containsKey(TimestampExtension.NAME);
            assertThat(docs).containsKey(MetsExtension.NAME);

            Extension ext1 = factory.loadExtensionData("{\"extensionName\": \"" + ContentSubpathExtension.NAME + "\"}", null);
            assertThat(ext1).isInstanceOf(ContentSubpathExtension.class);

            Extension ext2 = factory.loadExtensionData("{\"extensionName\": \"" + FilesystemExtension.NAME + "\"}", null);
            assertThat(ext2).isInstanceOf(FilesystemExtension.class);

            Extension ext3 = factory.loadExtensionData("{\"extensionName\": \"" + MetafileExtension.NAME + "\"}", null);
            assertThat(ext3).isInstanceOf(MetafileExtension.class);

            Extension ext4 = factory.loadExtensionData("{\"extensionName\": \"" + ThumbnailExtension.NAME + "\"}", null);
            assertThat(ext4).isInstanceOf(ThumbnailExtension.class);

            Extension ext5 = factory.loadExtensionData("{\"extensionName\": \"" + TimestampExtension.NAME + "\"}", null);
            assertThat(ext5).isInstanceOf(TimestampExtension.class);

            Extension ext6 = factory.loadExtensionData("{\"extensionName\": \"" + MetsExtension.NAME + "\"}", null);
            assertThat(ext6).isInstanceOf(MetsExtension.class);
        }
    }

    @Nested
    @DisplayName("ContentSubpathExtension (NNNN-content-subpath)")
    class ContentSubpathTests {

        @Test
        @DisplayName("Paths transformation and area validation")
        void testContentSubpathTransformation() throws IOException {
            ContentSubpathConfig config = new ContentSubpathConfig();
            config.getSubPath().put("data", new ContentSubpathEntry("data/files", "payload data files"));
            config.getSubPath().put("docs", new ContentSubpathEntry("documentation", "project documentation"));

            ContentSubpathExtension ext = new ContentSubpathExtension(config);
            ext.withLogger(OcflLogger.nop());

            assertThat(ext.getName()).isEqualTo(ContentSubpathExtension.NAME);
            assertThat(ext.getAreaPath("data")).isEqualTo("data/files");
            assertThat(ext.getAreaPath("docs")).isEqualTo("documentation");
            assertThat(ext.getAreaPath("unknown")).isEmpty();

            // Manifest & State paths
            assertThat(ext.buildObjectManifestPath("a/b.txt", "data")).isEqualTo("data/files/a/b.txt");
            assertThat(ext.buildObjectStatePath("a/b.txt", "data")).isEqualTo("data/files/a/b.txt");
            assertThat(ext.buildObjectManifestPath("a/b.txt", "full")).isEqualTo("a/b.txt");

            // Extract path
            assertThat(ext.buildObjectExtractPath("data/files/a/b.txt", "data")).isEqualTo("a/b.txt");
            assertThat(ext.buildObjectExtractPath("a/b.txt", "full")).isEqualTo("a/b.txt");

            // Extraction error when path does not belong to area
            assertThatThrownBy(() -> ext.buildObjectExtractPath("other/files/a/b.txt", "data"))
                    .isInstanceOf(IOException.class)
                    .hasMessageContaining("does not belong to area");

            // Metadata check
            Map<String, Object> meta = ext.getMetadata(null, null);
            assertThat(meta).containsKey("");
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(ContentSubpathExtension.SPECIFICATION_DOC).isNotEmpty().contains("content-subpath");
        }
    }

    @Nested
    @DisplayName("FilesystemExtension (NNNN-filesystem)")
    class FilesystemTests {

        @Test
        @DisplayName("Record filesystem attributes and export metadata")
        void testFilesystemMetadata(@TempDir Path tempDir) throws IOException {
            Path file = tempDir.resolve("sample.txt");
            Files.writeString(file, "Hello OCFL Filesystem");

            FilesystemExtension ext = new FilesystemExtension();
            ext.recordFileMeta("v1", "sample.txt", file);

            Map<String, Object> metadata = ext.getMetadata(null, null);
            assertThat(metadata).containsKey("filesystem");

            @SuppressWarnings("unchecked")
            Map<String, FilesystemMeta> map = (Map<String, FilesystemMeta>) metadata.get("filesystem");
            assertThat(map).containsKey("sample.txt");
            FilesystemMeta meta = map.get("sample.txt");
            assertThat(meta.getSize()).isEqualTo(21);
            assertThat(meta.getStateVersion()).isEqualTo("v1");
            assertThat(meta.getMTime()).isNotEmpty();
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(FilesystemExtension.SPECIFICATION_DOC).isNotEmpty().contains("filesystem");
        }
    }

    @Nested
    @DisplayName("MetafileExtension (NNNN-metafile)")
    class MetafileTests {

        @Test
        @DisplayName("Load local metafile sidecar and export metadata")
        void testMetafileLocalSource(@TempDir Path tempDir) throws IOException {
            Path metaJson = tempDir.resolve("obj-001.json");
            Files.writeString(metaJson, "{\"title\": \"Archival Document\", \"creator\": \"Basel Library\"}");

            MetafileExtension ext = new MetafileExtension();
            ext.setParams(Map.of("ext-" + MetafileExtension.NAME + "-source", metaJson.toUri().toString().replace("obj-001.json", "$ID.json")));

            Object parsed = ext.fetchMetadata("obj-001");
            assertThat(parsed).isNotNull();

            Map<String, Object> metadata = ext.getMetadata(null, null);
            assertThat(metadata).containsKey("metafile");
        }

        @Test
        @DisplayName("Should fail when required metadata source is missing or not found")
        void testMetafileMissingSource(@TempDir Path tempDir) {
            MetafileExtension ext = new MetafileExtension();
            org.junit.jupiter.api.Assertions.assertThrows(IOException.class, () -> ext.fetchMetadata("obj-001"));

            ext.setParams(Map.of("ext-" + MetafileExtension.NAME + "-source", tempDir.resolve("non-existing.json").toString()));
            org.junit.jupiter.api.Assertions.assertThrows(IOException.class, () -> ext.fetchMetadata("obj-001"));
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(MetafileExtension.SPECIFICATION_DOC).isNotEmpty().contains("metafile");
        }
    }

    @Nested
    @DisplayName("ThumbnailExtension (NNNN-thumbnail)")
    class ThumbnailTests {

        @Test
        @DisplayName("Generate image thumbnail and transform thumbnail area paths")
        void testThumbnailGeneration() throws IOException {
            ThumbnailExtension ext = new ThumbnailExtension(new ThumbnailConfig("extension", "data", "png", 64, 64));

            assertThat(ext.buildObjectManifestPath("photos/pic.jpg", "thumbnail"))
                    .isEqualTo("thumbnails/photos/pic.jpg.png");
            assertThat(ext.buildObjectStatePath("photos/pic.jpg", "thumbnail"))
                    .isEqualTo("thumbnails/photos/pic.jpg.png");
            assertThat(ext.buildObjectExtractPath("thumbnails/photos/pic.jpg.png", "thumbnail"))
                    .isEqualTo("photos/pic.jpg.png");

            // Create test image in memory
            BufferedImage img = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.BLUE);
            g.fillRect(0, 0, 200, 100);
            g.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", baos);
            byte[] inputBytes = baos.toByteArray();

            byte[] thumbBytes = ext.generateThumbnail("photos/pic.jpg", new ByteArrayInputStream(inputBytes));
            assertThat(thumbBytes).isNotEmpty();

            BufferedImage thumbImg = ImageIO.read(new ByteArrayInputStream(thumbBytes));
            assertThat(thumbImg.getWidth()).isLessThanOrEqualTo(64);
            assertThat(thumbImg.getHeight()).isLessThanOrEqualTo(64);

            Map<String, Object> metadata = ext.getMetadata(null, null);
            assertThat(metadata).containsKey("thumbnails");
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(ThumbnailExtension.SPECIFICATION_DOC).isNotEmpty().contains("thumbnail");
        }
    }

    @Nested
    @DisplayName("TimestampExtension (NNNN-timestamp)")
    class TimestampTests {

        @Test
        @DisplayName("Record RFC 3161 timestamps and export metadata")
        void testTimestampRecording() throws IOException {
            TimestampExtension ext = new TimestampExtension();
            ext.setParams(Map.of("ext-" + TimestampExtension.NAME + "-tsa", "https://freetsa.org/tsr"));

            assertThat(((TimestampConfig) ext.getConfig()).getTsa()).isEqualTo("https://freetsa.org/tsr");

            ext.recordTimestamp("v1", "MIIB...mockToken==");
            Map<String, Object> meta = ext.getMetadata(null, null);
            assertThat(meta).containsKey("timestamp");

            @SuppressWarnings("unchecked")
            Map<String, String> map = (Map<String, String>) meta.get("timestamp");
            assertThat(map).containsEntry("v1", "MIIB...mockToken==");
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(TimestampExtension.SPECIFICATION_DOC).isNotEmpty().contains("timestamp");
        }
    }

    @Nested
    @DisplayName("MetsExtension (NNNN-mets)")
    class MetsTests {

        @Test
        @DisplayName("Generate METS XML document from OCFL Inventory")
        void testMetsXmlGeneration() throws IOException {
            MetsExtension ext = new MetsExtension();
            ext.setParams(Map.of("ext-" + MetsExtension.NAME + "-descriptive-metadata", "metadata:desc.xml"));

            InventoryV11 inv = new InventoryV11();
            inv.setId("ark:/12345/bcd987");
            inv.setDigestAlgorithm(DigestAlgorithm.SHA512);

            ManifestV11 manifest = new ManifestV11();
            manifest.addFile("v1/content/doc.pdf", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
            inv.setManifest(manifest);

            VersionsV11 versions = new VersionsV11();
            VersionV11 v1 = new VersionV11();
            v1.setCreated(OffsetDateTime.parse("2026-12-15T10:00:00Z"));
            v1.setMessage("Initial ingestion");
            versions.setVersion(org.objectspace.gocfl.ocfl.inventory.VersionNumber.from("v1"), v1);
            inv.setVersions(versions);

            String xml = ext.generateMetsXml(inv);
            assertThat(xml).contains("<mets:mets")
                    .contains("OBJID=\"ark:/12345/bcd987\"")
                    .contains("CHECKSUM=\"e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855\"")
                    .contains("v1/content/doc.pdf")
                    .contains("LABEL=\"v1\"");

            Map<String, Object> meta = ext.getMetadata(null, inv);
            assertThat(meta).containsKey("mets");
        }

        @Test
        @DisplayName("Specification markdown loading")
        void testSpec() {
            assertThat(MetsExtension.SPECIFICATION_DOC).isNotEmpty().contains("mets");
        }
    }
}
