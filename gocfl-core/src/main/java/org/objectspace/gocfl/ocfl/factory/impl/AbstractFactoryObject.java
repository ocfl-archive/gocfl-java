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
import org.objectspace.gocfl.ocfl.factory.FactoryObject;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.User;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.FixityV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.InventoryV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.ManifestV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.StateV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.UserV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.VersionV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v10.VersionsV10;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.FixityV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.InventoryV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.ManifestV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.StateV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.UserV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v11.VersionsV11;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.FixityV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.InventoryV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.ManifestV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.StateV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.UserV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.VersionV20;
import org.objectspace.gocfl.ocfl.inventory.impl.v20.VersionsV20;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.object.VersionFsMap;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectExtractor;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectInitializer;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectLoader;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectValidator;
import org.objectspace.gocfl.ocfl.object.impl.DefaultVersionFsMap;
import org.objectspace.gocfl.ocfl.object.impl.DefaultVersionWriter;
import org.objectspace.gocfl.ocfl.object.impl.v10.OcflObjectV10;
import org.objectspace.gocfl.ocfl.object.impl.v11.OcflObjectV11;
import org.objectspace.gocfl.ocfl.object.impl.v20.OcflObjectV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Abstract base class providing common implementation logic for {@link FactoryObject}.
 */
public abstract class AbstractFactoryObject implements FactoryObject {

    protected final OcflVersion version;
    protected final InventorySpec spec;
    protected ExtensionFactory extensionFactory;
    protected OcflLogger logger;
    protected Map<String, Object> config;

    /**
     * Constructs a new {@code AbstractFactoryObject} with the given specification version, extension factory, and logger.
     *
     * @param version OCFL version
     * @param spec inventory specification
     * @param extensionFactory extension factory (falls back to default if null)
     * @param logger OCFL logger (falls back to no-op logger if null)
     */
    public AbstractFactoryObject(OcflVersion version,
                                 InventorySpec spec,
                                 ExtensionFactory extensionFactory,
                                 OcflLogger logger) {
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.spec = spec != null ? spec : InventorySpec.fromVersion(version);
        this.extensionFactory = extensionFactory != null ? extensionFactory : ExtensionFactory.create();
        this.logger = logger != null ? logger : OcflLogger.nop();
        this.config = new LinkedHashMap<>();
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public InventorySpec getSpec() {
        return spec;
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
    public FactoryObject withConfig(Map<String, Object> config) {
        this.config = config != null ? new LinkedHashMap<>(config) : new LinkedHashMap<>();
        return this;
    }

    @Override
    public FactoryObject withConfig(String key, Object value) {
        if (key != null) {
            this.config.put(key, value);
        }
        return this;
    }

    @Override
    public FactoryObject withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger : OcflLogger.nop();
        return this;
    }

    @Override
    public FactoryObject withExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory != null ? extensionFactory : ExtensionFactory.create();
        return this;
    }

    @Override
    public OcflObject newObject() {
        OcflObject obj = switch (version) {
            case V1_0 -> new OcflObjectV10(this);
            case V1_1 -> new OcflObjectV11(this);
            case V2_0 -> new OcflObjectV20(this);
            default -> new OcflObjectV11(this);
        };
        return obj;
    }

    @Override
    public Loader newLoader() {
        return new DefaultObjectLoader()
                .withExtensionFactory(extensionFactory)
                .withLogger(logger);
    }

    @Override
    public Initializer newInitializer() {
        return new DefaultObjectInitializer()
                .withLogger(logger);
    }

    @Override
    public Validator newValidator() {
        return new DefaultObjectValidator()
                .withLogger(logger);
    }

    @Override
    public Extractor newExtractor() {
        return new DefaultObjectExtractor();
    }

    @Override
    public VersionWriter newVersionWriter() {
        return new DefaultVersionWriter()
                .withLogger(logger);
    }

    @Override
    public VersionFsMap newVersionFsMap() {
        return new DefaultVersionFsMap();
    }

    @Override
    public Inventory newInventory() {
        return switch (version) {
            case V1_0 -> new InventoryV10();
            case V1_1 -> new InventoryV11();
            case V2_0 -> new InventoryV20();
            default -> new InventoryV11();
        };
    }

    @Override
    public Inventory newInventory(String id, DigestAlgorithm digestAlgorithm) {
        return switch (version) {
            case V1_0 -> new InventoryV10(id, digestAlgorithm);
            case V1_1 -> new InventoryV11(id, digestAlgorithm);
            case V2_0 -> new InventoryV20(id, digestAlgorithm);
            default -> new InventoryV11(id, digestAlgorithm);
        };
    }

    @Override
    public Versions newVersions() {
        return switch (version) {
            case V1_0 -> new VersionsV10();
            case V1_1 -> new VersionsV11();
            case V2_0 -> new VersionsV20();
            default -> new VersionsV11();
        };
    }

    @Override
    public Version newVersion() {
        return switch (version) {
            case V1_0 -> new VersionV10();
            case V1_1 -> new VersionV11();
            case V2_0 -> new VersionV20();
            default -> new VersionV11();
        };
    }

    @Override
    public Version newVersion(VersionNumber versionNumber) {
        return switch (version) {
            case V1_0 -> new VersionV10(versionNumber);
            case V1_1 -> new VersionV11(versionNumber);
            case V2_0 -> new VersionV20(versionNumber);
            default -> new VersionV11(versionNumber);
        };
    }

    @Override
    public State newState() {
        return switch (version) {
            case V1_0 -> new StateV10();
            case V1_1 -> new StateV11();
            case V2_0 -> new StateV20();
            default -> new StateV11();
        };
    }

    @Override
    public User newUser(String name, String address) {
        return switch (version) {
            case V1_0 -> new UserV10(name, address);
            case V1_1 -> new UserV11(name, address);
            case V2_0 -> new UserV20(name, address);
            default -> new UserV11(name, address);
        };
    }

    @Override
    public Manifest newManifest() {
        return switch (version) {
            case V1_0 -> new ManifestV10();
            case V1_1 -> new ManifestV11();
            case V2_0 -> new ManifestV20();
            default -> new ManifestV11();
        };
    }

    @Override
    public Fixity newFixity() {
        return switch (version) {
            case V1_0 -> new FixityV10();
            case V1_1 -> new FixityV11();
            case V2_0 -> new FixityV20();
            default -> new FixityV11();
        };
    }
}
