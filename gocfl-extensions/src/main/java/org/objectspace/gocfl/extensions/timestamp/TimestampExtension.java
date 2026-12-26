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
package org.objectspace.gocfl.extensions.timestamp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code NNNN-timestamp}.
 * <p>
 * Generates and stores RFC 3161 cryptographic timestamps for OCFL inventory files.
 *
 * @author Juergen Enge
 */
public class TimestampExtension implements Extension, DefaultConfigProvider, ExtensionMetadata {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-timestamp";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-timestamp.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TimestampConfig config;
    private OcflLogger logger;

    // In-memory timestamps mapping version head to timestamp token bytes / base64
    private final Map<String, String> timestamps = new HashMap<>();

    /**
     * Constructs a new {@link TimestampExtension}.
     */
    public TimestampExtension() {
        this(new TimestampConfig());
    }

    /**
     * Constructs a new {@link TimestampExtension} with the given configuration.
     *
     * @param config configuration
     */
    public TimestampExtension(TimestampConfig config) {
        this.config = config != null ? config : new TimestampConfig();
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
                new ExternalParam(NAME, List.of("add", "update", "create"), "tsa",
                        "Time Stamping Authority URL for RFC 3161 timestamps", "")
        );
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data != null && !data.isNull()) {
            this.config = MAPPER.treeToValue(data, TimestampConfig.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params != null) {
            String tsaParam = params.get("ext-" + NAME + "-tsa");
            if (tsaParam == null || tsaParam.isBlank()) {
                tsaParam = params.get("tsa");
            }
            if (tsaParam != null && !tsaParam.isBlank()) {
                config.setTsa(tsaParam.trim());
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
        return DefaultConfigResources.load("object/NNNN-timestamp/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    /**
     * Records a timestamp token for a given version.
     *
     * @param version version string (e.g. {@code "v1"})
     * @param token   timestamp token string or base64 representation
     */
    public void recordTimestamp(String version, String token) {
        if (version != null && token != null) {
            timestamps.put(version, token);
        }
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("timestamp", timestamps);
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TimestampExtension that = (TimestampExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "TimestampExtension{" +
                "config=" + config +
                '}';
    }
}
