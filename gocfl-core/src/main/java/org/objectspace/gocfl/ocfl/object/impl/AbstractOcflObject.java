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
package org.objectspace.gocfl.ocfl.object.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Fixity;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.Manifest;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.ObjectFactory;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.StatInfo;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.io.Writer;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Abstract base class for OCFL objects providing common lifecycle management,
 * inventory binding, statistics formatting, and factory component orchestration.
 */
public abstract class AbstractOcflObject implements OcflObject {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    protected ReadOnlyFileSystem readFS;
    protected WritableFileSystem writeFS;
    protected Inventory inventory;
    protected ExtensionFactory extensionFactory;
    protected ExtensionManager extensionManager;
    protected OcflLogger logger;
    protected OcflVersion version;
    protected OcflVersion targetVersion;
    protected ObjectFactory factory;

    /**
     * Constructs an AbstractOcflObject with the specified version and factory.
     *
     * @param version OCFL version
     * @param factory object factory
     */
    protected AbstractOcflObject(OcflVersion version, ObjectFactory factory) {
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.factory = factory != null ? factory : ObjectFactory.forVersion(version);
        this.logger = OcflLogger.nop().withVersion(version);
        if (factory instanceof org.objectspace.gocfl.ocfl.factory.FactoryObject fo) {
            this.extensionFactory = fo.getExtensionFactory();
            this.logger = fo.getLogger();
            if (this.extensionFactory != null) {
                try {
                    this.extensionManager = this.extensionFactory.createObjectExtensionManager();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public AbstractOcflObject withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger : OcflLogger.nop().withVersion(version);
        return this;
    }

    public OcflLogger getLogger() {
        return logger;
    }

    @Override
    public org.objectspace.gocfl.ocfl.validation.ValidationStatus getValidationStatus() {
        return logger != null ? logger.getValidationStatus() : new org.objectspace.gocfl.ocfl.validation.ValidationStatus();
    }

    public AbstractOcflObject withExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory;
        return this;
    }

    public ExtensionFactory getExtensionFactory() {
        return extensionFactory;
    }

    @Override
    public Extractor getExtractor() {
        return factory.newExtractor().withObject(this);
    }

    @Override
    public Initializer getInitializer() {
        return factory.newInitializer().withObject(this);
    }

    @Override
    public Loader getLoader() {
        Loader loader = factory.newLoader().withObject(this);
        if (extensionFactory != null) {
            loader.setExtensionFactory(extensionFactory);
        }
        return loader;
    }

    @Override
    public Validator getValidator() {
        return factory.newValidator().withObject(this);
    }

    @Override
    public VersionWriter startUpdate(String message, String userName, String userAddress, boolean echo) throws IOException {
        logger.debug("startUpdate: '%s' by '%s' <%s>", message, userName, userAddress);
        VersionWriter vw = factory.newVersionWriter().withObject(this).withEcho(echo);
        vw.init(message, userName, userAddress);
        return vw;
    }

    @Override
    public OcflObject withInventory(Inventory inventory) {
        this.inventory = inventory;
        return this;
    }

    @Override
    public Inventory getInventory() {
        if (inventory == null) {
            this.inventory = Inventory.create("", version, DigestAlgorithm.SHA512);
        }
        return inventory;
    }

    @Override
    public OcflObject withExtensionManager(ExtensionManager manager) {
        this.extensionManager = manager;
        return this;
    }

    @Override
    public ExtensionManager getExtensionManager() {
        return extensionManager;
    }

    @Override
    public OcflObject withReadFS(ReadOnlyFileSystem fsys) {
        this.readFS = fsys;
        return this;
    }

    @Override
    public ReadOnlyFileSystem getReadFS() {
        if (readFS != null) {
            return readFS;
        }
        if (writeFS != null) {
            return writeFS;
        }
        throw new IllegalStateException("Read virtual filesystem is not configured on OcflObject");
    }

    @Override
    public OcflObject withWriteFS(WritableFileSystem fsys) {
        this.writeFS = fsys;
        if (this.readFS == null) {
            this.readFS = fsys;
        }
        return this;
    }

    @Override
    public WritableFileSystem getWriteFS() {
        if (writeFS == null) {
            throw new IllegalStateException("Write virtual filesystem is not configured on OcflObject");
        }
        return writeFS;
    }

    @Override
    public String getId() {
        return inventory != null ? inventory.getId() : "";
    }

    @Override
    public DigestAlgorithm getDigestAlgorithm() {
        return inventory != null ? inventory.getDigestAlgorithm() : DigestAlgorithm.SHA512;
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public OcflVersion getTargetVersion() {
        return targetVersion;
    }

    @Override
    public OcflObject withTargetVersion(OcflVersion targetVersion) {
        this.targetVersion = targetVersion;
        return this;
    }

    @Override
    public boolean isModified() {
        return inventory != null && inventory.isModified();
    }

    @Override
    public void stat(Writer writer, List<StatInfo> statInfo) throws IOException {
        if (statInfo == null) {
            statInfo = Collections.emptyList();
        }
        Inventory inv = getInventory();
        String id = inv.getId();
        writer.write(String.format("[%s] DigestAlgorithm: %s\n", id, inv.getDigestAlgorithm()));
        writer.write(String.format("[%s] Head: %s\n", id, inv.getHead()));

        Fixity fixity = inv.getFixity();
        Set<DigestAlgorithm> fixAlgs = fixity != null ? fixity.getAlgorithms() : Collections.emptySet();
        writer.write(String.format("[%s] Fixity: %s\n", id, fixAlgs));

        Manifest manifest = inv.getManifest();
        int totalManifestFiles = 0;
        int uniqueFiles = 0;
        if (manifest != null) {
            for (List<String> files : manifest.getMap().values()) {
                totalManifestFiles += files.size();
                uniqueFiles++;
            }
        }
        writer.write(String.format("[%s] Manifest: %d files (%d unique files)\n", id, totalManifestFiles, uniqueFiles));

        if (statInfo.isEmpty() || statInfo.contains(StatInfo.OBJECT_VERSIONS)) {
            Versions versions = inv.getVersions();
            if (versions != null) {
                for (Map.Entry<VersionNumber, Version> entry : versions.getMap().entrySet()) {
                    VersionNumber vNum = entry.getKey();
                    Version ver = entry.getValue();
                    writer.write(String.format("[%s] Version %s\n", id, vNum));
                    if (ver.getUser() != null) {
                        writer.write(String.format("[%s]     User: %s (%s)\n", id, ver.getUser().getName(), ver.getUser().getAddress()));
                    }
                    if (ver.getCreated() != null) {
                        writer.write(String.format("[%s]     Created: %s\n", id, ver.getCreated()));
                    }
                    if (ver.getMessage() != null) {
                        writer.write(String.format("[%s]     Message: %s\n", id, ver.getMessage()));
                    }

                    if (statInfo.isEmpty() || statInfo.contains(StatInfo.OBJECT_VERSION_STATE)) {
                        if (ver.getState() != null) {
                            for (Map.Entry<String, List<String>> stateEntry : ver.getState().getMap().entrySet()) {
                                String digest = stateEntry.getKey();
                                for (String logicalPath : stateEntry.getValue()) {
                                    writer.write(String.format("[%s]        %s\n", id, logicalPath));
                                    if ((statInfo.isEmpty() || statInfo.contains(StatInfo.OBJECT_MANIFEST)) && manifest != null) {
                                        List<String> physicalPaths = manifest.getFiles(digest);
                                        for (String phys : physicalPaths) {
                                            writer.write(String.format("[%s]           %s\n", id, phys));
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (statInfo.isEmpty() || statInfo.contains(StatInfo.OBJECT_EXTENSION_CONFIGS) || statInfo.contains(StatInfo.OBJECT_EXTENSION)) {
            if (extensionManager != null) {
                String initialJson = OBJECT_MAPPER.writeValueAsString(extensionManager.getConfig());
                writer.write(String.format("[%s] Initial Extension:\n---\n%s\n---\n", id, initialJson));
                writer.write(String.format("[%s] Extension Configurations:\n", id));
                for (Extension ext : extensionManager.getExtensions()) {
                    String cfgJson = OBJECT_MAPPER.writeValueAsString(ext.getConfig());
                    writer.write(String.format("---\n%s\n", cfgJson));
                }
            }
        }
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        if (extensionManager != null) {
            extensionManager.terminate();
        }
    }

    @Override
    public String toString() {
        return String.format("OcflObject[id='%s', version=%s, head=%s]", getId(), version, inventory != null ? inventory.getHead() : "none");
    }
}
