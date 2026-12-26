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
package org.objectspace.gocfl.extensions.manager;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.InitialExtension;
import org.objectspace.gocfl.ocfl.extension.config.ManagerConfig;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionArea;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionContentChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionFixityDigest;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionMetadata;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionNewVersion;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectChange;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectContentPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectExtractPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionObjectStatePath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStorageRootPath;
import org.objectspace.gocfl.ocfl.extension.hook.ExtensionStream;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Implementation of the OCFL {@code NNNN-gocfl-extension-manager} extension (analogous to {@code pkg/extensions/ext_NNNN_gocfl_extension_manager} in gocfl).
 * <p>
 * Manages sorted execution and sorted exclusion of active extensions across hook groups.
 */
public class GocflExtensionManager implements ExtensionManager, DefaultConfigProvider {

    /**
     * Unique name of the extension manager.
     */
    public static final String NAME = ManagerConfig.GOCFL_EXTENSION_MANAGER_NAME;

    /**
     * Short description of the extension manager.
     */
    public static final String DESCRIPTION = "initial extension for sorted exclusion and sorted execution";

    /**
     * Embedded markdown documentation for the extension.
     */
    public static final String SPECIFICATION_DOC;

    static {
        String doc = "";
        try {
            InputStream in = GocflExtensionManager.class.getResourceAsStream("/org/objectspace/gocfl/extensions/manager/NNNN-gocfl-extension-manager.md");
            if (in == null) {
                in = GocflExtensionManager.class.getResourceAsStream("/org/objectspace/gocfl/ocfl/extension/NNNN-gocfl-extension-manager.md");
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

    private ManagerConfig config;
    private final List<Extension> extensions = new ArrayList<>();
    private InitialExtension initial;
    private OcflLogger logger = OcflLogger.nop();
    private boolean strictExtensionConfig;

    // Categorized hook lists
    private List<ExtensionStorageRootPath> storageRootPath = new ArrayList<>();
    private List<ExtensionObjectContentPath> objectContentPath = new ArrayList<>();
    private List<ExtensionObjectStatePath> objectStatePath = new ArrayList<>();
    private List<ExtensionObjectExtractPath> objectExtractPath = new ArrayList<>();
    private List<ExtensionContentChange> contentChange = new ArrayList<>();
    private List<ExtensionObjectChange> objectChange = new ArrayList<>();
    private List<ExtensionFixityDigest> fixityDigest = new ArrayList<>();
    private List<ExtensionMetadata> metadata = new ArrayList<>();
    private List<ExtensionArea> area = new ArrayList<>();
    private List<ExtensionStream> stream = new ArrayList<>();
    private List<ExtensionNewVersion> newVersion = new ArrayList<>();

    public GocflExtensionManager() {
        this(new ManagerConfig());
    }

    public GocflExtensionManager(ManagerConfig config) {
        this.config = config != null ? config : new ManagerConfig();
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public ManagerConfig getConfig() {
        return config;
    }

    @Override
    public List<Extension> getExtensions() {
        return Collections.unmodifiableList(extensions);
    }

    @Override
    public void setInitial(InitialExtension initial) {
        this.initial = initial;
    }

    @Override
    public InitialExtension getInitial() {
        return initial;
    }

    @Override
    public void add(Extension ext) {
        Objects.requireNonNull(ext, "extension must not be null");
        if (NAME.equals(ext.getName())) {
            throw new IllegalArgumentException("Cannot add extension manager '" + NAME + "' to itself");
        }
        extensions.add(ext);

        if (ext instanceof ExtensionStorageRootPath srp) {
            storageRootPath.add(srp);
        }
        if (ext instanceof ExtensionObjectContentPath ocp) {
            objectContentPath.add(ocp);
        }
        if (ext instanceof ExtensionObjectStatePath osp) {
            objectStatePath.add(osp);
        }
        if (ext instanceof ExtensionObjectExtractPath oep) {
            objectExtractPath.add(oep);
        }
        if (ext instanceof ExtensionContentChange cc) {
            contentChange.add(cc);
        }
        if (ext instanceof ExtensionObjectChange oc) {
            objectChange.add(oc);
        }
        if (ext instanceof ExtensionFixityDigest fd) {
            fixityDigest.add(fd);
        }
        if (ext instanceof ExtensionMetadata md) {
            metadata.add(md);
        }
        if (ext instanceof ExtensionArea ar) {
            area.add(ar);
        }
        if (ext instanceof ExtensionStream st) {
            stream.add(st);
        }
        if (ext instanceof ExtensionNewVersion nv) {
            newVersion.add(nv);
        }
    }

    @Override
    public Object getConfigName(String extensionName) {
        for (Extension ext : extensions) {
            if (ext.getName().equals(extensionName)) {
                return ext.getConfig();
            }
        }
        throw new IllegalArgumentException("Extension '" + extensionName + "' is not active");
    }

    @Override
    public void finalizeManager() {
        storageRootPath = organize(storageRootPath, ExtensionStorageRootPath.HOOK_NAME);
        objectContentPath = organize(objectContentPath, ExtensionObjectContentPath.HOOK_NAME);
        objectStatePath = organize(objectStatePath, ExtensionObjectStatePath.HOOK_NAME);
        objectExtractPath = organize(objectExtractPath, ExtensionObjectExtractPath.HOOK_NAME);
        contentChange = organize(contentChange, ExtensionContentChange.HOOK_NAME);
        objectChange = organize(objectChange, ExtensionObjectChange.HOOK_NAME);
        fixityDigest = organize(fixityDigest, ExtensionFixityDigest.HOOK_NAME);
        metadata = organize(metadata, ExtensionMetadata.HOOK_NAME);
        area = organize(area, ExtensionArea.HOOK_NAME);
        stream = organize(stream, ExtensionStream.HOOK_NAME);
        newVersion = organize(newVersion, ExtensionNewVersion.HOOK_NAME);
    }

    private <E extends Extension> List<E> organize(List<E> list, String hookName) {
        if (list == null || list.isEmpty()) {
            return list != null ? list : new ArrayList<>();
        }
        List<E> result = new ArrayList<>(list);

        // 1. Exclusion
        if (config.getExclusion() != null && config.getExclusion().containsKey(hookName)) {
            for (List<String> exclusionGroup : config.getExclusion().get(hookName)) {
                result = excludeExtensions(result, exclusionGroup);
            }
        }

        // 2. Sorting
        if (config.getSort() != null && config.getSort().containsKey(hookName)) {
            result = sortExtensions(result, config.getSort().get(hookName));
        }

        return result;
    }

    private <E extends Extension> List<E> excludeExtensions(List<E> list, List<String> exclusionOrder) {
        if (list == null || list.isEmpty() || exclusionOrder == null || exclusionOrder.isEmpty()) {
            return list;
        }
        // First sort according to exclusion priority
        List<E> sorted = sortExtensions(new ArrayList<>(list), exclusionOrder);

        // Keep only the first matching extension, remove all subsequent matches in this exclusion group
        boolean keptFirst = false;
        List<E> result = new ArrayList<>();
        for (E entry : sorted) {
            if (exclusionOrder.contains(entry.getName())) {
                if (!keptFirst) {
                    keptFirst = true;
                    result.add(entry);
                }
            } else {
                result.add(entry);
            }
        }
        return result;
    }

    private <E extends Extension> List<E> sortExtensions(List<E> list, List<String> sortOrder) {
        if (list == null || list.isEmpty() || sortOrder == null || sortOrder.isEmpty()) {
            return list;
        }
        List<E> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparingInt(a -> {
            int idx = sortOrder.indexOf(a.getName());
            return idx >= 0 ? idx : Integer.MAX_VALUE;
        }));
        return sorted;
    }

    @Override
    public void storeRootLayout(WritableFileSystem fsys) throws IOException {
        if (fsys == null) {
            return;
        }
        for (ExtensionStorageRootPath srp : storageRootPath) {
            srp.writeLayout(fsys);
        }
    }

    @Override
    public void writeLayout(WritableFileSystem fsys) throws IOException {
        if (fsys == null || storageRootPath.isEmpty()) {
            return;
        }
        if (storageRootPath.size() == 1) {
            storageRootPath.get(0).writeLayout(fsys);
            return;
        }

        try (Writer writer = FileSystemUtils.createWriter(fsys, "ocfl_layout.json")) {
            Map<String, String> layoutDoc = new LinkedHashMap<>();
            layoutDoc.put("extension", NAME);
            layoutDoc.put("description", DESCRIPTION);
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(writer, layoutDoc);
        }
    }

    @Override
    public void writeConfig(WritableFileSystem fsys) throws IOException {
        if (fsys == null || extensions.isEmpty()) {
            return;
        }

        // Write config for each managed extension
        for (Extension ext : extensions) {
            WritableFileSystem sub = FileSystemUtils.subWrite(fsys, ext.getName());
            ext.writeConfig(sub);
        }

        // Write initial config
        if (initial != null) {
            WritableFileSystem initSub = FileSystemUtils.subWrite(fsys, initial.getName());
            initial.writeConfig(initSub);
        }

        // Write manager config
        WritableFileSystem managerSub = FileSystemUtils.subWrite(fsys, getName());
        try (Writer writer = FileSystemUtils.createWriter(managerSub, "config.json")) {
            MAPPER.writerWithDefaultPrettyPrinter().writeValue(writer, config);
        }
    }

    @Override
    public void load(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data == null || data.isNull()) {
            return;
        }
        this.config = MAPPER.treeToValue(data, ManagerConfig.class);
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

        for (Extension ext : extensions) {
            ext.setParams(params);
        }
    }

    @Override
    public boolean isRegistered() {
        return true;
    }

    @Override
    public void terminate() throws IOException {
        List<Exception> errors = new ArrayList<>();
        for (Extension ext : extensions) {
            try {
                ext.terminate();
            } catch (Exception e) {
                errors.add(e);
            }
        }
        if (!errors.isEmpty()) {
            throw new IOException("Failed to terminate one or more extensions: " + errors);
        }
    }

    @Override
    public Extension withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger.with("extension", NAME) : OcflLogger.nop();
        return this;
    }

    @Override
    public Map<String, byte[]> getDefaultConfigs() throws IOException {
        Map<String, byte[]> configs = new LinkedHashMap<>();
        String base = "/org/objectspace/gocfl/extensions/manager/defaults/";
        for (String rel : new String[]{
                "object/NNNN-gocfl-extension-manager/config.json",
                "storageroot/NNNN-gocfl-extension-manager/config.json"
        }) {
            try (InputStream in = GocflExtensionManager.class.getResourceAsStream(base + rel)) {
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

    // =========================================================================
    // Delegating Hook Helper Methods
    // =========================================================================

    @Override
    public String buildStorageRootPath(Object storageRoot, String objectId) throws IOException {
        String currentPath = objectId;
        for (ExtensionStorageRootPath srp : storageRootPath) {
            String p = srp.buildStorageRootPath(storageRoot, currentPath);
            if (p != null && !p.isEmpty()) {
                currentPath = p;
            }
        }
        return currentPath;
    }

    public String buildObjectManifestPath(String originalPath, String area) throws IOException {
        String current = originalPath;
        for (ExtensionObjectContentPath ocp : objectContentPath) {
            String p = ocp.buildObjectManifestPath(current, area);
            if (p != null && !p.isEmpty()) {
                current = p;
            }
        }
        return current;
    }

    @Override
    public String buildObjectContentPath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        String manifestSubPath = buildObjectManifestPath(path, area);
        String v = version != null ? version.toString() : "v1";
        return v + "/content/" + manifestSubPath;
    }

    public String buildObjectStatePath(String originalPath, String area) throws IOException {
        String current = originalPath;
        for (ExtensionObjectStatePath osp : objectStatePath) {
            String p = osp.buildObjectStatePath(current, area);
            if (p != null && !p.isEmpty()) {
                current = p;
            }
        }
        return current;
    }

    @Override
    public String buildObjectStatePath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        return buildObjectStatePath(path, area);
    }

    public String buildObjectExtractPath(String originalPath, String area) throws IOException {
        String current = originalPath;
        for (ExtensionObjectExtractPath oep : objectExtractPath) {
            String p = oep.buildObjectExtractPath(current, area);
            if (p != null && !p.isEmpty()) {
                current = p;
            }
        }
        return current;
    }

    @Override
    public String buildObjectExtractPath(Object ocflObject, org.objectspace.gocfl.ocfl.inventory.VersionNumber version, String path, String area) throws IOException {
        return buildObjectExtractPath(path, area);
    }

    @Override
    public void newVersion(org.objectspace.gocfl.ocfl.inventory.VersionNumber version) throws IOException {
        for (ExtensionNewVersion nv : newVersion) {
            if (nv.needNewVersion()) {
                nv.doNewVersion();
            }
        }
    }

    @Override
    public void addFileBefore(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.addFileBefore(path, area);
        }
    }

    @Override
    public void addFileAfter(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.addFileAfter(path, area);
        }
    }

    @Override
    public void updateFileBefore(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.updateFileBefore(path, area);
        }
    }

    @Override
    public void updateFileAfter(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.updateFileAfter(path, area);
        }
    }

    @Override
    public void deleteFileBefore(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.deleteFileBefore(path, area);
        }
    }

    @Override
    public void deleteFileAfter(String path, String area) throws IOException {
        for (ExtensionContentChange cc : contentChange) {
            cc.deleteFileAfter(path, area);
        }
    }

    @Override
    public void updateObjectBefore() throws IOException {
        updateObjectBefore(null);
    }

    @Override
    public void updateObjectBefore(Object versionWriter) throws IOException {
        for (ExtensionObjectChange oc : objectChange) {
            oc.updateObjectBefore(versionWriter);
        }
    }

    @Override
    public void updateObjectAfter() throws IOException {
        updateObjectAfter(null);
    }

    @Override
    public void updateObjectAfter(Object versionWriter) throws IOException {
        for (ExtensionObjectChange oc : objectChange) {
            oc.updateObjectAfter(versionWriter);
        }
    }

    @Override
    public List<DigestAlgorithm> getFixityDigests() {
        Set<DigestAlgorithm> set = new HashSet<>();
        for (ExtensionFixityDigest fd : fixityDigest) {
            List<DigestAlgorithm> list = fd.getFixityDigests();
            if (list != null) {
                set.addAll(list);
            }
        }
        return new ArrayList<>(set);
    }

    public Map<String, Object> getMetadata(ReadOnlyFileSystem fsys, Object object) throws IOException {
        Map<String, Object> combined = new HashMap<>();
        for (ExtensionMetadata md : metadata) {
            Map<String, Object> data = md.getMetadata(fsys, object);
            if (data != null) {
                combined.putAll(data);
            }
        }
        return combined;
    }

    public List<ExtensionStorageRootPath> getStorageRootPathExtensions() {
        return Collections.unmodifiableList(storageRootPath);
    }

    public List<ExtensionObjectContentPath> getObjectContentPathExtensions() {
        return Collections.unmodifiableList(objectContentPath);
    }

    public List<ExtensionObjectStatePath> getObjectStatePathExtensions() {
        return Collections.unmodifiableList(objectStatePath);
    }

    public List<ExtensionObjectExtractPath> getObjectExtractPathExtensions() {
        return Collections.unmodifiableList(objectExtractPath);
    }

    public List<ExtensionContentChange> getContentChangeExtensions() {
        return Collections.unmodifiableList(contentChange);
    }

    public List<ExtensionObjectChange> getObjectChangeExtensions() {
        return Collections.unmodifiableList(objectChange);
    }

    public List<ExtensionFixityDigest> getFixityDigestExtensions() {
        return Collections.unmodifiableList(fixityDigest);
    }

    public List<ExtensionMetadata> getMetadataExtensions() {
        return Collections.unmodifiableList(metadata);
    }

    public List<ExtensionArea> getAreaExtensions() {
        return Collections.unmodifiableList(area);
    }

    public List<ExtensionStream> getStreamExtensions() {
        return Collections.unmodifiableList(stream);
    }

    public List<ExtensionNewVersion> getNewVersionExtensions() {
        return Collections.unmodifiableList(newVersion);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GocflExtensionManager that = (GocflExtensionManager) o;
        return Objects.equals(config, that.config) &&
                Objects.equals(extensions, that.extensions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config, extensions);
    }

    @Override
    public String toString() {
        return "GocflExtensionManager{" +
                "config=" + config +
                ", extensions=" + extensions.size() +
                '}';
    }
}
