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
package org.objectspace.gocfl.extensions.metafile;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code NNNN-metafile}.
 * <p>
 * Manages sidecar and embedded descriptive metadata files (e.g., JSON, YAML, TOML, XML) with JSON Schema validation.
 *
 * @author Juergen Enge
 */
public class MetafileExtension implements Extension, DefaultConfigProvider, ExtensionObjectChange, ExtensionMetadata {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-metafile";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-metafile.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private MetafileConfig config;
    private URI metadataSource;
    private byte[] schemaBytes;
    private OcflLogger logger;

    // In-memory cache of loaded metadata JSON/text per version
    private final Map<String, Object> metadataMap = new HashMap<>();

    /**
     * Constructs a new {@link MetafileExtension}.
     */
    public MetafileExtension() {
        this(new MetafileConfig());
    }

    /**
     * Constructs a new {@link MetafileExtension} with the given configuration.
     *
     * @param config configuration
     */
    public MetafileExtension(MetafileConfig config) {
        this.config = config != null ? config : new MetafileConfig();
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
        ExternalParam sourceParam = new ExternalParam(NAME, List.of("add", "update", "create"), "source",
                "url with metadata file. $ID will be replaced with object ID i.e. file:///c:/temp/$ID.json", "");
        sourceParam.setRequired(true);

        ExternalParam targetParam = new ExternalParam(NAME, List.of("extract", "objectextension"), "target",
                "url with metadata target folder", "");

        return List.of(sourceParam, targetParam);
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data != null && !data.isNull()) {
            this.config = MAPPER.treeToValue(data, MetafileConfig.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params != null) {
            String val = params.get("ext-" + NAME + "-source");
            if (val == null || val.isBlank()) {
                val = params.get("source");
            }
            if (val != null && !val.isBlank()) {
                val = val.trim();
                try {
                    if (val.matches("^[A-Za-z]:.*")) {
                        this.metadataSource = URI.create("file:///" + val.replace('\\', '/'));
                    } else if (val.startsWith("file://") || val.startsWith("http://") || val.startsWith("https://")) {
                        this.metadataSource = URI.create(val);
                    } else if (val.startsWith("/")) {
                        this.metadataSource = URI.create("file://" + val);
                    } else if (val.contains("://")) {
                        this.metadataSource = URI.create(val);
                    } else {
                        Path currentDir = Paths.get("").toAbsolutePath();
                        this.metadataSource = currentDir.resolve(val).toUri();
                    }
                } catch (Exception e) {
                    if (logger != null) {
                        logger.error("Cannot parse metadata source URI: " + val, e);
                    }
                }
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
        return DefaultConfigResources.load(
                "object/NNNN-metafile/config.json",
                "object/NNNN-metafile/gocfl-info-1.0.json"
        );
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    public URI getMetadataSource() {
        return metadataSource;
    }

    public void setMetadataSource(URI metadataSource) {
        this.metadataSource = metadataSource;
    }

    /**
     * Ingests metadata content from the configured source for the given object ID.
     *
     * @param objectId OCFL object ID
     * @return raw metadata string or object
     * @throws IOException if loading fails
     */
    public Object fetchMetadata(String objectId) throws IOException {
        if (metadataSource == null) {
            throw new IOException("Extension " + NAME + ": required parameter 'source' is not configured (use --ext-" + NAME + "-source or configure [extension." + NAME + "] source)");
        }
        String uriStr = metadataSource.toString().replace("$ID", objectId != null ? objectId : "");
        if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) {
            try {
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest req = HttpRequest.newBuilder(URI.create(uriStr)).GET().build();
                HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    Object parsed = MAPPER.readValue(resp.body(), Object.class);
                    metadataMap.put(objectId, parsed);
                    return parsed;
                } else {
                    throw new IOException("Extension " + NAME + ": failed to fetch metadata from " + uriStr + " (HTTP " + resp.statusCode() + ")");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Extension " + NAME + ": interrupted while fetching metadata from " + uriStr, e);
            }
        } else {
            Path file;
            if (uriStr.startsWith("file:/")) {
                try {
                    file = Paths.get(URI.create(uriStr));
                } catch (Exception e) {
                    String raw = uriStr.replaceFirst("^file:/+", "");
                    file = Paths.get(raw);
                }
            } else {
                file = Paths.get(uriStr);
            }
            if (!Files.exists(file)) {
                throw new IOException("Extension " + NAME + ": metadata source file not found: " + file.toAbsolutePath());
            }
            String content = Files.readString(file);
            Object parsed = MAPPER.readValue(content, Object.class);
            metadataMap.put(objectId, parsed);
            return parsed;
        }
    }

    @Override
    public void updateObjectBefore(Object versionWriter) throws IOException {
        if (versionWriter == null) {
            return;
        }
        if (versionWriter instanceof org.objectspace.gocfl.ocfl.object.VersionWriter vw) {
            String objectId = vw.getObject() != null ? vw.getObject().getId() : null;
            if (metadataSource == null) {
                throw new IOException("Extension " + NAME + ": required parameter 'source' is missing. Please provide it via '--ext-" + NAME + "-source' or in configuration file under [extension." + NAME + "] source");
            }
            Object fetched = fetchMetadata(objectId);
            if (fetched == null) {
                throw new IOException("Extension " + NAME + ": could not fetch metadata from source '" + metadataSource + "' for object '" + objectId + "'");
            }
            if (vw.getObject() != null && vw.getObject().getWriteFS() != null) {
                String storageType = config.getStorageType() != null ? config.getStorageType().toLowerCase() : "extension";
                String storageName = config.getStorageName() != null ? config.getStorageName() : "metadata";
                String fileName = config.getName() != null ? config.getName() : "info.json";
                byte[] jsonBytes = MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(fetched);

                if ("extension".equals(storageType)) {
                    String targetPath = "extensions/" + NAME + "/" + storageName + "/" + fileName;
                    FileSystemUtils.writeString(vw.getObject().getWriteFS(), targetPath, new String(jsonBytes, java.nio.charset.StandardCharsets.UTF_8));
                } else if ("area".equals(storageType)) {
                    vw.addData(jsonBytes, fileName, true, storageName, true, false);
                } else if ("path".equals(storageType)) {
                    String targetPath = storageName + "/" + fileName;
                    vw.addData(jsonBytes, targetPath, true, "", true, false);
                }
            }
        }
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("metafile", metadataMap);
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MetafileExtension that = (MetafileExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "MetafileExtension{" +
                "config=" + config +
                '}';
    }
}
