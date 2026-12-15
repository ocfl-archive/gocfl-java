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
package org.objectspace.gocfl.ocfl.factory.impl;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.storageroot.impl.DefaultStorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.impl.DefaultStorageRootLoader;
import org.objectspace.gocfl.ocfl.storageroot.impl.v10.StorageRootV10;
import org.objectspace.gocfl.ocfl.storageroot.impl.v11.StorageRootV11;
import org.objectspace.gocfl.ocfl.storageroot.impl.v20.StorageRootV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Abstract base class providing common implementation logic for {@link FactoryStorageRoot}.
 */
public abstract class AbstractFactoryStorageRoot implements FactoryStorageRoot {

    protected final OcflVersion version;
    protected ExtensionFactory extensionFactory;
    protected OcflLogger logger;
    protected Map<String, Object> config;

    /**
     * Constructs a new {@code AbstractFactoryStorageRoot} with the given specification version, extension factory, and logger.
     *
     * @param version OCFL version
     * @param extensionFactory extension factory (falls back to default if null)
     * @param logger OCFL logger (falls back to no-op logger if null)
     */
    public AbstractFactoryStorageRoot(OcflVersion version,
                                      ExtensionFactory extensionFactory,
                                      OcflLogger logger) {
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.extensionFactory = extensionFactory != null ? extensionFactory : ExtensionFactory.create();
        this.logger = logger != null ? logger : OcflLogger.nop();
        this.config = new LinkedHashMap<>();
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public ExtensionFactory getExtensionFactory() {
        return extensionFactory;
    }

    @Override
    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public Map<String, Object> getConfig() {
        return Collections.unmodifiableMap(config);
    }

    @Override
    public FactoryStorageRoot withConfig(Map<String, Object> config) {
        this.config = config != null ? new LinkedHashMap<>(config) : new LinkedHashMap<>();
        return this;
    }

    @Override
    public FactoryStorageRoot withConfig(String key, Object value) {
        if (key != null) {
            this.config.put(key, value);
        }
        return this;
    }

    @Override
    public FactoryStorageRoot withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger : OcflLogger.nop();
        return this;
    }

    @Override
    public FactoryStorageRoot withExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory != null ? extensionFactory : ExtensionFactory.create();
        return this;
    }

    @Override
    public StorageRoot newStorageRoot() {
        return switch (version) {
            case V1_0 -> new StorageRootV10(this);
            case V1_1 -> new StorageRootV11(this);
            case V2_0 -> new StorageRootV20(this);
            default -> new StorageRootV11(this);
        };
    }

    @Override
    public StorageRootLoader newStorageRootLoader() {
        return new DefaultStorageRootLoader()
                .withExtensionFactory(extensionFactory)
                .withLogger(logger);
    }

    @Override
    public StorageRootInitializer newStorageRootInitializer() {
        return new DefaultStorageRootInitializer();
    }
}
