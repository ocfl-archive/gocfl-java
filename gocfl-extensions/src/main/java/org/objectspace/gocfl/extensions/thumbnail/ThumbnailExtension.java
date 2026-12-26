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
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.AutoconfigResult;
import org.objectspace.gocfl.ocfl.extension.Autoconfigurable;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.InitializableConfig;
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
import org.objectspace.indexer.util.ProgramChecker;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
        ExtensionMetadata,
        DefaultConfigProvider,
        InitializableConfig,
        Autoconfigurable {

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

    private static final String SCRIPT_RESOURCE_BASE = "/org/objectspace/gocfl/extensions/thumbnail/scripts/";
    private static final List<String> SCRIPT_FILES = List.of(
            "pdf2thumb.ps1",
            "pdf2thumb.sh",
            "video2thumb.ps1",
            "video2thumb.sh"
    );

    @Override
    public Map<String, byte[]> getDefaultConfigs() throws IOException {
        return DefaultConfigResources.load("object/NNNN-thumbnail/config.json");
    }

    @Override
    public AutoconfigResult initConfig(String scriptFolder, OcflLogger logger) throws IOException {
        AutoconfigResult result = probeTools();
        Path gs = findGhostscript();
        Path ffmpeg = ProgramChecker.findExecutable("ffmpeg");
        Path convert = findImageMagickConvert();

        if (scriptFolder != null && !scriptFolder.isBlank()) {
            Path targetDir = Path.of(scriptFolder);
            Files.createDirectories(targetDir);
            int extracted = 0;
            for (String scriptName : SCRIPT_FILES) {
                String content = loadScriptTemplate(scriptName);
                if (gs != null) {
                    content = content.replace("%%GHOSTSCRIPT%%", gs.toString())
                            .replace("%%GHOSTSCRIPT_PARAMS%%", "");
                }
                if (ffmpeg != null) {
                    content = content.replace("%%FFMPEG%%", ffmpeg.toString())
                            .replace("%%FFMPEG_PARAMS%%", "");
                }
                if (convert != null) {
                    content = content.replace("%%CONVERT%%", convert.toString())
                            .replace("%%CONVERT_PARAMS%%", "");
                }
                Path dest = targetDir.resolve(scriptName);
                Files.writeString(dest, content, StandardCharsets.UTF_8);
                if (scriptName.endsWith(".sh")) {
                    try {
                        Set<PosixFilePermission> perms = EnumSet.of(
                                PosixFilePermission.OWNER_READ,
                                PosixFilePermission.OWNER_WRITE,
                                PosixFilePermission.OWNER_EXECUTE,
                                PosixFilePermission.GROUP_READ,
                                PosixFilePermission.GROUP_EXECUTE,
                                PosixFilePermission.OTHERS_READ,
                                PosixFilePermission.OTHERS_EXECUTE
                        );
                        Files.setPosixFilePermissions(dest, perms);
                    } catch (UnsupportedOperationException ignored) {
                        // Windows filesystem
                    }
                }
                extracted++;
            }
            result.putValue("scriptfolder", targetDir.toAbsolutePath().normalize().toString().replace("\\", "/"));
            result.addInfo("scripts", extracted + " thumbnail scripts extracted", targetDir.toAbsolutePath().normalize().toString());
        }
        return result;
    }

    @Override
    public AutoconfigResult autoconfig(OcflLogger logger) throws IOException {
        return probeTools();
    }

    private AutoconfigResult probeTools() {
        AutoconfigResult result = new AutoconfigResult();
        result.putValue("enable", "true");
        result.putValue("background", "none");

        Path convert = findImageMagickConvert();
        if (convert != null) {
            result.addInfo("imagemagick", "ImageMagick found for thumbnail resizing", convert.toString());
        } else {
            result.addWarning("imagemagick", "ImageMagick not found; script-based PDF/video thumbnails require magick/convert", "install ImageMagick and add it to PATH");
        }

        Path gs = findGhostscript();
        if (gs != null) {
            result.addInfo("ghostscript", "Ghostscript found for PDF thumbnails", gs.toString());
        } else {
            result.addWarning("ghostscript", "Ghostscript not found; PDF thumbnail script requires gs/gswin64c", "install Ghostscript and add it to PATH");
        }

        Path ffmpeg = ProgramChecker.findExecutable("ffmpeg");
        if (ffmpeg != null) {
            result.addInfo("ffmpeg", "ffmpeg found for video thumbnails", ffmpeg.toString());
        } else {
            result.addWarning("ffmpeg", "ffmpeg not found; video thumbnail script requires ffmpeg", "install ffmpeg and add it to PATH");
        }

        return result;
    }

    private static Path findGhostscript() {
        for (String candidate : new String[]{"gs", "gswin64c", "gswin32c"}) {
            Path p = ProgramChecker.findExecutable(candidate);
            if (p != null) {
                return p;
            }
        }
        return null;
    }

    private static Path findImageMagickConvert() {
        Path magick = ProgramChecker.findExecutable("magick");
        if (magick != null) {
            return magick;
        }
        return ProgramChecker.findExecutable("convert");
    }

    private static String loadScriptTemplate(String scriptName) throws IOException {
        String resourcePath = SCRIPT_RESOURCE_BASE + scriptName;
        try (InputStream in = ThumbnailExtension.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IOException("Embedded thumbnail script resource not found: " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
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
