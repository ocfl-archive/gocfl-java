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
package org.objectspace.gocfl.extensions.filesystem;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.extensions.DefaultConfigResources;
import org.objectspace.gocfl.extensions.ExtensionSpecLoader;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionContentChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionNewVersion;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Implementation of OCFL Community Extension {@code NNNN-filesystem}.
 * <p>
 * Preserves native filesystem attributes (creation, modification, access timestamps, permissions, symlinks)
 * and empty directory placeholders in OCFL objects.
 *
 * @author Juergen Enge
 */
public class FilesystemExtension implements Extension,
        DefaultConfigProvider,
        ExtensionObjectChange,
        ExtensionContentChange,
        ExtensionMetadata,
        ExtensionNewVersion {

    /**
     * Extension name identifier.
     */
    public static final String NAME = "NNNN-filesystem";

    /**
     * Markdown specification documentation.
     */
    public static final String SPECIFICATION_DOC = ExtensionSpecLoader.loadSpec("NNNN-filesystem.md");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private FilesystemConfig config;
    private OcflLogger logger;

    // Internal in-memory buffer of JSONL data per version head
    private final Map<String, List<FilesystemLine>> linesPerVersion = new LinkedHashMap<>();

    /**
     * Constructs a new {@link FilesystemExtension}.
     */
    public FilesystemExtension() {
        this(new FilesystemConfig());
    }

    /**
     * Constructs a new {@link FilesystemExtension} with the given configuration.
     *
     * @param config configuration
     */
    public FilesystemExtension(FilesystemConfig config) {
        this.config = config != null ? config : new FilesystemConfig();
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
            this.config = MAPPER.treeToValue(data, FilesystemConfig.class);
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
        return DefaultConfigResources.load("object/NNNN-filesystem/config.json");
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    /**
     * Records filesystem metadata for a given path.
     *
     * @param version   current version identifier (e.g. {@code "v1"})
     * @param logicalPath logical path inside the OCFL object
     * @param localFile   local file path on disk
     * @throws IOException if file attributes cannot be read
     */
    public void recordFileMeta(String version, String logicalPath, Path localFile) throws IOException {
        FilesystemMeta meta = new FilesystemMeta();
        meta.setStateVersion(version != null ? version : "v1");
        if (localFile != null && Files.exists(localFile)) {
            BasicFileAttributes attrs = Files.readAttributes(localFile, BasicFileAttributes.class);
            meta.setSize(attrs.size());
            meta.setMTime(attrs.lastModifiedTime().toInstant());
            meta.setCTime(attrs.creationTime().toInstant());
            meta.setATime(attrs.lastAccessTime().toInstant());
            if (Files.isSymbolicLink(localFile)) {
                meta.setSymlink(Files.readSymbolicLink(localFile).toString());
            }
        }
        linesPerVersion.computeIfAbsent(meta.getStateVersion(), k -> new ArrayList<>())
                .add(new FilesystemLine(logicalPath, meta));
    }

    @Override
    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> result = new HashMap<>();
        Map<String, FilesystemMeta> files = new HashMap<>();

        for (List<FilesystemLine> list : linesPerVersion.values()) {
            for (FilesystemLine line : list) {
                if (line.getPath() != null && line.getMeta() != null) {
                    files.put(line.getPath(), line.getMeta());
                }
            }
        }
        result.put("filesystem", files);
        return result;
    }

    @Override
    public boolean needNewVersion() {
        return false;
    }

    @Override
    public void doNewVersion() throws IOException {
        // No new version creation required by default
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FilesystemExtension that = (FilesystemExtension) o;
        return Objects.equals(config, that.config);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config);
    }

    @Override
    public String toString() {
        return "FilesystemExtension{" +
                "config=" + config +
                '}';
    }
}
