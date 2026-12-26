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
package org.objectspace.gocfl.extensions.layout0004;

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
import org.objectspace.gocfl.utils.checksum.DigestAlgorithm;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0004-hashed-n-tuple-storage-layout}.
 * <p>
 * This extension maps an OCFL object identifier to an N-tuple directory hierarchy
 * based purely on the hash of the identifier.
 *
 * @author Juergen Enge
 */
public class HashedNTupleStorageLayout0004Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0004-hashed-n-tuple-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0004-hashed-n-tuple-storage-layout.md");

    private static final String DESCRIPTION = "Hashed N-tuple Storage Layout";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private HashedNTupleStorageLayout0004Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link HashedNTupleStorageLayout0004Extension}.
     */
    public HashedNTupleStorageLayout0004Extension() {
        this(new HashedNTupleStorageLayout0004Config());
    }

    /**
     * Constructs a new {@link HashedNTupleStorageLayout0004Extension} with the given configuration.
     *
     * @param config configuration
     */
    public HashedNTupleStorageLayout0004Extension(HashedNTupleStorageLayout0004Config config) {
        this.config = config != null ? config : new HashedNTupleStorageLayout0004Config();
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
            this.config = MAPPER.treeToValue(data, HashedNTupleStorageLayout0004Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0004-digestAlgorithm")) {
            config.setDigestAlgorithm(params.get("ext-0004-digestAlgorithm"));
        }
        if (params.containsKey("ext-0004-tupleSize")) {
            try {
                config.setTupleSize(Integer.parseInt(params.get("ext-0004-tupleSize")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0004-numberOfTuples")) {
            try {
                config.setNumberOfTuples(Integer.parseInt(params.get("ext-0004-numberOfTuples")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0004-shortObjectRoot")) {
            config.setShortObjectRoot(Boolean.parseBoolean(params.get("ext-0004-shortObjectRoot")));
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
        return DefaultConfigResources.load("storageroot/0004-hashed-n-tuple-storage-layout/config.json");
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

        int tupleSize = config.getTupleSize();
        int numberOfTuples = config.getNumberOfTuples();

        if (tupleSize < 0 || tupleSize > 32) {
            throw new IllegalArgumentException("tupleSize must be between 0 and 32, got: " + tupleSize);
        }
        if (numberOfTuples < 0 || numberOfTuples > 32) {
            throw new IllegalArgumentException("numberOfTuples must be between 0 and 32, got: " + numberOfTuples);
        }
        if (tupleSize == 0 || numberOfTuples == 0) {
            tupleSize = 0;
            numberOfTuples = 0;
        }

        String digestName = config.getDigestAlgorithm();
        DigestAlgorithm alg = DigestAlgorithm.from(digestName)
                .orElseThrow(() -> new IllegalArgumentException("Unknown digest algorithm: " + digestName));

        String digestString;
        try {
            MessageDigest md = MessageDigest.getInstance(alg.getJcaStandardName());
            byte[] hash = md.digest(id.getBytes(StandardCharsets.UTF_8));
            digestString = HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate digest for layout: " + digestName, e);
        }

        if (digestString.length() < tupleSize * numberOfTuples) {
            throw new IllegalArgumentException(String.format(
                    "digest length %d is less than tupleSize * numberOfTuples (%d)",
                    digestString.length(), tupleSize * numberOfTuples));
        }

        List<String> dirParts = new ArrayList<>();
        for (int i = 0; i < numberOfTuples; i++) {
            dirParts.add(digestString.substring(i * tupleSize, (i + 1) * tupleSize));
        }

        String objectRoot = config.isShortObjectRoot()
                ? digestString.substring(numberOfTuples * tupleSize)
                : digestString;
        dirParts.add(objectRoot);

        return String.join("/", dirParts);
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
        HashedNTupleStorageLayout0004Extension that = (HashedNTupleStorageLayout0004Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "HashedNTupleStorageLayout0004Extension{" +
                "config=" + config +
                '}';
    }
}
