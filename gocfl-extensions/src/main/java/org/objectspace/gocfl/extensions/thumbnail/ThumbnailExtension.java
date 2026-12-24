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
package org.objectspace.gocfl.extensions.thumbnail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionArea;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectContentPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectExtractPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectStatePath;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code NNNN-thumbnail}.
 * <p>
 * Generates and stores downscaled preview thumbnails for image and visual files in OCFL objects.
 *
 * @author Juergen Enge
 */
public class ThumbnailExtension implements Extension,
        ExtensionObjectContentPath,
        ExtensionObjectStatePath,
        ExtensionObjectExtractPath,
        ExtensionArea,
        ExtensionObjectChange,
        ExtensionMetadata {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-thumbnail";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-thumbnail.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ThumbnailConfig config;
    private OcflLogger logger;

    // Cache of generated thumbnails per version/path
    private final Map<String, ThumbnailResult> thumbnails = new HashMap<>();

    /**
     * Constructs a new {@link ThumbnailExtension}.
     */
    public ThumbnailExtension() {
        this(new ThumbnailConfig());
    }

    /**
     * Constructs a new {@link ThumbnailExtension} with the given configuration.
     *
     * @param config configuration
     */
    public ThumbnailExtension(ThumbnailConfig config) {
        this.config = config != null ? config : new ThumbnailConfig();
        this.logger = OcflLogger.nop();
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public Object getConfig() {
        return config;
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data != null && !data.isNull()) {
            this.config = MAPPER.treeToValue(data, ThumbnailConfig.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        // No custom CLI parameters required
    }

    @Override
    public void writeConfig(WritableFileSystem fsys) throws IOException {
        if (fsys == null) {
            return;
        }
        try (Writer writer = FileSystemUtils.createWriter(fsys, "config.json")) {
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(writer, config);
        }
    }

    @Override
    public boolean isRegistered() {
        return false;
    }

    @Override
    public void terminate() throws IOException {
        // No resources to clean up
    }

    @Override
    public Extension withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger.with("extension", NAME) : OcflLogger.nop();
        return this;
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildObjectManifestPath(String originalPath, String area) throws IOException {
        if ("thumbnail".equals(area)) {
            String clean = originalPath.replaceAll("^/+", "");
            return "thumbnails/" + clean + "." + config.getExt();
        }
        return originalPath;
    }

    @Override
    public String buildObjectStatePath(String originalPath, String area) throws IOException {
        if ("thumbnail".equals(area)) {
            String clean = originalPath.replaceAll("^/+", "");
            return "thumbnails/" + clean + "." + config.getExt();
        }
        return originalPath;
    }

    @Override
    public String buildObjectExtractPath(String originalPath, String area) throws IOException {
        if ("thumbnail".equals(area) && originalPath.startsWith("thumbnails/")) {
            return originalPath.substring("thumbnails/".length());
        }
        return originalPath;
    }

    @Override
    public String getAreaPath(String area) {
        if ("thumbnail".equals(area)) {
            return "thumbnails";
        }
        return "";
    }

    /**
     * Generates a thumbnail for an image file at the specified source path.
     *
     * @param logicalPath logical path of original file
     * @param sourcePath  actual file on disk
     * @return byte array containing the generated thumbnail
     * @throws IOException if thumbnail generation fails
     */
    public byte[] generateThumbnail(String logicalPath, Path sourcePath) throws IOException {
        if (sourcePath == null || !Files.exists(sourcePath)) {
            return new byte[0];
        }
        try (InputStream in = Files.newInputStream(sourcePath)) {
            return generateThumbnail(logicalPath, in);
        }
    }

    /**
     * Generates a thumbnail from an input stream.
     *
     * @param logicalPath logical path of original file
     * @param inputStream image stream
     * @return byte array containing the thumbnail
     * @throws IOException if generation fails
     */
    public byte[] generateThumbnail(String logicalPath, InputStream inputStream) throws IOException {
        long startTime = System.nanoTime();
        BufferedImage original = ImageIO.read(inputStream);
        if (original == null) {
            return new byte[0];
        }

        int targetWidth = config.getWidth();
        int targetHeight = config.getHeight();

        int origW = original.getWidth();
        int origH = original.getHeight();

        double scale = Math.min((double) targetWidth / origW, (double) targetHeight / origH);
        if (scale > 1.0) {
            scale = 1.0;
        }

        int w = Math.max(1, (int) (origW * scale));
        int h = Math.max(1, (int) (origH * scale));

        BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(original, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(scaled, config.getExt(), baos);
        byte[] bytes = baos.toByteArray();

        double duration = (System.nanoTime() - startTime) / 1_000_000_000.0;
        thumbnails.put(logicalPath, new ThumbnailResult(logicalPath + "." + config.getExt(), w, h, duration));

        return bytes;
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("thumbnails", thumbnails);
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ThumbnailExtension that = (ThumbnailExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "ThumbnailExtension{" +
                "config=" + config +
                '}';
    }
}
