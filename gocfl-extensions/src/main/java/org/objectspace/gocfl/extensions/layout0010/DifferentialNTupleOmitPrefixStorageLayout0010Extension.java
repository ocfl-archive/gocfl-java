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
package org.objectspace.gocfl.extensions.layout0010;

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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0010-differential-n-tuple-omit-prefix-storage-layout}.
 * <p>
 * This extension maps an OCFL object identifier to a pairtree-inspired root directory structure
 * intended to support identifiers with differential tuple segment sizes.
 *
 * @author Juergen Enge
 */
public class DifferentialNTupleOmitPrefixStorageLayout0010Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0010-differential-n-tuple-omit-prefix-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0010-differential-n-tuple-omit-prefix-storage-layout.md");

    private static final String DESCRIPTION = "pairtree-inspired root directory structure intended to support identifiers with differential tuple sizes";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private DifferentialNTupleOmitPrefixStorageLayout0010Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link DifferentialNTupleOmitPrefixStorageLayout0010Extension}.
     */
    public DifferentialNTupleOmitPrefixStorageLayout0010Extension() {
        this(new DifferentialNTupleOmitPrefixStorageLayout0010Config());
    }

    /**
     * Constructs a new {@link DifferentialNTupleOmitPrefixStorageLayout0010Extension} with the given configuration.
     *
     * @param config configuration
     */
    public DifferentialNTupleOmitPrefixStorageLayout0010Extension(DifferentialNTupleOmitPrefixStorageLayout0010Config config) {
        this.config = config != null ? config : new DifferentialNTupleOmitPrefixStorageLayout0010Config();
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
            this.config = MAPPER.treeToValue(data, DifferentialNTupleOmitPrefixStorageLayout0010Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0010-delimiter")) {
            config.setDelimiter(params.get("ext-0010-delimiter"));
        }
        if (params.containsKey("ext-0010-fullIdentifierAsObjectRoot")) {
            config.setFullIdentifierAsObjectRoot(Boolean.parseBoolean(params.get("ext-0010-fullIdentifierAsObjectRoot")));
        }
        if (params.containsKey("ext-0010-tupleSegmentSizes")) {
            String sizes = params.get("ext-0010-tupleSegmentSizes");
            List<Integer> list = new ArrayList<>();
            for (String part : sizes.split(",")) {
                try {
                    list.add(Integer.parseInt(part.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
            config.setTupleSegmentSizes(list);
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
        return DefaultConfigResources.load("storageroot/0010-differential-n-tuple-omit-prefix-storage-layout/config.json");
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
                if (last == id.length() - delimiter.length()) {
                    throw new IllegalArgumentException("Delimiter cannot be at the end of identifier: " + id);
                }
                id = id.substring(last + delimiter.length());
            }
        }

        List<Integer> sizes = config.getTupleSegmentSizes();
        int totalLen = sizes.stream().mapToInt(Integer::intValue).sum();

        if (id.length() != totalLen) {
            throw new IllegalArgumentException(String.format(
                    "Identifier length (%d) does not match sum of tupleSegmentSizes (%d)",
                    id.length(), totalLen));
        }

        for (int i = 0; i < id.length(); i++) {
            char c = id.charAt(i);
            if (c < 0x20 || c > 0x7E) {
                throw new IllegalArgumentException(String.format("Character '%c' (0x%02x) is out of printable ASCII range 0x20-0x7E", c, (int) c));
            }
        }

        List<String> res = new ArrayList<>();
        int offset = 0;
        for (int size : sizes) {
            res.add(id.substring(offset, offset + size));
            offset += size;
        }

        if (config.isFullIdentifierAsObjectRoot()) {
            res.add(id);
        }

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
        DifferentialNTupleOmitPrefixStorageLayout0010Extension that = (DifferentialNTupleOmitPrefixStorageLayout0010Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "DifferentialNTupleOmitPrefixStorageLayout0010Extension{" +
                "config=" + config +
                '}';
    }
}
