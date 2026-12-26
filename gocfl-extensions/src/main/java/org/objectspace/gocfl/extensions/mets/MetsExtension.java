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
package org.objectspace.gocfl.extensions.mets;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.Writer;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Implementation of OCFL Community Extension {@code NNNN-mets}.
 * <p>
 * Generates and encapsulates standard METS, EAD3, and PREMIS archival description records
 * corresponding to the versions and files within the OCFL object.
 *
 * @author Juergen Enge
 */
public class MetsExtension implements Extension, DefaultConfigProvider, ExtensionObjectChange, ExtensionMetadata {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-mets";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-mets.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private MetsConfig config;
    private OcflLogger logger;

    // Generated METS metadata map
    private final Map<String, Object> metsMetadata = new HashMap<>();

    /**
     * Constructs a new {@link MetsExtension}.
     */
    public MetsExtension() {
        this(new MetsConfig());
    }

    /**
     * Constructs a new {@link MetsExtension} with the given configuration.
     *
     * @param config configuration
     */
    public MetsExtension(MetsConfig config) {
        this.config = config != null ? config : new MetsConfig();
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
    public List<ExternalParam> getExternalParams() {
        return List.of(
                new ExternalParam(NAME, List.of("add", "update", "create"), "descriptive-metadata",
                        "reference to archived descriptive metadata (i.e. ead:metadata:ead.xml)", "")
        );
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data != null && !data.isNull()) {
            this.config = MAPPER.treeToValue(data, MetsConfig.class);
        }
    }

    @Override
    public void setParams(Map<String, String> params) {
        if (params != null) {
            String descParam = params.get("ext-" + NAME + "-descriptive-metadata");
            if (descParam == null || descParam.isBlank()) {
                descParam = params.get("descriptive-metadata");
            }
            if (descParam != null && !descParam.isBlank()) {
                config.setPrimaryDescriptiveMetadata(descParam.trim());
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
        return false;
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
        return DefaultConfigResources.load("object/NNNN-mets/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    /**
     * Generates a basic METS XML document representation for an inventory.
     *
     * @param inventory OCFL inventory
     * @return METS XML string
     */
    public String generateMetsXml(Inventory inventory) {
        if (inventory == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<mets:mets xmlns:mets=\"http://www.loc.gov/METS/\" ");
        sb.append("xmlns:xlink=\"http://www.w3.org/1999/xlink\" ");
        sb.append("OBJID=\"").append(escapeXml(inventory.getId())).append("\" ");
        sb.append("TYPE=\"OCFL_OBJECT\">\n");

        sb.append("  <mets:metsHdr CREATEDATE=\"").append(Instant.now()).append("\"/>\n");

        sb.append("  <mets:fileSec>\n");
        sb.append("    <mets:fileGrp USE=\"content\">\n");
        if (inventory.getManifest() != null && inventory.getManifest().getMap() != null) {
            int fileIdx = 1;
            for (Map.Entry<String, List<String>> entry : inventory.getManifest().getMap().entrySet()) {
                String checksum = entry.getKey();
                List<String> paths = entry.getValue();
                if (paths != null) {
                    for (String path : paths) {
                        sb.append("      <mets:file ID=\"FILE_").append(fileIdx++).append("\" ");
                        sb.append("CHECKSUM=\"").append(escapeXml(checksum)).append("\" ");
                        sb.append("CHECKSUMTYPE=\"").append(inventory.getDigestAlgorithm() != null ? inventory.getDigestAlgorithm().getAlgorithmName() : "SHA-512").append("\">\n");
                        sb.append("        <mets:FLocat LOCTYPE=\"URL\" xlink:href=\"").append(escapeXml(path)).append("\"/>\n");
                        sb.append("      </mets:file>\n");
                    }
                }
            }
        }
        sb.append("    </mets:fileGrp>\n");
        sb.append("  </mets:fileSec>\n");

        sb.append("  <mets:structMap TYPE=\"LOGICAL\">\n");
        sb.append("    <mets:div TYPE=\"object\" LABEL=\"").append(escapeXml(inventory.getId())).append("\">\n");
        if (inventory.getVersions() != null && inventory.getVersions().getJsonMap() != null) {
            for (Map.Entry<String, Version> entry : inventory.getVersions().getJsonMap().entrySet()) {
                sb.append("      <mets:div TYPE=\"version\" LABEL=\"").append(escapeXml(entry.getKey())).append("\"/>\n");
            }
        }
        sb.append("    </mets:div>\n");
        sb.append("  </mets:structMap>\n");

        sb.append("</mets:mets>\n");

        String xml = sb.toString();
        metsMetadata.put("metsXml", xml);
        return xml;
    }

    private static String escapeXml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        if (object instanceof Inventory inv && metsMetadata.isEmpty()) {
            generateMetsXml(inv);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("mets", metsMetadata);
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MetsExtension that = (MetsExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "MetsExtension{" +
                "config=" + config +
                '}';
    }
}
