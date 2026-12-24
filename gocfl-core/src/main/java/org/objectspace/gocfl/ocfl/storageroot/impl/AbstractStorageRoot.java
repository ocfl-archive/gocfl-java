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
package org.objectspace.gocfl.ocfl.storageroot.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.StatInfo;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;

/**
 * Abstract base class for OCFL storage roots encapsulating common file tree traversal,
 * layout path resolution, Namaste conformance validation, and extension lifecycle.
 */
public abstract class AbstractStorageRoot implements StorageRoot {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    protected ReadOnlyFileSystem sourceFS;
    protected WritableFileSystem appendFS;
    protected ExtensionFactory extensionFactory;
    protected ExtensionManager extensionManager;
    protected OcflLogger logger;
    protected OcflVersion version;
    protected DigestAlgorithm digest = DigestAlgorithm.SHA512;
    protected boolean modified;
    protected StorageRootFactory factory;

    /**
     * Constructs a new AbstractStorageRoot with the specified version and factory.
     *
     * @param version OCFL version
     * @param factory storage root factory
     */
    protected AbstractStorageRoot(OcflVersion version, StorageRootFactory factory) {
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.factory = factory != null ? factory : StorageRootFactory.forVersion(version);
        this.logger = OcflLogger.nop().withVersion(version);
        if (factory instanceof org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot fsr) {
            this.extensionFactory = fsr.getExtensionFactory();
            this.logger = fsr.getLogger();
            if (this.extensionFactory != null) {
                try {
                    this.extensionManager = this.extensionFactory.createStorageRootExtensionManager();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Sets the {@link OcflLogger} for this storage root.
     *
     * @param logger OCFL logger
     * @return this instance
     */
    public AbstractStorageRoot withLogger(OcflLogger logger) {
        this.logger = logger != null ? logger : OcflLogger.nop().withVersion(version);
        return this;
    }

    /**
     * Returns the current {@link OcflLogger}.
     *
     * @return logger
     */
    public OcflLogger getLogger() {
        return logger;
    }

    /**
     * Sets the {@link ExtensionFactory} used for creating extension managers.
     *
     * @param extensionFactory extension factory
     * @return this instance
     */
    public AbstractStorageRoot withExtensionFactory(ExtensionFactory extensionFactory) {
        this.extensionFactory = extensionFactory;
        return this;
    }

    public ExtensionFactory getExtensionFactory() {
        return extensionFactory;
    }

    @Override
    public boolean isWriteable() {
        return appendFS != null;
    }

    @Override
    public StorageRootLoader getLoader() {
        StorageRootLoader loader = factory.newStorageRootLoader();
        loader.setStorageRoot(this);
        if (extensionFactory != null) {
            loader.setExtensionFactory(extensionFactory);
        }
        return loader;
    }

    @Override
    public StorageRootInitializer getInitializer() {
        return factory.newStorageRootInitializer().setStorageRoot(this);
    }

    @Override
    public StorageRoot withReadFS(ReadOnlyFileSystem sourceFS) {
        this.sourceFS = sourceFS;
        return this;
    }

    @Override
    public ReadOnlyFileSystem getReadFS() {
        if (sourceFS != null) {
            return sourceFS;
        }
        if (appendFS != null) {
            return appendFS;
        }
        throw new IllegalStateException("Source virtual filesystem is not set on StorageRoot");
    }

    @Override
    public StorageRoot withWriteFS(WritableFileSystem appendFS) {
        this.appendFS = appendFS;
        if (this.sourceFS == null) {
            this.sourceFS = appendFS;
        }
        return this;
    }

    @Override
    public WritableFileSystem getWriteFS() {
        if (appendFS == null) {
            throw new IllegalStateException("Write virtual filesystem is not set on StorageRoot");
        }
        return appendFS;
    }

    @Override
    public StorageRoot withExtensionManager(ExtensionManager extensionManager) {
        this.extensionManager = extensionManager;
        return this;
    }

    @Override
    public ExtensionManager getExtensionManager() {
        return extensionManager;
    }

    @Override
    public DigestAlgorithm getDigest() {
        return digest;
    }

    @Override
    public void setDigest(DigestAlgorithm digest) {
        if (digest != null) {
            this.digest = digest;
        }
    }

    @Override
    public StorageRoot withDigestAlgorithm(DigestAlgorithm digest) {
        setDigest(digest);
        return this;
    }

    @Override
    public List<String> getFolders() throws IOException {
        ReadOnlyFileSystem fs = getReadFS();
        return FileSystemUtils.listDirectories(fs, "");
    }

    @Override
    public List<String> getObjectFolders() throws IOException {
        ReadOnlyFileSystem fs = getReadFS();
        List<String> results = new ArrayList<>();
        List<String> topFolders = getFolders();
        for (String top : topFolders) {
            if ("extensions".equals(top)) {
                continue;
            }
            scanForObjectFolders(fs, top, results);
        }
        return results;
    }

    private void scanForObjectFolders(ReadOnlyFileSystem fs, String currentPath, List<String> results) throws IOException {
        List<String> entries = FileSystemUtils.listEntries(fs, currentPath);
        boolean hasFile = false;
        List<String> subDirs = new ArrayList<>();

        for (String entry : entries) {
            String fullPath = currentPath + "/" + entry;
            if (FileSystemUtils.isDirectory(fs, fullPath)) {
                subDirs.add(fullPath);
            } else {
                hasFile = true;
            }
        }

        // In OCFL, intermediate layout directories must only contain sub-directories.
        // Once a directory contains files (e.g. 0=ocfl_object_1.x, inventory.json), it is an object root.
        if (hasFile) {
            results.add(currentPath);
        } else {
            for (String subDir : subDirs) {
                scanForObjectFolders(fs, subDir, results);
            }
        }
    }

    @Override
    public boolean objectExists(String id) throws IOException {
        if (sourceFS == null && appendFS == null) {
            return false;
        }
        String folder = idToFolder(id);
        ReadOnlyFileSystem fs = getReadFS();
        if (!FileSystemUtils.exists(fs, folder) || !FileSystemUtils.isDirectory(fs, folder)) {
            return false;
        }
        List<String> entries = FileSystemUtils.listEntries(fs, folder);
        return !entries.isEmpty();
    }

    @Override
    public String idToFolder(String id) throws IOException {
        if (extensionManager != null) {
            String path = extensionManager.buildStorageRootPath(this, id);
            if (path != null && !path.isBlank()) {
                return path;
            }
        }
        return id;
    }

    @Override
    public void check() throws IOException {
        checkDirectory();
        logger.info("StorageRoot with version '%s' verified", version.getVersion());
    }

    @Override
    public void checkDirectory() throws IOException {
        ReadOnlyFileSystem fs = getReadFS();
        List<String> entries = FileSystemUtils.listEntries(fs, "");
        OcflVersion foundVersion = null;

        for (String entry : entries) {
            if (!FileSystemUtils.isDirectory(fs, entry)) {
                Matcher matcher = OcflVersion.OCFL_STORAGE_ROOT_VERSION_NAMASTE_PATTERN.matcher(entry);
                if (matcher.matches()) {
                    String verStr = matcher.group(1);
                    OcflVersion parsed = OcflVersion.find(verStr).orElse(null);
                    if (foundVersion != null) {
                        logger.validationError(ErrorCode.E076, "Additional version declaration file found in storage root: %s", entry);
                    } else if (parsed != null) {
                        foundVersion = parsed;
                    }
                }
            }
        }

        if (foundVersion == null) {
            logger.validationError(ErrorCode.E076, "No OCFL root conformance declaration file (0=ocfl_x.x) found in storage root");
            logger.validationError(ErrorCode.E077, "Missing OCFL storage root version declaration");
        } else {
            this.version = foundVersion;
        }
    }

    @Override
    public boolean isModified() {
        return modified;
    }

    @Override
    public void setModified() {
        this.modified = true;
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public void stat(Writer writer, String path, String id, List<StatInfo> statInfo) throws IOException {
        if (statInfo == null) {
            statInfo = Collections.emptyList();
        }
        writer.write("Storage Root\n");
        writer.write(String.format("OCFL Version: %s\n", getVersion().getVersion()));

        if (statInfo.isEmpty() || statInfo.contains(StatInfo.EXTENSION_CONFIGS) || statInfo.contains(StatInfo.EXTENSION)) {
            if (extensionManager != null) {
                String initialJson = OBJECT_MAPPER.writeValueAsString(extensionManager.getConfig());
                writer.write("Initial Extension:\n---\n" + initialJson + "\n---\n");
                writer.write("Extension Configurations:\n");
                for (Extension ext : extensionManager.getExtensions()) {
                    String cfgJson = OBJECT_MAPPER.writeValueAsString(ext.getConfig());
                    writer.write("---\n" + cfgJson + "\n");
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
        return String.format("StorageRoot[version=%s, writable=%s, fs=%s]", version, isWriteable(), sourceFS);
    }
}
