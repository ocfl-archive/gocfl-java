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
package org.objectspace.gocfl.ocfl.repository;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Inventory;
import org.objectspace.gocfl.ocfl.inventory.State;
import org.objectspace.gocfl.ocfl.inventory.Version;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.inventory.Versions;
import org.objectspace.gocfl.ocfl.lock.ObjectLock;
import org.objectspace.gocfl.ocfl.metadata.NoOpObjectMetadataStore;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadata;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadataStore;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/**
 * Standard implementation of the {@link OcflRepository} interface.
 */
public class DefaultOcflRepository implements OcflRepository {

    private final StorageRoot storageRoot;
    private final OcflVersion defaultVersion;
    private final DigestAlgorithm defaultDigestAlgorithm;
    private final OcflLogger logger;
    private final ObjectLock objectLock;
    private final boolean upgradeObjectsOnWrite;
    private final InventoryCache inventoryCache;
    private final ObjectMetadataStore metadataStore;

    /**
     * Constructs a new {@code DefaultOcflRepository} with default in-memory locking.
     *
     * @param storageRoot            underlying storage root
     * @param defaultVersion         default OCFL version for newly created objects
     * @param defaultDigestAlgorithm default digest algorithm for newly created objects
     * @param logger                 target logger
     */
    public DefaultOcflRepository(StorageRoot storageRoot,
                                 OcflVersion defaultVersion,
                                 DigestAlgorithm defaultDigestAlgorithm,
                                 OcflLogger logger) {
        this(storageRoot, defaultVersion, defaultDigestAlgorithm, logger, ObjectLock.inMemory(), false, InventoryCache.noop(), ObjectMetadataStore.noop());
    }

    /**
     * Constructs a new {@code DefaultOcflRepository} with a custom {@link ObjectLock}.
     *
     * @param storageRoot            underlying storage root
     * @param defaultVersion         default OCFL version for newly created objects
     * @param defaultDigestAlgorithm default digest algorithm for newly created objects
     * @param logger                 target logger
     * @param objectLock             object lock coordinator
     */
    public DefaultOcflRepository(StorageRoot storageRoot,
                                 OcflVersion defaultVersion,
                                 DigestAlgorithm defaultDigestAlgorithm,
                                 OcflLogger logger,
                                 ObjectLock objectLock) {
        this(storageRoot, defaultVersion, defaultDigestAlgorithm, logger, objectLock, false, InventoryCache.noop(), ObjectMetadataStore.noop());
    }

    /**
     * Constructs a new {@code DefaultOcflRepository} with a custom {@link ObjectLock} and upgrade-on-write setting.
     *
     * @param storageRoot            underlying storage root
     * @param defaultVersion         default OCFL version for newly created objects
     * @param defaultDigestAlgorithm default digest algorithm for newly created objects
     * @param logger                 target logger
     * @param objectLock             object lock coordinator
     * @param upgradeObjectsOnWrite  whether to upgrade older OCFL objects to defaultVersion when writing new versions
     */
    public DefaultOcflRepository(StorageRoot storageRoot,
                                 OcflVersion defaultVersion,
                                 DigestAlgorithm defaultDigestAlgorithm,
                                 OcflLogger logger,
                                 ObjectLock objectLock,
                                 boolean upgradeObjectsOnWrite) {
        this(storageRoot, defaultVersion, defaultDigestAlgorithm, logger, objectLock, upgradeObjectsOnWrite, InventoryCache.noop(), ObjectMetadataStore.noop());
    }

    /**
     * Constructs a new {@code DefaultOcflRepository} with all enterprise components configured.
     *
     * @param storageRoot            underlying storage root
     * @param defaultVersion         default OCFL version for newly created objects
     * @param defaultDigestAlgorithm default digest algorithm for newly created objects
     * @param logger                 target logger
     * @param objectLock             object lock coordinator
     * @param upgradeObjectsOnWrite  whether to upgrade older OCFL objects to defaultVersion when writing new versions
     * @param inventoryCache         inventory caching provider
     * @param metadataStore          metadata consistency and indexing store
     */
    public DefaultOcflRepository(StorageRoot storageRoot,
                                 OcflVersion defaultVersion,
                                 DigestAlgorithm defaultDigestAlgorithm,
                                 OcflLogger logger,
                                 ObjectLock objectLock,
                                 boolean upgradeObjectsOnWrite,
                                 InventoryCache inventoryCache,
                                 ObjectMetadataStore metadataStore) {
        this.storageRoot = Objects.requireNonNull(storageRoot, "storageRoot must not be null");
        this.defaultVersion = defaultVersion != null ? defaultVersion : storageRoot.getVersion();
        this.defaultDigestAlgorithm = defaultDigestAlgorithm != null ? defaultDigestAlgorithm : storageRoot.getDigest();
        this.logger = logger != null ? logger : OcflLogger.nop();
        this.objectLock = objectLock != null ? objectLock : ObjectLock.inMemory();
        this.upgradeObjectsOnWrite = upgradeObjectsOnWrite;
        this.inventoryCache = inventoryCache != null ? inventoryCache : InventoryCache.noop();
        this.metadataStore = metadataStore != null ? metadataStore : ObjectMetadataStore.noop();
    }

    @Override
    public boolean containsObject(String objectId) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        if (inventoryCache.get(objectId).isPresent()) {
            return true;
        }
        if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
            return metadataStore.containsObject(objectId);
        }
        return storageRoot.objectExists(objectId);
    }

    @Override
    public Optional<ObjectDetails> findObject(String objectId) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");

        // 1. Fast Cache Hit
        Optional<Inventory> cachedInv = inventoryCache.get(objectId);
        if (cachedInv.isPresent()) {
            return Optional.of(buildObjectDetails(cachedInv.get(), defaultVersion));
        }

        // 2. Metadata Store existence check
        if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
            if (!metadataStore.containsObject(objectId) && !storageRoot.objectExists(objectId)) {
                return Optional.empty();
            }
        } else if (!storageRoot.objectExists(objectId)) {
            return Optional.empty();
        }

        // 3. Storage Load
        String relFolder = storageRoot.idToFolder(objectId);
        ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), relFolder);
        OcflObject obj = Ocfl.loadObject(objFS, inventoryCache, logger);

        Inventory inv = obj.getInventory();
        if (inv == null) {
            throw new IOException("Object has no inventory: " + objectId);
        }

        inventoryCache.put(inv);
        if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
            metadataStore.putMetadata(ObjectMetadata.fromInventory(inv, obj.getVersion(), relFolder));
        }

        return Optional.of(buildObjectDetails(inv, obj.getVersion()));
    }

    private ObjectDetails buildObjectDetails(Inventory inv, OcflVersion version) {
        List<ObjectDetails.VersionDetail> versionDetails = new ArrayList<>();
        Versions versions = inv.getVersions();
        if (versions != null) {
            for (VersionNumber vNum : versions.getVersionNumbers()) {
                Version v = versions.getVersion(vNum);
                String msg = v.getMessage() != null ? v.getMessage() : "";
                String user = v.getUser() != null && v.getUser().getName() != null ? v.getUser().getName() : "";
                String address = v.getUser() != null && v.getUser().getAddress() != null ? v.getUser().getAddress() : "";
                versionDetails.add(new ObjectDetails.VersionDetail(vNum, v.getCreated(), msg, user, address));
            }
        }

        Map<String, String> filesMap = new LinkedHashMap<>();
        VersionNumber head = inv.getHead();
        if (versions != null && head != null && versions.hasVersion(head)) {
            Version headVer = versions.getVersion(head);
            State headState = headVer.getState();
            if (headState != null) {
                for (Map.Entry<String, List<String>> entry : headState.getMap().entrySet()) {
                    String digest = entry.getKey();
                    for (String path : entry.getValue()) {
                        filesMap.put(path, digest);
                    }
                }
            }
        }

        return new ObjectDetails(
                inv.getId(),
                version != null ? version : defaultVersion,
                head,
                inv.getDigestAlgorithm(),
                versionDetails,
                filesMap
        );
    }

    @Override
    public ObjectDetails describeObject(String objectId) throws IOException {
        return findObject(objectId).orElseThrow(() -> new OcflObjectNotFoundException(objectId));
    }

    @Override
    public void putObject(String objectId, Path sourceDir, VersionInfo versionInfo) throws IOException {
        Objects.requireNonNull(sourceDir, "sourceDir must not be null");
        updateObject(objectId, versionInfo, updater -> updater.addFolder(sourceDir));
    }

    @Override
    public void putObject(String objectId, ReadOnlyFileSystem sourceFS, VersionInfo versionInfo) throws IOException {
        Objects.requireNonNull(sourceFS, "sourceFS must not be null");
        updateObject(objectId, versionInfo, updater -> updater.addFolder(sourceFS));
    }

    @Override
    public void updateObject(String objectId, VersionInfo versionInfo, ObjectUpdaterAction updaterAction) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Objects.requireNonNull(updaterAction, "updaterAction must not be null");
        final VersionInfo finalVersionInfo = versionInfo != null ? versionInfo : VersionInfo.empty();

        if (!storageRoot.isWriteable()) {
            throw new IllegalStateException("Cannot update object: repository storage root is read-only");
        }

        objectLock.doInWriteLock(objectId, () -> {
            String relFolder = storageRoot.idToFolder(objectId);
            WritableFileSystem objWriteFS = FileSystemUtils.subWrite(storageRoot.getWriteFS(), relFolder);

            OcflObject obj;
            if (!storageRoot.objectExists(objectId)) {
                obj = Ocfl.initObject(objWriteFS, defaultVersion, objectId, defaultDigestAlgorithm, null, null, logger);
            } else {
                obj = Ocfl.loadObject(objWriteFS, inventoryCache, logger);
                if (upgradeObjectsOnWrite && defaultVersion != null && defaultVersion.isGreaterThan(obj.getVersion())) {
                    obj.withTargetVersion(defaultVersion);
                }
            }

            try (VersionWriter writer = obj.startUpdate(finalVersionInfo.message(), finalVersionInfo.userName(), finalVersionInfo.userAddress())) {
                ObjectUpdater updater = new DefaultObjectUpdater(writer);
                updaterAction.update(updater);
            }

            storageRoot.setModified();

            if (obj.getInventory() != null) {
                inventoryCache.put(obj.getInventory());
                if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
                    metadataStore.putMetadata(ObjectMetadata.fromInventory(obj.getInventory(), obj.getVersion(), relFolder));
                }
            }
        });
    }

    @Override
    public void getObject(String objectId, VersionNumber version, Path destinationDirectory) throws IOException {
        Objects.requireNonNull(destinationDirectory, "destinationDirectory must not be null");
        WritableFileSystem destFS = FileSystemUtils.openLocal(destinationDirectory);
        getObject(objectId, version, destFS);
    }

    @Override
    public void getObject(String objectId, VersionNumber version, WritableFileSystem destFS) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Objects.requireNonNull(destFS, "destFS must not be null");
        if (!containsObject(objectId)) {
            throw new OcflObjectNotFoundException(objectId);
        }

        String relFolder = storageRoot.idToFolder(objectId);
        ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), relFolder);
        OcflObject obj = Ocfl.loadObject(objFS, inventoryCache, logger);

        try (Extractor extractor = obj.getExtractor().withDestFS(destFS)) {
            extractor.extract(version, false, "");
        }
    }

    @Override
    public InputStream openFile(String objectId, VersionNumber version, String logicalPath) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        Objects.requireNonNull(logicalPath, "logicalPath must not be null");
        if (!containsObject(objectId)) {
            throw new OcflObjectNotFoundException(objectId);
        }

        String relFolder = storageRoot.idToFolder(objectId);
        ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), relFolder);
        OcflObject obj = Ocfl.loadObject(objFS, inventoryCache, logger);

        if (version == null || version.isLatest()) {
            try {
                return obj.getExtractor().getFileReader(logicalPath);
            } catch (FileNotFoundException e) {
                throw new OcflFileNotFoundException(objectId, logicalPath, e.getMessage());
            }
        }

        Inventory inv = obj.getInventory();
        if (inv == null) {
            throw new IOException("Object has no inventory");
        }
        Versions versions = inv.getVersions();
        if (versions == null || !versions.hasVersion(version)) {
            throw new FileNotFoundException("Version " + version + " not found in object " + objectId);
        }

        Version targetVersion = versions.getVersion(version);
        State state = targetVersion.getState();
        if (state == null) {
            throw new FileNotFoundException("Version " + version + " has no state");
        }

        String digest = state.getDigest(logicalPath);
        if (digest == null) {
            throw new OcflFileNotFoundException(objectId, logicalPath);
        }

        List<String> physicalPaths = inv.getManifest().getFiles(digest);
        if (physicalPaths.isEmpty()) {
            throw new FileNotFoundException("Physical file not found in manifest for digest: " + digest);
        }

        return FileSystemUtils.openInputStream(obj.getReadFS(), physicalPaths.get(0));
    }

    @Override
    public Stream<String> streamObjectIds() throws IOException {
        if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
            return metadataStore.streamObjectIds();
        }

        List<String> folders = storageRoot.getObjectFolders();
        ReadOnlyFileSystem readFS = storageRoot.getReadFS();
        return folders.stream()
                .map(folder -> {
                    try {
                        ReadOnlyFileSystem objFS = FileSystemUtils.subRead(readFS, folder);
                        OcflObject obj = Ocfl.loadObject(objFS, inventoryCache, OcflLogger.nop());
                        if (obj != null && obj.getInventory() != null && obj.getInventory().getId() != null) {
                            return obj.getInventory().getId();
                        }
                    } catch (Exception e) {
                        logger.warn("Failed to load object at '%s' during repository scan: %s", folder, e.getMessage());
                    }
                    return null;
                })
                .filter(Objects::nonNull);
    }

    @Override
    public ValidationStatus validateObject(String objectId) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        if (!containsObject(objectId)) {
            throw new OcflObjectNotFoundException(objectId);
        }

        String relFolder = storageRoot.idToFolder(objectId);
        ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), relFolder);
        return Ocfl.validateObject(objFS, (ExtensionFactory) null, logger);
    }

    @Override
    public ValidationStatus validateRepository() throws IOException {
        ValidationStatus status = new ValidationStatus();
        try {
            storageRoot.check();
        } catch (Exception e) {
            status.add(ErrorCode.E076, "Storage root validation failed: " + e.getMessage());
        }

        List<String> folders = storageRoot.getObjectFolders();
        if (folders.isEmpty()) {
            return status;
        }

        // Parallel object validation with Java 21 virtual threads
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<ValidationStatus>> futures = folders.stream()
                    .map(folder -> executor.submit(() -> {
                        ValidationStatus itemStatus = new ValidationStatus();
                        try {
                            ReadOnlyFileSystem objFS = FileSystemUtils.subRead(storageRoot.getReadFS(), folder);
                            return Ocfl.validateObject(objFS, (ExtensionFactory) null, logger);
                        } catch (Exception e) {
                            itemStatus.add(ErrorCode.E001, "Error validating object at " + folder + ": " + e.getMessage());
                            return itemStatus;
                        }
                    }))
                    .toList();

            for (Future<ValidationStatus> future : futures) {
                try {
                    ValidationStatus objStatus = future.get();
                    if (!objStatus.isValid()) {
                        status.addAll(objStatus.getErrors());
                    }
                    status.addAll(objStatus.getWarnings());
                } catch (Exception e) {
                    status.add(ErrorCode.E001, "Validation task execution error: " + e.getMessage());
                }
            }
        }

        return status;
    }

    @Override
    public void purgeObject(String objectId) throws IOException {
        Objects.requireNonNull(objectId, "objectId must not be null");
        if (!storageRoot.isWriteable()) {
            throw new IllegalStateException("Cannot purge object: repository storage root is read-only");
        }

        objectLock.doInWriteLock(objectId, () -> {
            if (!containsObject(objectId)) {
                throw new OcflObjectNotFoundException(objectId);
            }

            String relFolder = storageRoot.idToFolder(objectId);
            WritableFileSystem writeFS = storageRoot.getWriteFS();

            if (FileSystemUtils.exists(writeFS, relFolder)) {
                List<String> paths = FileSystemUtils.walk(writeFS, relFolder);
                paths.sort(Comparator.reverseOrder());
                for (String p : paths) {
                    FileSystemUtils.delete(writeFS, p);
                }
                storageRoot.setModified();
            }

            inventoryCache.invalidate(objectId);
            if (metadataStore != null && !(metadataStore instanceof NoOpObjectMetadataStore)) {
                metadataStore.deleteMetadata(objectId);
            }
        });
    }

    @Override
    public boolean isUpgradeObjectsOnWrite() {
        return upgradeObjectsOnWrite;
    }

    @Override
    public StorageRoot getStorageRoot() {
        return storageRoot;
    }

    @Override
    public ObjectLock getObjectLock() {
        return objectLock;
    }

    @Override
    public InventoryCache getInventoryCache() {
        return inventoryCache;
    }

    @Override
    public ObjectMetadataStore getMetadataStore() {
        return metadataStore;
    }

    @Override
    public void close() throws IOException {
        try {
            storageRoot.close();
        } finally {
            try {
                if (objectLock instanceof AutoCloseable autoCloseable) {
                    autoCloseable.close();
                }
            } catch (Exception e) {
                logger.warn("Error closing object lock: %s", e.getMessage());
            }
            try {
                if (inventoryCache instanceof AutoCloseable autoCloseable) {
                    autoCloseable.close();
                }
            } catch (Exception e) {
                logger.warn("Error closing inventory cache: %s", e.getMessage());
            }
            try {
                if (metadataStore instanceof AutoCloseable autoCloseable) {
                    autoCloseable.close();
                }
            } catch (Exception e) {
                logger.warn("Error closing metadata store: %s", e.getMessage());
            }
        }
    }

    /**
     * Standard Builder implementation for {@link OcflRepository}.
     */
    public static class Builder implements OcflRepository.Builder {
        private StorageRoot storageRoot;
        private OcflVersion defaultVersion = OcflVersion.V1_1;
        private DigestAlgorithm defaultDigestAlgorithm = DigestAlgorithm.SHA512;
        private OcflLogger logger = OcflLogger.nop();
        private ObjectLock objectLock = ObjectLock.inMemory();
        private boolean upgradeObjectsOnWrite = false;
        private InventoryCache inventoryCache = InventoryCache.noop();
        private ObjectMetadataStore metadataStore = ObjectMetadataStore.noop();

        @Override
        public Builder withStorageRoot(StorageRoot storageRoot) {
            this.storageRoot = storageRoot;
            return this;
        }

        @Override
        public Builder withPath(Path path) throws IOException {
            Objects.requireNonNull(path, "path must not be null");
            this.storageRoot = Ocfl.loadStorageRoot(path, logger);
            return this;
        }

        @Override
        public Builder withFileSystem(WritableFileSystem fs) throws IOException {
            Objects.requireNonNull(fs, "fs must not be null");
            this.storageRoot = Ocfl.loadStorageRoot(fs, null, logger);
            return this;
        }

        @Override
        public Builder withDefaultVersion(OcflVersion version) {
            this.defaultVersion = version;
            return this;
        }

        @Override
        public Builder withDefaultDigestAlgorithm(DigestAlgorithm algorithm) {
            this.defaultDigestAlgorithm = algorithm;
            return this;
        }

        @Override
        public Builder withLogger(OcflLogger logger) {
            this.logger = logger;
            return this;
        }

        @Override
        public Builder withObjectLock(ObjectLock objectLock) {
            this.objectLock = objectLock != null ? objectLock : ObjectLock.inMemory();
            return this;
        }

        @Override
        public Builder withUpgradeObjectsOnWrite(boolean upgradeObjectsOnWrite) {
            this.upgradeObjectsOnWrite = upgradeObjectsOnWrite;
            return this;
        }

        @Override
        public Builder withInventoryCache(InventoryCache inventoryCache) {
            this.inventoryCache = inventoryCache != null ? inventoryCache : InventoryCache.noop();
            return this;
        }

        @Override
        public Builder withMetadataStore(ObjectMetadataStore metadataStore) {
            this.metadataStore = metadataStore != null ? metadataStore : ObjectMetadataStore.noop();
            return this;
        }

        @Override
        public OcflRepository build() {
            if (storageRoot == null) {
                throw new IllegalStateException("StorageRoot must be specified (via withStorageRoot, withPath, or withFileSystem)");
            }
            return new DefaultOcflRepository(storageRoot, defaultVersion, defaultDigestAlgorithm, logger, objectLock, upgradeObjectsOnWrite, inventoryCache, metadataStore);
        }
    }
}
