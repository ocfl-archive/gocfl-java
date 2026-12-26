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
package org.objectspace.gocfl.extensions.layout0006;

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
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0006-flat-omit-prefix-storage-layout}.
 * <p>
 * This extension maps an OCFL object identifier to a storage root directory by removing
 * any prefix prior to the last occurrence of a configured delimiter.
 *
 * @author Juergen Enge
 */
public class FlatOmitPrefixStorageLayout0006Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0006-flat-omit-prefix-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0006-flat-omit-prefix-storage-layout.md");

    private static final String DESCRIPTION = "removes prefix after last occurrence of delimiter";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private FlatOmitPrefixStorageLayout0006Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link FlatOmitPrefixStorageLayout0006Extension}.
     */
    public FlatOmitPrefixStorageLayout0006Extension() {
        this(new FlatOmitPrefixStorageLayout0006Config());
    }

    /**
     * Constructs a new {@link FlatOmitPrefixStorageLayout0006Extension} with the given configuration.
     *
     * @param config configuration
     */
    public FlatOmitPrefixStorageLayout0006Extension(FlatOmitPrefixStorageLayout0006Config config) {
        this.config = config != null ? config : new FlatOmitPrefixStorageLayout0006Config();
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
            this.config = MAPPER.treeToValue(data, FlatOmitPrefixStorageLayout0006Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0006-delimiter")) {
            config.setDelimiter(params.get("ext-0006-delimiter"));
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
        return DefaultConfigResources.load("storageroot/0006-flat-omit-prefix-storage-layout/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildStorageRootPath(Object storageRoot, String id) {
        if (id == null) {
            return "";
        }
        String delimiter = config.getDelimiter();
        if (delimiter != null && !delimiter.isEmpty()) {
            int last = id.lastIndexOf(delimiter);
            if (last >= 0) {
                return id.substring(last + delimiter.length());
            }
        }
        return id;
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
        FlatOmitPrefixStorageLayout0006Extension that = (FlatOmitPrefixStorageLayout0006Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "FlatOmitPrefixStorageLayout0006Extension{" +
                "config=" + config +
                '}';
    }
}
