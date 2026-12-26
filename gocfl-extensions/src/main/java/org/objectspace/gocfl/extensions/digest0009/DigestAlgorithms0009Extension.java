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
package org.objectspace.gocfl.extensions.digest0009;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionFixityDigest;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0009-digest-algorithms}.
 * <p>
 * This extension registers additional digest algorithms (blake2b variants, md5, sha512, sha256, sha1, size)
 * for use in fixity blocks.
 *
 * @author Juergen Enge
 */
public class DigestAlgorithms0009Extension implements Extension, ExtensionFixityDigest, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0009-digest-algorithms";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0009-digest-algorithms.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final List<DigestAlgorithm> FIXITY_DIGESTS = List.of(
            DigestAlgorithm.BLAKE2B_160,
            DigestAlgorithm.BLAKE2B_256,
            DigestAlgorithm.BLAKE2B_384,
            DigestAlgorithm.BLAKE2B_512,
            DigestAlgorithm.MD5,
            DigestAlgorithm.SHA512,
            DigestAlgorithm.SHA256,
            DigestAlgorithm.SHA1,
            DigestAlgorithm.SIZE
    );

    private DigestAlgorithms0009Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link DigestAlgorithms0009Extension}.
     */
    public DigestAlgorithms0009Extension() {
        this(new DigestAlgorithms0009Config());
    }

    /**
     * Constructs a new {@link DigestAlgorithms0009Extension} with the given configuration.
     *
     * @param config configuration
     */
    public DigestAlgorithms0009Extension(DigestAlgorithms0009Config config) {
        this.config = config != null ? config : new DigestAlgorithms0009Config();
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
            this.config = MAPPER.treeToValue(data, DigestAlgorithms0009Config.class);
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
        return DefaultConfigResources.load("object/0009-digest-algorithms/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public List<DigestAlgorithm> getFixityDigests() {
        return FIXITY_DIGESTS;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DigestAlgorithms0009Extension that = (DigestAlgorithms0009Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "DigestAlgorithms0009Extension{" +
                "config=" + config +
                '}';
    }
}
