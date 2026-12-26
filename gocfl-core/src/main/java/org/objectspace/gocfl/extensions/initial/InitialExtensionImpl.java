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
package org.objectspace.gocfl.extensions.initial;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.InitialExtension;
import org.objectspace.gocfl.ocfl.extension.config.InitialConfig;
import org.objectspace.gocfl.ocfl.extension.config.ManagerConfig;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of the OCFL {@code initial} extension (analogous to {@code pkg/extensions/ext_initial} in gocfl).
 * <p>
 * This extension allows indication that the semantics of a particular extension takes precedence
 * over all other extensions.
 */
public class InitialExtensionImpl implements InitialExtension, DefaultConfigProvider {

    /**
     * Unique name of the extension.
     */
    public static final String NAME = InitialConfig.INITIAL_EXTENSION_NAME;

    /**
     * Embedded markdown documentation for the extension.
     */
    public static final String SPECIFICATION_DOC;

    static {
        String doc = "";
        try {
            InputStream in = InitialExtensionImpl.class.getResourceAsStream("/org/objectspace/gocfl/extensions/initial/initial.md");
            if (in == null) {
                in = InitialExtensionImpl.class.getResourceAsStream("/org/objectspace/gocfl/ocfl/extension/initial.md");
            }
            if (in != null) {
                try (InputStream stream = in) {
                    doc = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception ignored) {
        }
        SPECIFICATION_DOC = doc;
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private InitialConfig config;
    private OcflLogger logger;
    private boolean strictExtensionConfig;

    /**
     * Constructs a new {@link InitialExtensionImpl} pointing to the default manager.
     */
    public InitialExtensionImpl() {
        this(new InitialConfig(ManagerConfig.GOCFL_EXTENSION_MANAGER_NAME));
    }

    /**
     * Constructs a new {@link InitialExtensionImpl} with the given configuration.
     *
     * @param config initial configuration
     */
    public InitialExtensionImpl(InitialConfig config) {
        this.config = config != null ? config : new InitialConfig(ManagerConfig.GOCFL_EXTENSION_MANAGER_NAME);
        this.logger = OcflLogger.nop();
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public InitialConfig getConfig() {
        return config;
    }

    @Override
    public String getExtension() {
        return config != null ? config.getExtension() : null;
    }

    @Override
    public void setExtension(String ext) {
        if (config == null) {
            config = new InitialConfig(ext);
        } else {
            config.setExtension(ext);
        }
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data == null || data.isNull()) {
            return;
        }
        this.config = MAPPER.treeToValue(data, InitialConfig.class);
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        String strictVal = params.get(ExtensionFactory.PARAM_STRICT_EXTENSION_CONFIG);
        if (strictVal == null) {
            strictVal = params.get(ExtensionFactory.PARAM_VALIDATE_EXTENSION_CONFIG);
        }
        if (strictVal != null) {
            this.strictExtensionConfig = Boolean.parseBoolean(strictVal);
        }

        String paramKey = "ext-" + NAME + "-extension";
        if (params.containsKey(paramKey)) {
            setExtension(params.get(paramKey));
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
        Map<String, byte[]> configs = new LinkedHashMap<>();
        String base = "/org/objectspace/gocfl/extensions/initial/defaults/";
        for (String rel : new String[]{"object/initial/config.json", "storageroot/initial/config.json"}) {
            try (InputStream in = InitialExtensionImpl.class.getResourceAsStream(base + rel)) {
                if (in == null) {
                    throw new IOException("Embedded default config resource not found: " + base + rel);
                }
                configs.put(rel, in.readAllBytes());
            }
        }
        return configs;
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InitialExtensionImpl that = (InitialExtensionImpl) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "InitialExtensionImpl{" +
                "config=" + config +
                '}';
    }
}
