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
package org.objectspace.gocfl.ocfl.extension.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.extensions.initial.InitialExtensionImpl;
import org.objectspace.gocfl.extensions.manager.GocflExtensionManager;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.InitialExtension;
import org.objectspace.gocfl.ocfl.extension.RegisteredExtension;
import org.objectspace.gocfl.ocfl.extension.config.InitialConfig;
import org.objectspace.gocfl.ocfl.extension.config.ManagerConfig;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Default implementation of {@link ExtensionFactory}.
 */
public class DefaultExtensionFactory implements ExtensionFactory {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static class ExtensionRegistration {
        final Supplier<Extension> builder;
        final ExtensionCreator creator;
        final String documentation;

        ExtensionRegistration(Supplier<Extension> builder, ExtensionCreator creator, String documentation) {
            this.builder = builder;
            this.creator = creator;
            this.documentation = documentation;
        }
    }

    private final Map<String, ExtensionRegistration> registeredExtensions = new ConcurrentHashMap<>();
    private final List<Extension> defaultStorageRoot = new ArrayList<>();
    private final List<Extension> defaultObject = new ArrayList<>();
    private final Map<String, String> extensionParams = new ConcurrentHashMap<>();
    private final List<ExternalParam> registeredExternalParams = new ArrayList<>();
    private boolean strictExtensionConfig;
    private OcflLogger logger;

    /**
     * Constructs a new default extension factory.
     */
    public DefaultExtensionFactory() {
        this(Map.of(), OcflLogger.nop());
    }

    /**
     * Constructs an extension factory configured with external parameters and logger.
     *
     * @param params external parameters map
     * @param logger OCFL logger
     */
    public DefaultExtensionFactory(Map<String, String> params, OcflLogger logger) {
        if (params != null) {
            this.extensionParams.putAll(params);
        }
        this.logger = logger != null ? logger.with("module", "DefaultExtensionFactory") : OcflLogger.nop();

        String strict = this.extensionParams.get(PARAM_STRICT_EXTENSION_CONFIG);
        if (strict == null) {
            strict = this.extensionParams.get(PARAM_VALIDATE_EXTENSION_CONFIG);
        }
        this.strictExtensionConfig = strict != null && Boolean.parseBoolean(strict);

        // Register built-in extensions
        registerBuiltInExtensions();
    }

    private void registerBuiltInExtensions() {
        registerExtension(InitialExtensionImpl.NAME, InitialExtensionImpl::new, InitialExtensionImpl.SPECIFICATION_DOC);
        registerExtension(GocflExtensionManager.NAME, GocflExtensionManager::new, GocflExtensionManager.SPECIFICATION_DOC);
    }

    @Override
    public ExtensionFactory withStrictExtensionConfig(boolean strict) {
        this.strictExtensionConfig = strict;
        return this;
    }

    @Override
    public boolean isStrictExtensionConfig() {
        return strictExtensionConfig;
    }

    @Override
    public void registerExtension(String name, Supplier<Extension> builder, String documentation) {
        Objects.requireNonNull(name, "extension name must not be null");
        Objects.requireNonNull(builder, "extension builder must not be null");

        List<ExternalParam> extParams = List.of();
        try {
            Extension ext = builder.get();
            if (ext != null) {
                extParams = ext.getExternalParams();
            }
        } catch (Exception ignored) {
        }
        registerExtension(name, builder, extParams, documentation);
    }

    @Override
    public void registerExtension(String name, Supplier<Extension> builder, List<ExternalParam> externalParams, String documentation) {
        Objects.requireNonNull(name, "extension name must not be null");
        Objects.requireNonNull(builder, "extension builder must not be null");

        ExtensionCreator creator = (data, extFS) -> {
            Extension ext = builder.get();
            if (ext == null) {
                throw new IOException("Builder returned null for extension " + name);
            }
            ext = ext.withLogger(logger);
            ext.setParams(effectiveParams());
            ext.load(data, extFS);
            return ext;
        };
        registeredExtensions.put(name, new ExtensionRegistration(builder, creator, documentation));
        registerExternalParams(externalParams);
    }

    @Override
    public void addCreator(String name, ExtensionCreator creator, List<ExternalParam> externalParams, String documentation) {
        Objects.requireNonNull(name, "extension name must not be null");
        Objects.requireNonNull(creator, "extension creator must not be null");
        registeredExtensions.put(name, new ExtensionRegistration(null, creator, documentation));
        registerExternalParams(externalParams);
    }

    private void registerExternalParams(List<ExternalParam> externalParams) {
        if (externalParams != null) {
            for (ExternalParam p : externalParams) {
                if (p != null) {
                    synchronized (registeredExternalParams) {
                        boolean exists = registeredExternalParams.stream()
                                .anyMatch(existing -> Objects.equals(existing.getParamName(), p.getParamName()));
                        if (!exists) {
                            registeredExternalParams.add(p);
                        }
                    }
                }
            }
        }
    }

    @Override
    public List<ExternalParam> getExternalParams() {
        synchronized (registeredExternalParams) {
            return Collections.unmodifiableList(new ArrayList<>(registeredExternalParams));
        }
    }

    @Override
    public List<ExternalParam> getExternalParams(String function) {
        if (function == null || function.isBlank()) {
            return getExternalParams();
        }
        synchronized (registeredExternalParams) {
            List<ExternalParam> result = new ArrayList<>();
            for (ExternalParam p : registeredExternalParams) {
                if (p.isApplicable(function)) {
                    result.add(p);
                }
            }
            return Collections.unmodifiableList(result);
        }
    }

    @Override
    public void addStorageRootDefaultExtension(Extension ext) {
        if (ext != null) {
            defaultStorageRoot.add(ext);
        }
    }

    @Override
    public void addObjectDefaultExtension(Extension ext) {
        if (ext != null) {
            defaultObject.add(ext);
        }
    }

    @Override
    public ExtensionManager createStorageRootExtensionManager() throws IOException {
        InitialExtension initial = createDefaultInitial();
        ExtensionManager manager = createDefaultManager(initial.getExtension());
        for (Extension ext : defaultStorageRoot) {
            manager.add(ext);
        }
        manager.finalizeManager();
        manager.setInitial(initial);
        return manager;
    }

    @Override
    public ExtensionManager createObjectExtensionManager() throws IOException {
        InitialExtension initial = createDefaultInitial();
        ExtensionManager manager = createDefaultManager(initial.getExtension());
        for (Extension ext : defaultObject) {
            manager.add(ext);
        }
        manager.finalizeManager();
        manager.setInitial(initial);
        return manager;
    }

    private Map<String, String> effectiveParams() {
        Map<String, String> params = new HashMap<>(extensionParams);
        params.put(PARAM_STRICT_EXTENSION_CONFIG, String.valueOf(strictExtensionConfig));
        return params;
    }

    @Override
    public Extension loadExtensionFile(ReadOnlyFileSystem fsys) throws IOException {
        if (fsys == null || !FileSystemUtils.exists(fsys, "config.json")) {
            throw new IOException("config.json not found in extension directory");
        }
        String content = FileSystemUtils.readString(fsys, "config.json");
        return loadExtensionData(content, fsys);
    }

    @Override
    public Extension loadExtensionData(String jsonString, ReadOnlyFileSystem extFS) throws IOException {
        if (jsonString == null || jsonString.trim().isEmpty()) {
            throw new IOException("Empty extension configuration data");
        }
        JsonNode root = MAPPER.readTree(jsonString);
        return loadExtensionData(root, extFS);
    }

    @Override
    public Extension loadExtensionData(JsonNode data, ReadOnlyFileSystem extFS) throws IOException {
        if (data == null || data.isNull()) {
            throw new IOException("Missing extension configuration JSON node");
        }

        JsonNode nameNode = data.get("extensionName");
        if (nameNode == null || !nameNode.isTextual()) {
            ErrorCode code = (logger != null && logger.getVersion() == OcflVersion.V1_0) ? ErrorCode.E068 : ErrorCode.E000;
            if (strictExtensionConfig) {
                logger.validationError(code, "Missing or invalid required property 'extensionName' in extension configuration");
            }
            throw new IOException("Missing or invalid required property 'extensionName' in extension configuration");
        }
        String name = nameNode.asText();

        ExtensionRegistration reg = registeredExtensions.get(name);
        if (reg == null || reg.creator == null) {
            if (strictExtensionConfig) {
                logger.validationError(ErrorCode.E000, "Unknown extension '%s'", name);
            }
            throw new IOException("Unknown or unregistered extension: '" + name + "'");
        }

        Extension ext = reg.creator.create(data, extFS);
        if (ext == null) {
            throw new IOException("Creator returned null for extension " + name);
        }
        if (!name.equals(ext.getName()) && !registeredExtensions.containsKey(name)) {
            throw new IOException("Configured extensionName '" + name + "' does not match extension's getName() '" + ext.getName() + "'");
        }

        ext.setParams(effectiveParams());
        return ext;
    }

    @Override
    public ExtensionManager loadExtensionManager(ReadOnlyFileSystem fsys) throws IOException {
        List<Extension> extensions = new ArrayList<>();

        if (fsys != null && FileSystemUtils.exists(fsys, "")) {
            extensions = loadExtensionsFromDirectory(fsys);
        }

        // 1. Extract or create initial extension
        InitialExtension initial = extractInitial(extensions);
        if (initial == null) {
            initial = createDefaultInitial();
        }

        // 2. Extract or create manager extension
        String targetManagerName = initial.getExtension();
        ExtensionManager manager = extractManager(targetManagerName, extensions);
        if (manager == null) {
            manager = createDefaultManager(targetManagerName);
        }

        // 3. Add all remaining extensions to manager
        for (Extension ext : extensions) {
            if (ext != initial && ext != manager) {
                manager.add(ext);
            }
        }

        // 4. Finalize and link initial
        manager.finalizeManager();
        manager.setInitial(initial);

        return manager;
    }

    private List<Extension> loadExtensionsFromDirectory(ReadOnlyFileSystem fsys) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(fsys, "");
        List<Extension> result = new ArrayList<>();

        for (String entryName : entries) {
            if (!FileSystemUtils.isDirectory(fsys, entryName)) {
                logger.validationError(ErrorCode.E067, "Extension file '%s' is not a directory", entryName);
                continue;
            }

            ReadOnlyFileSystem sub = FileSystemUtils.subRead(fsys, entryName);
            if (!FileSystemUtils.exists(sub, "config.json")) {
                continue;
            }

            Extension ext;
            try {
                String content = FileSystemUtils.readString(sub, "config.json");
                JsonNode root = MAPPER.readTree(content);
                if (root.isObject() && (!root.has("extensionName") || root.get("extensionName").isNull())) {
                    ErrorCode code = (logger != null && logger.getVersion() == OcflVersion.V1_0) ? ErrorCode.E068 : ErrorCode.E000;
                    logger.validationError(code, "Extension config in '%s' is missing required property 'extensionName'", entryName);
                    if (strictExtensionConfig) {
                        throw new IOException("Missing required property 'extensionName' in extension configuration: " + entryName);
                    }
                    ((ObjectNode) root).put("extensionName", entryName);
                }
                ext = loadExtensionData(root, sub);
            } catch (IOException e) {
                if (strictExtensionConfig) {
                    throw e;
                }
                logger.validationError(ErrorCode.W013, "Could not load extension '%s': %s", entryName, e.getMessage());
                continue;
            }

            if (!ext.isRegistered()) {
                logger.validationError(ErrorCode.W013, "Extension %s is not registered", ext.getName());
            }
            if (!entryName.equals(ext.getName()) && !InitialConfig.INITIAL_EXTENSION_NAME.equals(entryName)) {
                logger.validationError(ErrorCode.W013, "Extension %s has a different name than its directory '%s'", ext.getName(), entryName);
            }

            if (InitialConfig.INITIAL_EXTENSION_NAME.equals(entryName) && !InitialConfig.INITIAL_EXTENSION_NAME.equals(ext.getName())) {
                InitialExtension initialOverride = new InitialExtensionImpl(new InitialConfig(ext.getName()));
                result.add(initialOverride);
            }

            result.add(ext);
        }

        return result;
    }

    private InitialExtension extractInitial(List<Extension> extensions) {
        for (Extension ext : extensions) {
            if (ext instanceof InitialExtension init) {
                return init;
            }
            if (InitialConfig.INITIAL_EXTENSION_NAME.equals(ext.getName()) && ext instanceof InitialExtension init) {
                return init;
            }
        }
        return null;
    }

    private InitialExtension createDefaultInitial() {
        return new InitialExtensionImpl(new InitialConfig(ManagerConfig.GOCFL_EXTENSION_MANAGER_NAME));
    }

    private ExtensionManager extractManager(String targetManagerName, List<Extension> extensions) {
        for (Extension ext : extensions) {
            if (ext.getName().equals(targetManagerName) && ext instanceof ExtensionManager mgr) {
                return mgr;
            }
        }
        return null;
    }

    private ExtensionManager createDefaultManager(String targetManagerName) {
        if (ManagerConfig.GOCFL_EXTENSION_MANAGER_NAME.equals(targetManagerName) || targetManagerName == null) {
            return new GocflExtensionManager();
        }
        ExtensionRegistration reg = registeredExtensions.get(targetManagerName);
        if (reg != null) {
            try {
                Extension ext = reg.creator.create(MAPPER.createObjectNode().put("extensionName", targetManagerName), null);
                if (ext instanceof ExtensionManager mgr) {
                    return mgr;
                }
            } catch (Exception ignored) {
            }
        }
        return new GocflExtensionManager();
    }

    @Override
    public Map<String, String> getExtensionDocs() {
        Map<String, String> docs = new HashMap<>();
        for (Map.Entry<String, ExtensionRegistration> entry : registeredExtensions.entrySet()) {
            if (entry.getValue().documentation != null) {
                docs.put(entry.getKey(), entry.getValue().documentation);
            }
        }
        return Collections.unmodifiableMap(docs);
    }

    @Override
    public List<RegisteredExtension> getRegisteredExtensions(OcflLogger logger) {
        TreeMap<String, ExtensionRegistration> sorted = new TreeMap<>(registeredExtensions);
        List<RegisteredExtension> result = new ArrayList<>();
        OcflLogger targetLogger = logger != null ? logger : this.logger;
        for (Map.Entry<String, ExtensionRegistration> entry : sorted.entrySet()) {
            ExtensionRegistration reg = entry.getValue();
            if (reg.builder == null) {
                continue;
            }
            try {
                Extension ext = reg.builder.get();
                if (ext == null) {
                    continue;
                }
                if (targetLogger != null) {
                    ext = ext.withLogger(targetLogger);
                }
                result.add(new RegisteredExtension(entry.getKey(), ext));
            } catch (Exception e) {
                if (targetLogger != null) {
                    targetLogger.warn("Failed to instantiate registered extension '%s': %s", entry.getKey(), e.getMessage());
                }
            }
        }
        return Collections.unmodifiableList(result);
    }
}
