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
package org.objectspace.gocfl.extensions.layout0002;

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
 * Implementation of OCFL Community Extension {@code 0002-flat-direct-storage-layout}.
 * <p>
 * This extension provides a one-to-one direct mapping from object identifier to storage root path.
 *
 * @author Juergen Enge
 */
public class FlatDirectStorageLayout0002Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0002-flat-direct-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0002-flat-direct-storage-layout.md");

    private static final String DESCRIPTION = "one to one mapping without changes";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private FlatDirectStorageLayout0002Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link FlatDirectStorageLayout0002Extension}.
     */
    public FlatDirectStorageLayout0002Extension() {
        this(new FlatDirectStorageLayout0002Config());
    }

    /**
     * Constructs a new {@link FlatDirectStorageLayout0002Extension} with the given configuration.
     *
     * @param config configuration
     */
    public FlatDirectStorageLayout0002Extension(FlatDirectStorageLayout0002Config config) {
        this.config = config != null ? config : new FlatDirectStorageLayout0002Config();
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
            this.config = MAPPER.treeToValue(data, FlatDirectStorageLayout0002Config.class);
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
        return DefaultConfigResources.load("storageroot/0002-flat-direct-storage-layout/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildStorageRootPath(Object storageRoot, String id) {
        return id != null ? id : "";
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
        FlatDirectStorageLayout0002Extension that = (FlatDirectStorageLayout0002Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "FlatDirectStorageLayout0002Extension{" +
                "config=" + config +
                '}';
    }
}
