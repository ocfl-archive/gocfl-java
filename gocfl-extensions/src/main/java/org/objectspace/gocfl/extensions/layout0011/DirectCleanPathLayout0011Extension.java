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
package org.objectspace.gocfl.extensions.layout0011;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectContentPath;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Implementation of OCFL Community Extension {@code 0011-direct-clean-path-layout}.
 * <p>
 * This extension maps OCFL object identifiers to storage paths, or logical paths to content paths,
 * by sanitizing or encoding dangerous characters.
 *
 * @author Juergen Enge
 */
public class DirectCleanPathLayout0011Extension implements Extension, DefaultConfigProvider, ExtensionStorageRootPath, ExtensionObjectContentPath, org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectExtractPath {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "0011-direct-clean-path-layout";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("0011-direct-clean-path-layout.md");

    private static final String DESCRIPTION = "Maps OCFL object identifiers to storage paths or as an object extension that maps logical paths to content paths. This is done by replacing or removing \"dangerous characters\" from names";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final Pattern RULE_ALL = Pattern.compile(
            "[\\x00-\\x1f\\x7f\\s*?:\\[\\]\"<>|(){}&'!;#@]"
    );
    private static final Pattern RULE_WHITESPACE = Pattern.compile(
            "\\s"
    );
    private static final Pattern RULE_EQUAL = Pattern.compile(
            "=(u[a-zA-Z0-9]{4})"
    );
    private static final Pattern RULE_15 = Pattern.compile(
            "[\\x00-\\x1F\\x7F\\n\\r\\t*?:\\[\\]\"<>|(){}&'!;#@]"
    );
    private static final Pattern RULE_246 = Pattern.compile(
            "^[\\-~\\s]*(.*?)[\\-~\\s]*$",
            Pattern.DOTALL
    );
    private static final Pattern RULE_PERIODS = Pattern.compile(
            "^\\.+$"
    );

    private DirectCleanPathLayout0011Config config;
    private OcflLogger logger;

    /**
     * Constructs a new {@link DirectCleanPathLayout0011Extension}.
     */
    public DirectCleanPathLayout0011Extension() {
        this(new DirectCleanPathLayout0011Config());
    }

    /**
     * Constructs a new {@link DirectCleanPathLayout0011Extension} with the given configuration.
     *
     * @param config configuration
     */
    public DirectCleanPathLayout0011Extension(DirectCleanPathLayout0011Config config) {
        this.config = config != null ? config : new DirectCleanPathLayout0011Config();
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
            this.config = MAPPER.treeToValue(data, DirectCleanPathLayout0011Config.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params == null) {
            return;
        }
        if (params.containsKey("ext-0011-maxPathnameLen")) {
            try {
                config.setMaxPathnameLen(Integer.parseInt(params.get("ext-0011-maxPathnameLen")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0011-maxPathSegmentLen")) {
            try {
                config.setMaxPathSegmentLen(Integer.parseInt(params.get("ext-0011-maxPathSegmentLen")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0011-replacementString")) {
            config.setReplacementString(params.get("ext-0011-replacementString"));
        }
        if (params.containsKey("ext-0011-whitespaceReplacementString")) {
            config.setWhitespaceReplacementString(params.get("ext-0011-whitespaceReplacementString"));
        }
        if (params.containsKey("ext-0011-utfEncode")) {
            config.setUtfEncode(Boolean.parseBoolean(params.get("ext-0011-utfEncode")));
        }
        if (params.containsKey("ext-0011-fallbackDigestAlgorithm")) {
            config.setFallbackDigestAlgorithm(params.get("ext-0011-fallbackDigestAlgorithm"));
        }
        if (params.containsKey("ext-0011-fallbackFolder")) {
            config.setFallbackFolder(params.get("ext-0011-fallbackFolder"));
        }
        if (params.containsKey("ext-0011-numberOfFallbackTuples")) {
            try {
                config.setNumberOfFallbackTuples(Integer.parseInt(params.get("ext-0011-numberOfFallbackTuples")));
            } catch (NumberFormatException ignored) {
            }
        }
        if (params.containsKey("ext-0011-fallbackTupleSize")) {
            try {
                config.setFallbackTupleSize(Integer.parseInt(params.get("ext-0011-fallbackTupleSize")));
            } catch (NumberFormatException ignored) {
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
        return DefaultConfigResources.load(
                "object/0011-direct-clean-path-layout/config.json",
                "storageroot/0011-direct-clean-path-layout/config.json"
        );
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public String buildStorageRootPath(Object storageRoot, String id) {
        return build(id);
    }

    @Override
    public String buildObjectManifestPath(String originalPath, String area) {
        return build(originalPath);
    }

    @Override
    public String buildObjectExtractPath(String originalPath, String area) {
        return originalPath;
    }

    /**
     * Sanitizes and builds the clean direct path according to the 0011 specification.
     *
     * @param fname input identifier or relative path
     * @return clean path
     */
    public String build(String fname) {
        if (fname == null) {
            fname = "";
        }

        String[] parts = fname.split("[/\\\\]");
        List<String> res = new ArrayList<>();
        boolean fallback = false;

        for (String p : parts) {
            if (p == null || p.isEmpty()) {
                continue;
            }
            String n = p;
            if (config.isUtfEncode()) {
                n = RULE_EQUAL.matcher(n).replaceAll("=u003D$1");
                Matcher m = RULE_ALL.matcher(n);
                StringBuilder sb = new StringBuilder();
                while (m.find()) {
                    String match = m.group();
                    byte[] bytes = match.getBytes(StandardCharsets.UTF_8);
                    StringBuilder rep = new StringBuilder();
                    for (byte b : bytes) {
                        rep.append(String.format("=u%04X", b & 0xFF));
                    }
                    m.appendReplacement(sb, Matcher.quoteReplacement(rep.toString()));
                }
                m.appendTail(sb);
                n = sb.toString();

                if (n.startsWith("~")) {
                    n = String.format("=u%04X%s", (int) '~', n.substring(1));
                }
                if (RULE_PERIODS.matcher(n).matches()) {
                    n = String.format("=u%04X%s", (int) n.charAt(0), n.substring(1));
                }
            } else {
                n = RULE_WHITESPACE.matcher(n).replaceAll(Matcher.quoteReplacement(config.getWhitespaceReplacementString()));
                n = RULE_15.matcher(n).replaceAll(Matcher.quoteReplacement(config.getReplacementString()));
                Matcher m246 = RULE_246.matcher(n);
                if (m246.find()) {
                    n = m246.group(1);
                }
                if (RULE_PERIODS.matcher(n).matches()) {
                    n = config.getReplacementString() + n.substring(1);
                }
            }

            if (n.isEmpty()) {
                continue;
            }
            if (n.length() > config.getMaxPathSegmentLen()) {
                fallback = true;
                break;
            }
            res.add(n);
        }

        String p = String.join("/", res);
        if (p.length() > config.getMaxPathnameLen()) {
            fallback = true;
        }

        if (fallback) {
            String digestName = config.getFallbackDigestAlgorithm();
            DigestAlgorithm alg = DigestAlgorithm.from(digestName)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown fallback digest algorithm: " + digestName));

            String digestString;
            try {
                MessageDigest md = MessageDigest.getInstance(alg.getJcaStandardName());
                byte[] hash = md.digest(fname.getBytes(StandardCharsets.UTF_8));
                digestString = HexFormat.of().formatHex(hash);
            } catch (Exception e) {
                throw new IllegalStateException("Failed to calculate fallback digest: " + digestName, e);
            }

            int segmentLen = config.getMaxPathSegmentLen();
            List<String> digestSegments = new ArrayList<>();
            while (digestString.length() > segmentLen) {
                digestSegments.add(digestString.substring(0, segmentLen));
                digestString = digestString.substring(segmentLen);
            }
            if (!digestString.isEmpty()) {
                digestSegments.add(digestString);
            }

            List<String> fallbackParts = new ArrayList<>();
            if (config.getFallbackFolder() != null && !config.getFallbackFolder().isEmpty()) {
                fallbackParts.add(config.getFallbackFolder());
            }

            String fullDigest = String.join("", digestSegments);
            int tupleSize = config.getFallbackTupleSize();
            int numTuples = config.getNumberOfFallbackTuples();
            for (int i = 0; i < numTuples; i++) {
                fallbackParts.add(fullDigest.substring(i * tupleSize, (i + 1) * tupleSize));
            }
            fallbackParts.addAll(digestSegments);

            return String.join("/", fallbackParts);
        }

        return p;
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
        DirectCleanPathLayout0011Extension that = (DirectCleanPathLayout0011Extension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "DirectCleanPathLayout0011Extension{" +
                "config=" + config +
                '}';
    }
}
