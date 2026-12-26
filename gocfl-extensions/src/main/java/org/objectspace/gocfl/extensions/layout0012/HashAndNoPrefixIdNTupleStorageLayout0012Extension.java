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
package org.objectspace.gocfl.extensions.layout0012;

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
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code 0012-hash-and-no-prefix-id-n-tuple-storage-layout}.
 * <p>
 * This extension maps an OCFL object identifier to an N-tuple directory hierarchy
 * based on the hash of the prefix-omitted identifier, with an encapsulating directory for the object ID.
 *
 * @author Juergen Enge
 */
public class HashAndNoPrefixIdNTupleStorageLayout0012Extension implements Extension, ExtensionStorageRootPath, DefaultConfigProvider {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0012-hash-and-no-prefix-id-n-tuple-storage-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0012-hash-and-no-prefix-id-n-tuple-storage-layout.md");

    private static final String DESCRIPTION = "Hashed Truncated N-tuple Trees with Non-prefixed Object ID Encapsulating Directory for OCFL Storage Hierarchies";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private HashAndNoPrefixIdNTupleStorageLayout0012Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link HashAndNoPrefixIdNTupleStorageLayout0012Extension}.
     */
    public HashAndNoPrefixIdNTupleStorageLayout0012Extension() {
        this(new HashAndNoPrefixIdNTupleStorageLayout0012Config());
    }

    /**
     * Constructs a new {@link HashAndNoPrefixIdNTupleStorageLayout0012Extension} with the given configuration.
     *
     * @param config configuration
     */
    public HashAndNoPrefixIdNTupleStorageLayout0012Extension(HashAndNoPrefixIdNTupleStorageLayout0012Config config) {
        this.config = config != null ? config : new HashAndNoPrefixIdNTupleStorageLayout0012Config();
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
            this.config = MAPPER.treeToValue(data, HashAndNoPrefixIdNTupleStorageLayout0012Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0012-digestAlgorithm")) {
            config.setDigestAlgorithm(params.get("ext-0012-digestAlgorithm"));
        }
        if (params.containsKey("ext-0012-tupleSize")) {
            try {
                config.setTupleSize(Integer.parseInt(params.get("ext-0012-tupleSize")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0012-numberOfTuples")) {
            try {
                config.setNumberOfTuples(Integer.parseInt(params.get("ext-0012-numberOfTuples")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0012-delimiters")) {
            String delims = params.get("ext-0012-delimiters");
            config.setDelimiters(Arrays.asList(delims.split(",")));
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
        return DefaultConfigResources.load("storageroot/0012-hash-and-no-prefix-id-n-tuple-storage-layout/config.json");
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

        String idNoPrefix = removePrefixes(id, config.getDelimiters());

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
            byte[] hash = md.digest(idNoPrefix.getBytes(StandardCharsets.UTF_8));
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

        String encap = escape(idNoPrefix);
        if (encap.length() > 100) {
            encap = encap.substring(0, 100) + "-" + digestString;
        }
        dirParts.add(encap);

        return String.join("/", dirParts);
    }

    private static String removePrefixes(String id, List<String> delimiters) {
        if (id == null || id.length() <= 1 || delimiters == null || delimiters.isEmpty()) {
            return id != null ? id : "";
        }
        int rightmostIdx = 0;
        String idMinus1 = id.substring(0, id.length() - 1);
        for (String delim : delimiters) {
            if (delim != null && !delim.isEmpty()) {
                int idx = idMinus1.lastIndexOf(delim);
                if (idx != -1) {
                    rightmostIdx = Math.max(rightmostIdx, idx + delim.length());
                }
            }
        }
        if (rightmostIdx > 0) {
            return id.substring(rightmostIdx);
        }
        return id;
    }

    private static String escape(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < str.length(); ) {
            int codePoint = str.codePointAt(i);
            i += Character.charCount(codePoint);

            if ((codePoint >= 'a' && codePoint <= 'z') ||
                    (codePoint >= 'A' && codePoint <= 'Z') ||
                    (codePoint >= '0' && codePoint <= '9') ||
                    codePoint == '-' || codePoint == '_') {
                sb.appendCodePoint(codePoint);
            } else {
                byte[] bytes = new String(Character.toChars(codePoint)).getBytes(StandardCharsets.UTF_8);
                for (byte b : bytes) {
                    sb.append(String.format("%%%02x", b & 0xFF));
                }
            }
        }
        return sb.toString();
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
        HashAndNoPrefixIdNTupleStorageLayout0012Extension that = (HashAndNoPrefixIdNTupleStorageLayout0012Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "HashAndNoPrefixIdNTupleStorageLayout0012Extension{" +
                "config=" + config +
                '}';
    }
}
