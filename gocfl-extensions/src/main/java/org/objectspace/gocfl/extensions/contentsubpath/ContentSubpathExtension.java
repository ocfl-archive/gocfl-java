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
package org.objectspace.gocfl.extensions.contentsubpath;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionArea;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectContentPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectExtractPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectStatePath;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code NNNN-content-subpath}.
 * <p>
 * Allows defining logical subpaths inside the content directory and mapping content areas.
 *
 * @author Juergen Enge
 */
public class ContentSubpathExtension implements Extension,
        DefaultConfigProvider,
        ExtensionObjectContentPath,
        ExtensionObjectStatePath,
        ExtensionObjectExtractPath,
        ExtensionArea,
        ExtensionMetadata,
        ExtensionObjectChange {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-content-subpath";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-content-subpath.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ContentSubpathConfig config;
    private String area = "content";
    private OcflLogger logger;

    /**
     * Constructs a new {@link ContentSubpathExtension}.
     */
    public ContentSubpathExtension() {
        this(new ContentSubpathConfig());
    }

    /**
     * Constructs a new {@link ContentSubpathExtension} with the given configuration.
     *
     * @param config configuration
     */
    public ContentSubpathExtension(ContentSubpathConfig config) {
        this.config = config != null ? config : new ContentSubpathConfig();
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
    public List<ExternalParam> getExternalParams() {
        return List.of(
                new ExternalParam(NAME, List.of("extract"), "area",
                        "subpath for extraction (default: 'content'). 'all' for complete extraction", "")
        );
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data != null && !data.isNull()) {
            this.config = MAPPER.treeToValue(data, ContentSubpathConfig.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params != null) {
            String val = params.get("ext-" + NAME + "-area");
            if (val == null || val.isBlank()) {
                val = params.get("area");
            }
            if (val != null && !val.isBlank()) {
                this.area = val.trim();
            }
        }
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
    public Map<String, byte[]> getDefaultConfigs() throws IOException {
        return DefaultConfigResources.load("object/NNNN-content-subpath/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildObjectManifestPath(String originalPath, String area) throws IOException {
        if (area == null || area.isEmpty()) {
            area = this.area;
        }
        if ("full".equals(area)) {
            return originalPath;
        }
        ContentSubpathEntry entry = config.getSubPath().get(area);
        if (entry == null) {
            throw new IOException("invalid area '" + area + "'");
        }
        String p = entry.getPath().trim();
        if (p.isEmpty()) {
            return originalPath;
        }
        return p + "/" + originalPath.replaceAll("^/+", "");
    }

    @Override
    public String buildObjectStatePath(String originalPath, String area) throws IOException {
        if (area == null || area.isEmpty()) {
            area = this.area;
        }
        if ("full".equals(area)) {
            return originalPath;
        }
        ContentSubpathEntry entry = config.getSubPath().get(area);
        if (entry == null) {
            throw new IOException("invalid area '" + area + "'");
        }
        String p = entry.getPath().trim();
        if (p.isEmpty()) {
            return originalPath;
        }
        return p + "/" + originalPath.replaceAll("^/+", "");
    }

    @Override
    public String buildObjectExtractPath(String originalPath, String area) throws IOException {
        if (area == null || area.isEmpty()) {
            area = this.area;
        }
        if ("full".equals(area)) {
            return originalPath;
        }
        ContentSubpathEntry entry = config.getSubPath().get(area);
        if (entry == null) {
            throw new IOException("invalid area '" + area + "'");
        }
        String normalized = originalPath.replaceAll("^/+", "");
        String sub = entry.getPath().replaceAll("^/+|/+$", "");
        if (!sub.isEmpty() && !normalized.startsWith(sub)) {
            throw new IOException("'" + originalPath + "' does not belong to area '" + area + "'");
        }
        String result = normalized;
        if (!sub.isEmpty() && result.startsWith(sub)) {
            result = result.substring(sub.length()).replaceAll("^/+", "");
        }
        return result;
    }

    @Override
    public String getAreaPath(String area) {
        ContentSubpathEntry entry = config.getSubPath().get(area);
        if (entry != null) {
            return entry.getPath();
        }
        return "";
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("", config.getSubPath());

        if (object instanceof Inventory inv) {
            Map<String, String> pathToArea = new HashMap<>();
            for (Map.Entry<String, ContentSubpathEntry> entry : config.getSubPath().entrySet()) {
                String p = entry.getValue().getPath().replaceAll("^/+|/+$", "");
                if (!p.isEmpty()) {
                    pathToArea.put(p, entry.getKey());
                }
            }

            if (inv.getManifest() != null && inv.getManifest().getMap() != null) {
                for (Map.Entry<String, List<String>> entry : inv.getManifest().getMap().entrySet()) {
                    String digest = entry.getKey();
                    List<String> internalPaths = entry.getValue();
                    List<String> areas = new ArrayList<>();
                    if (internalPaths != null) {
                        for (String intPath : internalPaths) {
                            String[] parts = intPath.split("/", 4);
                            if (parts.length >= 3) {
                                String matchedArea = pathToArea.get(parts[2]);
                                if (matchedArea != null && !areas.contains(matchedArea)) {
                                    areas.add(matchedArea);
                                }
                            }
                        }
                    }
                    if (!areas.isEmpty()) {
                        result.put(digest, areas);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContentSubpathExtension that = (ContentSubpathExtension) o;
        return Objects.equals(config, that.config) && Objects.equals(area, that.area);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config, area);
    }

    @Override
    public String toString() {
        return "ContentSubpathExtension{" +
                "config=" + config +
                ", area='" + area + '\'' +
                '}';
    }
}
