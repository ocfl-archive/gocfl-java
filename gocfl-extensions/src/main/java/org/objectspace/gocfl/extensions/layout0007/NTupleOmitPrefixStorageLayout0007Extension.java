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
package org.objectspace.gocfl.extensions.layout0007;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStorageRootPath;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0007-n-tuple-omit-prefix-storage-layout}.
 * <p>
 * This extension maps an OCFL object identifier to a pairtree-like root directory structure
 * derived from prefix-omitted object identifiers.
 *
 * @author Juergen Enge
 */
public class NTupleOmitPrefixStorageLayout0007Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0007-n-tuple-omit-prefix-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0007-n-tuple-omit-prefix-storage-layout.md");

    private static final String DESCRIPTION = "pairtree-like root directory structure derived from prefix-omitted object identifiers";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private NTupleOmitPrefixStorageLayout0007Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link NTupleOmitPrefixStorageLayout0007Extension}.
     */
    public NTupleOmitPrefixStorageLayout0007Extension() {
        this(new NTupleOmitPrefixStorageLayout0007Config());
    }

    /**
     * Constructs a new {@link NTupleOmitPrefixStorageLayout0007Extension} with the given configuration.
     *
     * @param config configuration
     */
    public NTupleOmitPrefixStorageLayout0007Extension(NTupleOmitPrefixStorageLayout0007Config config) {
        this.config = config != null ? config : new NTupleOmitPrefixStorageLayout0007Config();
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
            this.config = MAPPER.treeToValue(data, NTupleOmitPrefixStorageLayout0007Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0007-delimiter")) {
            config.setDelimiter(params.get("ext-0007-delimiter"));
        }
        if (params.containsKey("ext-0007-tupleSize")) {
            try {
                config.setTupleSize(Integer.parseInt(params.get("ext-0007-tupleSize")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0007-numberOfTuples")) {
            try {
                config.setNumberOfTuples(Integer.parseInt(params.get("ext-0007-numberOfTuples")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0007-zeroPadding")) {
            config.setZeroPadding(params.get("ext-0007-zeroPadding"));
        }
        if (params.containsKey("ext-0007-reverseObjectRoot")) {
            config.setReverseObjectRoot(Boolean.parseBoolean(params.get("ext-0007-reverseObjectRoot")));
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
        return true;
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
        return DefaultConfigResources.load("storageroot/0007-n-tuple-omit-prefix-storage-layout/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildStorageRootPath(Object storageRoot, String id) {
        if (id == null) {
            id = "";
        }

        String delimiter = config.getDelimiter();
        if (delimiter != null && !delimiter.isEmpty()) {
            int last = id.lastIndexOf(delimiter);
            if (last >= 0) {
                id = id.substring(last + delimiter.length());
            }
        }

        int tupleSize = config.getTupleSize();
        int numberOfTuples = config.getNumberOfTuples();
        if (tupleSize < 0 || numberOfTuples < 0) {
            throw new IllegalArgumentException("tupleSize and numberOfTuples must not be negative");
        }

        int targetLength = tupleSize * numberOfTuples;
        int l = id.length();

        if (targetLength > l) {
            String zeroPadding = config.getZeroPadding();
            if ("right".equalsIgnoreCase(zeroPadding)) {
                StringBuilder sb = new StringBuilder(id);
                for (int i = 0; i < targetLength - l; i++) {
                    sb.append('0');
                }
                id = sb.toString();
            } else if ("left".equalsIgnoreCase(zeroPadding)) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < targetLength - l; i++) {
                    sb.append('0');
                }
                sb.append(id);
                id = sb.toString();
            } else {
                throw new IllegalArgumentException(String.format(
                        "Identifier length (%d) is shorter than target length (%d) and zeroPadding is '%s'",
                        l, targetLength, zeroPadding));
            }
        }

        String base = id.substring(0, targetLength);
        if (config.isReverseObjectRoot()) {
            base = new StringBuilder(base).reverse().toString();
        }

        List<String> res = new ArrayList<>();
        for (int i = 0; i < config.getNumberOfTuples(); i++) {
            res.add(base.substring(i * tupleSize, (i + 1) * tupleSize));
        }
        res.add(id);

        return String.join("/", res);
    }

    @Override
    public void writeLayout(WritableFileSystem fsys) throws IOException {
        if (fsys == null) {
            return;
        }
        Map<String, String> layout = Map.of(
                "extension", NAME,
                "description", DESCRIPTION
        );
        try (Writer writer = FileSystemUtils.createWriter(fsys, "ocfl_layout.json")) {
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(writer, layout);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NTupleOmitPrefixStorageLayout0007Extension that = (NTupleOmitPrefixStorageLayout0007Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "NTupleOmitPrefixStorageLayout0007Extension{" +
                "config=" + config +
                '}';
    }
}
