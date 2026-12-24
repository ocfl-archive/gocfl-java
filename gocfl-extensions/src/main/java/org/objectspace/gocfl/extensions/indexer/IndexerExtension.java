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
package org.objectspace.gocfl.extensions.indexer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.Autoconfigurable;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionContentChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionNewVersion;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.indexer.config.ConfigLoader;
import org.objectspace.indexer.core.ActionDispatcher;
import org.objectspace.indexer.model.ResultV2;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Implementation of OCFL Community Extension {@code NNNN-indexer}.
 * <p>
 * Extracts comprehensive technical and preservation metadata (MIME type, PRONOM PUID, checksums, image/audio/video properties)
 * and stores it as versioned JSON Lines streams within OCFL objects.
 *
 * @author Juergen Enge
 */
public class IndexerExtension implements Extension,
        ExtensionObjectChange,
        ExtensionContentChange,
        ExtensionMetadata,
        ExtensionNewVersion,
        Autoconfigurable {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-indexer";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-indexer.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private IndexerConfig config;
    private ActionDispatcher actionDispatcher;
    private OcflLogger logger;

    // Internal in-memory buffer of JSONL entries per version
    private final Map<String, List<IndexerLine>> linesPerVersion = new LinkedHashMap<>();

    /**
     * Constructs a new {@link IndexerExtension}.
     */
    public IndexerExtension() {
        this(new IndexerConfig(), null);
    }

    /**
     * Constructs a new {@link IndexerExtension} with the given configuration.
     *
     * @param config extension configuration
     */
    public IndexerExtension(IndexerConfig config) {
        this(config, null);
    }

    /**
     * Constructs a new {@link IndexerExtension} with configuration and action dispatcher.
     *
     * @param config           extension configuration
     * @param actionDispatcher custom indexer action dispatcher
     */
    public IndexerExtension(IndexerConfig config, ActionDispatcher actionDispatcher) {
        this.config = config != null ? config : new IndexerConfig();
        this.actionDispatcher = actionDispatcher;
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
            this.config = MAPPER.treeToValue(data, IndexerConfig.class);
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
        // Cleanup resources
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

    public ActionDispatcher getActionDispatcher() {
        if (actionDispatcher == null) {
            org.objectspace.indexer.config.IndexerConfig defaultCfg = new org.objectspace.indexer.config.IndexerConfig();
            defaultCfg.getIndexer().getSiegfried().setEnabled(true);
            actionDispatcher = ConfigLoader.createDispatcher(defaultCfg);
        }
        return actionDispatcher;
    }

    public void setActionDispatcher(ActionDispatcher actionDispatcher) {
        this.actionDispatcher = actionDispatcher;
    }

    /**
     * Indexes a local file and records the result for the given version.
     *
     * @param version     version identifier (e.g. {@code "v1"})
     * @param logicalPath logical path inside the OCFL object
     * @param localFile   local file on disk
     * @return extracted {@link ResultV2}
     * @throws Exception if indexing fails
     */
    public ResultV2 recordIndexedFile(String version, String logicalPath, Path localFile) throws Exception {
        ResultV2 result;
        if (localFile != null && Files.exists(localFile)) {
            List<String> actions = (config.getActions() != null && !config.getActions().isEmpty()) ? config.getActions() : null;
            result = getActionDispatcher().doV2(localFile, List.of(logicalPath), actions);
        } else {
            result = ResultV2.empty();
        }
        recordResult(version, logicalPath, result);
        return result;
    }

    /**
     * Indexes a stream and records the result for the given version.
     *
     * @param version     version identifier (e.g. {@code "v1"})
     * @param logicalPath logical path inside the OCFL object
     * @param stream      input stream of content data
     * @return extracted {@link ResultV2}
     * @throws Exception if indexing fails
     */
    public ResultV2 recordIndexedStream(String version, String logicalPath, InputStream stream) throws Exception {
        List<String> actions = (config.getActions() != null && !config.getActions().isEmpty()) ? config.getActions() : null;
        ResultV2 result = getActionDispatcher().stream(stream, List.of(logicalPath), actions);
        recordResult(version, logicalPath, result);
        return result;
    }

    /**
     * Records a pre-computed or mock indexer result for a path.
     *
     * @param version     version identifier
     * @param logicalPath logical path inside the OCFL object
     * @param result      result
     */
    public void recordResult(String version, String logicalPath, ResultV2 result) {
        String ver = version != null ? version : "v1";
        linesPerVersion.computeIfAbsent(ver, k -> new ArrayList<>())
                .add(new IndexerLine(logicalPath, result));
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        Map<String, IndexerResult> files = new HashMap<>();

        for (List<IndexerLine> list : linesPerVersion.values()) {
            for (IndexerLine line : list) {
                if (line.getPath() != null && line.getIndexer() != null) {
                    files.put(line.getPath(), new IndexerResult(line.getIndexer()));
                }
            }
        }
        result.put("indexer", files);
        return result;
    }

    @Override
    public Map<String, String> autoconfig(OcflLogger logger) throws IOException {
        Map<String, String> result = new HashMap<>();
        result.put("siegfried.enabled", "true");
        result.put("enabled", "true");
        result.put("optimize", "false");
        return result;
    }

    @Override
    public boolean needNewVersion() {
        return false;
    }

    @Override
    public void doNewVersion() throws IOException {
        // No new version creation required
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IndexerExtension that = (IndexerExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "IndexerExtension{" +
                "config=" + config +
                '}';
    }
}
