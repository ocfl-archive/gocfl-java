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
package org.objectspace.gocfl.ocfl;

import org.objectspace.gocfl.ocfl.cache.InventoryCache;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExtensionManager;
import org.objectspace.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.objectspace.gocfl.ocfl.factory.FactoryObject;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.inventory.Metadata;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.metadata.ObjectMetadataStore;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.Initializer;
import org.objectspace.gocfl.ocfl.object.Loader;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.Validator;
import org.objectspace.gocfl.ocfl.object.impl.DefaultObjectLoader;
import org.objectspace.gocfl.ocfl.repository.OcflRepository;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Main high-level facade and orchestrator for the Oxford Common File Layout (OCFL) library.
 * <p>
 * Provides convenient, one-line methods for common OCFL operations across all specification versions
 * (OCFL 1.0, 1.1, and 2.0):
 * <ul>
 *   <li><b>Loading:</b> {@link #loadObject(Path)}, {@link #loadStorageRoot(Path)}</li>
 *   <li><b>Initialization:</b> {@link #initObject(Path, String, DigestAlgorithm)}, {@link #initStorageRoot(Path, OcflVersion, DigestAlgorithm)}</li>
 *   <li><b>Validation:</b> {@link #validateObject(Path)}, {@link #validateObject(OcflObject)}</li>
 *   <li><b>Extraction:</b> {@link #extract(Path, Path, VersionNumber, boolean, String, OcflLogger)}, {@link #extractMetadata(Path)}</li>
 *   <li><b>Version Detection:</b> {@link #detectObjectVersion(ExtensionFileSystem)}, {@link #detectStorageRootVersion(ExtensionFileSystem)}</li>
 * </ul>
 * Corresponds to the top-level functions in {@code pkg/ocfl} in the Go {@code gocfl} implementation.
 *
 * @see OcflFactory
 * @see OcflObject
 * @see StorageRoot
 */
public final class Ocfl {

    private Ocfl() {
        // Static utility facade
    }

    // =========================================================================
    // Version Detection
    // =========================================================================

    /**
     * Detects the OCFL specification version of an object directory by inspecting its Namaste file
     * (e.g. {@code 0=ocfl_object_1.1}) or fallback root {@code inventory.json}.
     *
     * @param objectFS virtual filesystem scoped to the object root
     * @return {@link Optional} containing detected {@link OcflVersion}, or empty if not recognized
     */
    public static Optional<OcflVersion> detectObjectVersion(ExtensionFileSystem objectFS) {
        if (objectFS == null) {
            return Optional.empty();
        }
        try {
            List<Path> entries = objectFS.list("");
            for (Path entry : entries) {
                String fileName = entry.getFileName() != null ? entry.getFileName().toString() : entry.toString();
                if (fileName.startsWith("0=ocfl_object_")) {
                    Optional<OcflVersion> opt = OcflVersion.extractFromObjectNamaste(fileName);
                    if (opt.isPresent()) {
                        return opt;
                    }
                    try {
                        String content = objectFS.readString(entry).trim();
                        Optional<OcflVersion> contentOpt = OcflVersion.find(content);
                        if (contentOpt.isPresent()) {
                            return contentOpt;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    /**
     * Detects the OCFL specification version of an object directory path.
     *
     * @param objectPath local filesystem path to the object root
     * @return {@link Optional} containing detected {@link OcflVersion}, or empty if not recognized
     */
    public static Optional<OcflVersion> detectObjectVersion(Path objectPath) {
        if (objectPath == null) {
            return Optional.empty();
        }
        try (ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath)) {
            return detectObjectVersion(fs);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    /**
     * Detects the OCFL specification version of a storage root directory by inspecting its Namaste file
     * (e.g. {@code 0=ocfl_1.1}).
     *
     * @param rootFS virtual filesystem scoped to the storage root
     * @return {@link Optional} containing detected {@link OcflVersion}, or empty if not recognized
     */
    public static Optional<OcflVersion> detectStorageRootVersion(ExtensionFileSystem rootFS) {
        if (rootFS == null) {
            return Optional.empty();
        }
        try {
            List<Path> entries = rootFS.list("");
            for (Path entry : entries) {
                String fileName = entry.getFileName() != null ? entry.getFileName().toString() : entry.toString();
                if (fileName.startsWith("0=ocfl_") && !fileName.startsWith("0=ocfl_object_")) {
                    Optional<OcflVersion> opt = OcflVersion.extractFromStorageRootNamaste(fileName);
                    if (opt.isPresent()) {
                        return opt;
                    }
                    try {
                        String content = rootFS.readString(entry).trim();
                        Optional<OcflVersion> contentOpt = OcflVersion.find(content);
                        if (contentOpt.isPresent()) {
                            return contentOpt;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    /**
     * Detects the OCFL specification version of a storage root directory path.
     *
     * @param rootPath local filesystem path to the storage root
     * @return {@link Optional} containing detected {@link OcflVersion}, or empty if not recognized
     */
    public static Optional<OcflVersion> detectStorageRootVersion(Path rootPath) {
        if (rootPath == null) {
            return Optional.empty();
        }
        try (ExtensionFileSystem fs = ExtensionFileSystem.of(rootPath)) {
            return detectStorageRootVersion(fs);
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    // =========================================================================
    // Loading Objects
    // =========================================================================

    /**
     * Loads an existing OCFL object from the given local path with automatic specification version detection.
     *
     * @param objectPath directory path of the OCFL object
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(Path objectPath) throws IOException {
        return loadObject(objectPath, (ExtensionFactory) null, OcflLogger.nop());
    }

    /**
     * Loads an existing OCFL object from the given local path with logging.
     *
     * @param objectPath directory path of the OCFL object
     * @param logger     target logger for capturing validation and diagnostic events
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(Path objectPath, OcflLogger logger) throws IOException {
        return loadObject(objectPath, (ExtensionFactory) null, logger);
    }

    /**
     * Loads an existing OCFL object from the given local path with a custom extension factory and logging.
     *
     * @param objectPath directory path of the OCFL object
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(Path objectPath, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        return loadObject(ExtensionFileSystem.of(objectPath), extFactory, logger);
    }

    /**
     * Loads an existing OCFL object from a virtual filesystem with a custom extension factory and logging.
     *
     * @param fsys       virtual filesystem scoped to the object root
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(ExtensionFileSystem fsys, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        if (extFactory == null) {
            extFactory = ExtensionFactory.create();
        }

        Optional<OcflVersion> detectedVersion = detectObjectVersion(fsys);
        OcflVersion version = detectedVersion.orElse(OcflVersion.DEFAULT);
        logger.withVersion(version);

        FactoryObject factory = OcflFactory.createObjectFactory(version, extFactory, logger);

        OcflObject obj = factory.newObject()
                .withReadFS(fsys)
                .withWriteFS(fsys);

        try (Loader loader = obj.getLoader()) {
            loader.load();
        }

        return obj;
    }

    /**
     * Loads an existing OCFL object from the given local path with extension configuration parameters and logging.
     *
     * @param objectPath      directory path of the OCFL object
     * @param extensionParams optional extension configuration parameters map
     * @param logger          target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(Path objectPath,
                                        Map<String, String> extensionParams,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath);
        return loadObject(fs, extensionParams, logger);
    }

    /**
     * Loads an existing OCFL object from a standard NIO.2 {@link FileSystem}.
     *
     * @param fileSystem      NIO.2 filesystem
     * @param extensionParams optional extension configuration parameters map
     * @param logger          target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(FileSystem fileSystem,
                                        Map<String, String> extensionParams,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(fileSystem, "fileSystem must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(fileSystem.getPath("/"));
        return loadObject(fs, extensionParams, logger);
    }

    /**
     * Loads an existing OCFL object from a virtual {@link ExtensionFileSystem} with logging.
     *
     * @param fsys   virtual filesystem scoped to the object root
     * @param logger target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(ExtensionFileSystem fsys,
                                        OcflLogger logger) throws IOException {
        return loadObject(fsys, (Map<String, String>) null, (InventoryCache) null, logger);
    }

    /**
     * Loads an existing OCFL object from a virtual {@link ExtensionFileSystem} with an optional inventory cache.
     *
     * @param fsys            virtual filesystem scoped to the object root
     * @param cache           optional inventory cache
     * @param logger          target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(ExtensionFileSystem fsys,
                                        InventoryCache cache,
                                        OcflLogger logger) throws IOException {
        return loadObject(fsys, (Map<String, String>) null, cache, logger);
    }

    /**
     * Loads an existing OCFL object from a virtual {@link ExtensionFileSystem}.
     *
     * @param fsys            virtual filesystem scoped to the object root
     * @param extensionParams optional extension configuration parameters map
     * @param logger          target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(ExtensionFileSystem fsys,
                                        Map<String, String> extensionParams,
                                        OcflLogger logger) throws IOException {
        return loadObject(fsys, extensionParams, null, logger);
    }

    /**
     * Loads an existing OCFL object from a virtual {@link ExtensionFileSystem} with extension parameters and cache.
     *
     * @param fsys            virtual filesystem scoped to the object root
     * @param extensionParams optional extension configuration parameters map
     * @param cache           optional inventory cache
     * @param logger          target logger
     * @return loaded {@link OcflObject}
     * @throws IOException if loading fails
     */
    public static OcflObject loadObject(ExtensionFileSystem fsys,
                                        Map<String, String> extensionParams,
                                        InventoryCache cache,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }

        // 1. Detect OCFL specification version
        Optional<OcflVersion> detectedVersion = detectObjectVersion(fsys);
        OcflVersion version;
        if (detectedVersion.isPresent()) {
            version = detectedVersion.get();
        } else {
            logger.validationError(ErrorCode.E003, "No valid Namaste version file found in object root '%s'", fsys.getRootPath());
            version = OcflVersion.DEFAULT;
        }

        logger.withVersion(version);

        // 2. Setup Extension Factory
        ExtensionFactory extFactory = ExtensionFactory.create(extensionParams != null ? extensionParams : Map.of(), logger);

        // 3. Create Unified Object Factory
        FactoryObject factory = OcflFactory.createObjectFactory(version, extFactory, logger);

        // 4. Instantiate and load object
        OcflObject obj = factory.newObject()
                .withReadFS(fsys)
                .withWriteFS(fsys);

        try (Loader loader = obj.getLoader()) {
            if (loader instanceof DefaultObjectLoader dol && cache != null) {
                dol.withInventoryCache(cache);
            }
            loader.load();
        }

        return obj;
    }

    // =========================================================================
    // Loading Storage Roots
    // =========================================================================

    /**
     * Loads an existing OCFL Storage Root from the given local path with automatic specification version detection.
     *
     * @param rootPath directory path of the storage root
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(Path rootPath) throws IOException {
        return loadStorageRoot(rootPath, null, null, OcflLogger.nop());
    }

    /**
     * Loads an existing OCFL Storage Root from the given local path with logging.
     *
     * @param rootPath directory path of the storage root
     * @param logger   target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(Path rootPath, OcflLogger logger) throws IOException {
        return loadStorageRoot(rootPath, null, null, logger);
    }

    /**
     * Loads an existing OCFL Storage Root from the given local path with a custom extension factory and logging.
     *
     * @param rootPath   directory path of the storage root
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(Path rootPath, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        Objects.requireNonNull(rootPath, "rootPath must not be null");
        return loadStorageRoot(ExtensionFileSystem.of(rootPath), extFactory, logger);
    }

    /**
     * Loads an existing OCFL Storage Root from a virtual filesystem with a custom extension factory and logging.
     *
     * @param fsys       virtual filesystem scoped to the storage root
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(ExtensionFileSystem fsys, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        if (extFactory == null) {
            extFactory = ExtensionFactory.create();
        }

        Optional<OcflVersion> detectedVersion = detectStorageRootVersion(fsys);
        OcflVersion version = detectedVersion.orElse(OcflVersion.DEFAULT);
        logger.withVersion(version);

        FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(version, extFactory, logger);

        StorageRoot sr = factory.newStorageRoot()
                .withReadFS(fsys)
                .withWriteFS(fsys)
                .withDigestAlgorithm(DigestAlgorithm.SHA512);

        try (var loader = sr.getLoader()) {
            loader.load();
        }

        return sr;
    }

    /**
     * Loads an existing OCFL Storage Root from the given local path with extension parameters, config, and logging.
     *
     * @param rootPath        directory path of the storage root
     * @param extensionParams optional extension configuration parameters map
     * @param config          optional storage root configuration map
     * @param logger          target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(Path rootPath,
                                             Map<String, String> extensionParams,
                                             Map<String, Object> config,
                                             OcflLogger logger) throws IOException {
        Objects.requireNonNull(rootPath, "rootPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(rootPath);
        return loadStorageRoot(fs, extensionParams, config, logger);
    }

    /**
     * Loads an existing OCFL Storage Root from a standard NIO.2 {@link FileSystem}.
     *
     * @param fileSystem      NIO.2 filesystem
     * @param extensionParams optional extension configuration parameters map
     * @param config          optional storage root configuration map
     * @param logger          target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(FileSystem fileSystem,
                                             Map<String, String> extensionParams,
                                             Map<String, Object> config,
                                             OcflLogger logger) throws IOException {
        Objects.requireNonNull(fileSystem, "fileSystem must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(fileSystem.getPath("/"));
        return loadStorageRoot(fs, extensionParams, config, logger);
    }

    /**
     * Loads an existing OCFL Storage Root from a virtual {@link ExtensionFileSystem}.
     *
     * @param fsys            virtual filesystem scoped to the storage root
     * @param extensionParams optional extension configuration parameters map
     * @param config          optional storage root configuration map
     * @param logger          target logger
     * @return loaded {@link StorageRoot}
     * @throws IOException if loading fails
     */
    public static StorageRoot loadStorageRoot(ExtensionFileSystem fsys,
                                             Map<String, String> extensionParams,
                                             Map<String, Object> config,
                                             OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }

        // 1. Detect Storage Root version
        Optional<OcflVersion> detectedVersion = detectStorageRootVersion(fsys);
        OcflVersion version;
        if (detectedVersion.isPresent()) {
            version = detectedVersion.get();
        } else {
            logger.validationError(ErrorCode.E003, "No valid storage root Namaste file found in '%s'", fsys.getRootPath());
            version = OcflVersion.DEFAULT;
        }

        logger.withVersion(version);

        // 2. Setup Extension Factory
        ExtensionFactory extFactory = ExtensionFactory.create(extensionParams != null ? extensionParams : Map.of(), logger);

        // 3. Create Unified Storage Root Factory
        FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(version, extFactory, logger);
        if (config != null) {
            factory.withConfig(config);
        }

        // 4. Instantiate and load storage root
        StorageRoot sr = factory.newStorageRoot()
                .withReadFS(fsys)
                .withWriteFS(fsys)
                .withDigestAlgorithm(DigestAlgorithm.SHA512);

        try (var loader = sr.getLoader()) {
            loader.load();
        }

        return sr;
    }

    // =========================================================================
    // Initializing Storage Roots
    // =========================================================================

    /**
     * Initializes a new OCFL Storage Root in the specified directory.
     *
     * @param rootPath directory path where the storage root will be created
     * @param version  OCFL specification version (e.g. {@link OcflVersion#V1_1})
     * @param digest   primary digest algorithm (e.g. {@link DigestAlgorithm#SHA512})
     * @return initialized {@link StorageRoot}
     * @throws IOException if initialization fails
     */
    public static StorageRoot initStorageRoot(Path rootPath,
                                             OcflVersion version,
                                             DigestAlgorithm digest) throws IOException {
        return initStorageRoot(rootPath, version, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Storage Root in the specified directory with logging.
     *
     * @param rootPath directory path where the storage root will be created
     * @param version  OCFL specification version (e.g. {@link OcflVersion#V1_1})
     * @param digest   primary digest algorithm (e.g. {@link DigestAlgorithm#SHA512})
     * @param logger   target logger for capturing events
     * @return initialized {@link StorageRoot}
     * @throws IOException if initialization fails
     */
    public static StorageRoot initStorageRoot(Path rootPath,
                                             OcflVersion version,
                                             DigestAlgorithm digest,
                                             OcflLogger logger) throws IOException {
        return initStorageRoot(rootPath, version, digest, null, null, logger);
    }

    /**
     * Initializes a new OCFL Storage Root in a virtual filesystem with basic parameters.
     *
     * @param fsys    virtual filesystem where the storage root will be created
     * @param version OCFL specification version (falls back to DEFAULT if null)
     * @param digest  primary digest algorithm (falls back to SHA512 if null)
     * @return initialized {@link StorageRoot}
     * @throws IOException if initialization fails
     */
    public static StorageRoot initStorageRoot(ExtensionFileSystem fsys,
                                             OcflVersion version,
                                             DigestAlgorithm digest) throws IOException {
        return initStorageRoot(fsys, version, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Storage Root with extension configuration and logger.
     *
     * @param rootPath          directory path
     * @param version           OCFL specification version
     * @param digest            primary digest algorithm
     * @param params            optional extension configuration parameters
     * @param extensionConfigFS optional filesystem containing extension definitions
     * @param logger            target logger
     * @return initialized {@link StorageRoot}
     * @throws IOException if initialization fails
     */
    public static StorageRoot initStorageRoot(Path rootPath,
                                             OcflVersion version,
                                             DigestAlgorithm digest,
                                             Map<String, String> params,
                                             ExtensionFileSystem extensionConfigFS,
                                             OcflLogger logger) throws IOException {
        Objects.requireNonNull(rootPath, "rootPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(rootPath);
        return initStorageRoot(fs, version, digest, params, extensionConfigFS, logger);
    }

    /**
     * Initializes a new OCFL Storage Root in a virtual filesystem.
     *
     * @param fsys              virtual filesystem where the storage root will be created
     * @param version           OCFL specification version (falls back to DEFAULT if null)
     * @param digest            primary digest algorithm (falls back to SHA512 if null)
     * @param params            optional extension parameters
     * @param extensionConfigFS optional filesystem containing extension definitions
     * @param logger            target logger
     * @return initialized {@link StorageRoot}
     * @throws IOException if initialization fails
     */
    public static StorageRoot initStorageRoot(ExtensionFileSystem fsys,
                                             OcflVersion version,
                                             DigestAlgorithm digest,
                                             Map<String, String> params,
                                             ExtensionFileSystem extensionConfigFS,
                                             OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        if (digest == null) {
            digest = DigestAlgorithm.SHA512;
        }
        if (logger == null) {
            logger = OcflLogger.nop();
        }

        ExtensionFactory extFactory = ExtensionFactory.create(params != null ? params : Map.of(), logger);
        ExtensionManager extManager = null;
        if (extensionConfigFS != null) {
            extManager = extFactory.loadExtensionManager(extensionConfigFS);
        }

        FactoryStorageRoot factory = OcflFactory.createStorageRootFactory(version, extFactory, logger);
        StorageRoot sr = factory.newStorageRoot()
                .withWriteFS(fsys)
                .withDigestAlgorithm(digest);

        if (extManager != null) {
            sr.withExtensionManager(extManager);
        }

        try (var initializer = sr.getInitializer()) {
            initializer.init();
        }

        return sr;
    }

    // =========================================================================
    // Initializing Objects
    // =========================================================================

    /**
     * Initializes a new OCFL Object with default version (OCFL 1.1).
     *
     * @param objectPath directory path where the object will be created
     * @param id         unique persistent identifier for the object
     * @param digest     primary digest algorithm (e.g. {@link DigestAlgorithm#SHA512})
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(Path objectPath,
                                        String id,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(objectPath, OcflVersion.DEFAULT, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object with explicit specification version.
     *
     * @param objectPath directory path
     * @param version    OCFL specification version
     * @param id         unique persistent identifier
     * @param digest     primary digest algorithm
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(Path objectPath,
                                        OcflVersion version,
                                        String id,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(objectPath, version, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object with explicit identifier and specification version.
     *
     * @param objectPath directory path
     * @param id         unique persistent identifier
     * @param version    OCFL specification version
     * @param digest     primary digest algorithm
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(Path objectPath,
                                        String id,
                                        OcflVersion version,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(objectPath, version, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object with explicit identifier, version, digest, custom extension factory, and logging.
     *
     * @param objectPath directory path
     * @param id         unique persistent identifier
     * @param version    OCFL specification version
     * @param digest     primary digest algorithm
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(Path objectPath,
                                        String id,
                                        OcflVersion version,
                                        DigestAlgorithm digest,
                                        ExtensionFactory extFactory,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        return initObject(ExtensionFileSystem.of(objectPath), id, version, digest, extFactory, logger);
    }

    /**
     * Initializes a new OCFL Object with explicit identifier, version, digest, custom extension factory, and logging in a virtual filesystem.
     *
     * @param fsys       virtual filesystem where the object will be created
     * @param id         unique persistent identifier
     * @param version    OCFL specification version
     * @param digest     primary digest algorithm
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(ExtensionFileSystem fsys,
                                        String id,
                                        OcflVersion version,
                                        DigestAlgorithm digest,
                                        ExtensionFactory extFactory,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        Objects.requireNonNull(id, "id must not be null");
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        if (digest == null) {
            digest = DigestAlgorithm.SHA512;
        }
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        if (extFactory == null) {
            extFactory = ExtensionFactory.create();
        }

        logger.withVersion(version).with("objectId", id);

        FactoryObject factory = OcflFactory.createObjectFactory(version, extFactory, logger);
        OcflObject obj = factory.newObject()
                .withReadFS(fsys)
                .withWriteFS(fsys);

        try (var initializer = obj.getInitializer()) {
            initializer.init(id, digest, null);
        }

        return obj;
    }

    /**
     * Initializes a new OCFL Object with extension parameters and logging.
     *
     * @param objectPath          directory path
     * @param version             OCFL specification version
     * @param id                  unique persistent identifier
     * @param digest              primary digest algorithm
     * @param extensionParams     optional extension configuration parameters
     * @param extensionConfigFS   optional filesystem with extension configs
     * @param logger              target logger
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(Path objectPath,
                                        OcflVersion version,
                                        String id,
                                        DigestAlgorithm digest,
                                        Map<String, String> extensionParams,
                                        ExtensionFileSystem extensionConfigFS,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath);
        return initObject(fs, version, id, digest, extensionParams, extensionConfigFS, logger);
    }

    /**
     * Initializes a new OCFL Object in a virtual filesystem with basic parameters.
     *
     * @param fsys    virtual filesystem where the object will be created
     * @param version OCFL specification version (falls back to DEFAULT if null)
     * @param id      unique persistent identifier
     * @param digest  primary digest algorithm (falls back to SHA512 if null)
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(ExtensionFileSystem fsys,
                                        OcflVersion version,
                                        String id,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(fsys, version, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object in a virtual filesystem with explicit identifier and specification version.
     *
     * @param fsys    virtual filesystem where the object will be created
     * @param id      unique persistent identifier
     * @param version OCFL specification version
     * @param digest  primary digest algorithm
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(ExtensionFileSystem fsys,
                                        String id,
                                        OcflVersion version,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(fsys, version, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object with default specification version in a virtual filesystem.
     *
     * @param fsys   virtual filesystem where the object will be created
     * @param id     unique persistent identifier
     * @param digest primary digest algorithm (falls back to SHA512 if null)
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(ExtensionFileSystem fsys,
                                        String id,
                                        DigestAlgorithm digest) throws IOException {
        return initObject(fsys, OcflVersion.DEFAULT, id, digest, null, null, OcflLogger.nop());
    }

    /**
     * Initializes a new OCFL Object in a virtual filesystem.
     *
     * @param fsys                virtual filesystem where the object will be created
     * @param version             OCFL specification version (falls back to DEFAULT if null)
     * @param id                  unique persistent identifier
     * @param digest              primary digest algorithm (falls back to SHA512 if null)
     * @param extensionParams     optional extension parameters
     * @param extensionConfigFS   optional filesystem with extension configs
     * @param logger              target logger
     * @return initialized {@link OcflObject}
     * @throws IOException if initialization fails
     */
    public static OcflObject initObject(ExtensionFileSystem fsys,
                                        OcflVersion version,
                                        String id,
                                        DigestAlgorithm digest,
                                        Map<String, String> extensionParams,
                                        ExtensionFileSystem extensionConfigFS,
                                        OcflLogger logger) throws IOException {
        Objects.requireNonNull(fsys, "fsys must not be null");
        Objects.requireNonNull(id, "id must not be null");
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        if (digest == null) {
            digest = DigestAlgorithm.SHA512;
        }
        if (logger == null) {
            logger = OcflLogger.nop();
        }

        ExtensionFactory extFactory = ExtensionFactory.create(extensionParams != null ? extensionParams : Map.of(), logger);
        ExtensionManager extManager = null;
        if (extensionConfigFS != null) {
            extManager = extFactory.loadExtensionManager(extensionConfigFS);
        }

        FactoryObject factory = OcflFactory.createObjectFactory(version, extFactory, logger);
        OcflObject obj = factory.newObject()
                .withWriteFS(fsys);

        if (extManager != null) {
            obj.withExtensionManager(extManager);
        }

        try (Initializer initializer = obj.getInitializer()) {
            initializer.init(id, digest, null);
        }

        return obj;
    }

    // =========================================================================
    // Validation
    // =========================================================================

    /**
     * Validates the OCFL object at the given directory path.
     *
     * @param objectPath directory path of the OCFL object
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading the object fails
     */
    public static ValidationStatus validateObject(Path objectPath) throws IOException {
        return validateObject(objectPath, (ExtensionFactory) null, OcflLogger.nop());
    }

    /**
     * Validates the OCFL object at the given directory path with logging.
     *
     * @param objectPath directory path of the OCFL object
     * @param logger     target logger
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading the object fails
     */
    public static ValidationStatus validateObject(Path objectPath, OcflLogger logger) throws IOException {
        return validateObject(objectPath, (ExtensionFactory) null, logger);
    }

    /**
     * Validates the OCFL object at the given directory path using a custom extension factory and logger.
     *
     * @param objectPath directory path of the OCFL object
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading the object fails
     */
    public static ValidationStatus validateObject(Path objectPath, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath);
        return validateObject(fs, extFactory, logger);
    }

    /**
     * Validates the OCFL object in the given virtual filesystem with logging.
     *
     * @param objectFS virtual filesystem scoped to the object root
     * @param logger   target logger
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading or validation fails
     */
    public static ValidationStatus validateObject(ExtensionFileSystem objectFS, OcflLogger logger) throws IOException {
        return validateObject(objectFS, (ExtensionFactory) null, logger);
    }

    /**
     * Validates the OCFL object in the given virtual filesystem using a custom extension factory and logger.
     *
     * @param objectFS   virtual filesystem scoped to the object root
     * @param extFactory custom extension factory
     * @param logger     target logger
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading or validation fails
     */
    public static ValidationStatus validateObject(ExtensionFileSystem objectFS, ExtensionFactory extFactory, OcflLogger logger) throws IOException {
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        OcflObject obj = loadObject(objectFS, extFactory, logger);
        return validateObject(obj, logger);
    }

    /**
     * Validates the OCFL object at the given path with extension configuration parameters and logging.
     *
     * @param objectPath      directory path of the OCFL object
     * @param extensionParams optional extension configuration parameters map
     * @param logger          target logger
     * @return {@link ValidationStatus}
     * @throws IOException if reading the object fails
     */
    public static ValidationStatus validateObject(Path objectPath,
                                                 Map<String, String> extensionParams,
                                                 OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath);
        return validateObject(fs, extensionParams, logger);
    }

    /**
     * Validates the OCFL object in the given virtual filesystem.
     *
     * @param objectFS virtual filesystem scoped to the object root
     * @return {@link ValidationStatus} containing any discovered errors and warnings
     * @throws IOException if reading or validation fails
     */
    public static ValidationStatus validateObject(ExtensionFileSystem objectFS) throws IOException {
        return validateObject(objectFS, (ExtensionFactory) null, OcflLogger.nop());
    }

    /**
     * Validates the OCFL object in the given virtual filesystem.
     *
     * @param objectFS        virtual filesystem scoped to the object root
     * @param extensionParams optional extension configuration parameters map
     * @param logger          target logger
     * @return {@link ValidationStatus}
     * @throws IOException if reading or validation fails
     */
    public static ValidationStatus validateObject(ExtensionFileSystem objectFS,
                                                 Map<String, String> extensionParams,
                                                 OcflLogger logger) throws IOException {
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        OcflObject obj = loadObject(objectFS, extensionParams, logger);
        return validateObject(obj, logger);
    }

    /**
     * Validates an already loaded {@link OcflObject}.
     *
     * @param object loaded OCFL object
     * @return {@link ValidationStatus}
     * @throws IOException if validation fails
     */
    public static ValidationStatus validateObject(OcflObject object) throws IOException {
        return validateObject(object, OcflLogger.nop());
    }

    /**
     * Validates an already loaded {@link OcflObject} using the provided logger.
     *
     * @param object loaded OCFL object
     * @param logger target logger
     * @return {@link ValidationStatus}
     * @throws IOException if validation fails
     */
    public static ValidationStatus validateObject(OcflObject object, OcflLogger logger) throws IOException {
        Objects.requireNonNull(object, "object must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        try (Validator validator = object.getValidator()) {
            if (validator instanceof org.objectspace.gocfl.ocfl.object.impl.DefaultObjectValidator dov) {
                dov.withLogger(logger);
            }
            validator.validate();
        }
        return logger.getValidationStatus();
    }

    // =========================================================================
    // Extraction
    // =========================================================================

    /**
     * Extracts files from the head version of an OCFL object into a destination directory.
     *
     * @param objectPath path to the OCFL object directory
     * @param destPath   path to destination directory
     * @throws IOException if extraction fails
     */
    public static void extract(Path objectPath, Path destPath) throws IOException {
        extract(objectPath, destPath, VersionNumber.LATEST, false, "", OcflLogger.nop());
    }

    /**
     * Extracts files from an OCFL object directory into a destination directory for a specific version.
     *
     * @param objectPath path to the OCFL object directory
     * @param destPath   path to destination directory
     * @param version    target version (or null / {@link VersionNumber#LATEST} for head)
     * @throws IOException if extraction fails
     */
    public static void extract(Path objectPath, Path destPath, VersionNumber version) throws IOException {
        extract(objectPath, destPath, version, false, "", OcflLogger.nop());
    }

    /**
     * Extracts files from an OCFL object directory into a destination directory.
     *
     * @param objectPath   path to the OCFL object directory
     * @param destPath     path to destination directory
     * @param version      target version (or null / {@link VersionNumber#LATEST} for head)
     * @param withManifest whether to write manifest metadata
     * @param area         target content area (or null for default "content")
     * @param logger       target logger
     * @throws IOException if extraction fails
     */
    public static void extract(Path objectPath,
                               Path destPath,
                               VersionNumber version,
                               boolean withManifest,
                               String area,
                               OcflLogger logger) throws IOException {
        extract(objectPath, destPath, version, withManifest, area, null, logger);
    }

    /**
     * Extracts files from an OCFL object directory into a destination directory using a custom extension factory.
     *
     * @param objectPath   path to the OCFL object directory
     * @param destPath     path to destination directory
     * @param version      target version (or null / {@link VersionNumber#LATEST} for head)
     * @param withManifest whether to write manifest metadata
     * @param area         target content area (or null for default "content")
     * @param extFactory   custom extension factory
     * @param logger       target logger
     * @throws IOException if extraction fails
     */
    public static void extract(Path objectPath,
                               Path destPath,
                               VersionNumber version,
                               boolean withManifest,
                               String area,
                               ExtensionFactory extFactory,
                               OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        Objects.requireNonNull(destPath, "destPath must not be null");
        try (ExtensionFileSystem objectFS = ExtensionFileSystem.of(objectPath);
             ExtensionFileSystem destFS = ExtensionFileSystem.of(destPath)) {
            extract(objectFS, destFS, version, withManifest, area, extFactory, logger);
        }
    }

    /**
     * Extracts files from an OCFL object virtual filesystem into a destination directory for a specific version.
     *
     * @param objectFS virtual filesystem scoped to the OCFL object root
     * @param destPath path to destination directory
     * @param version  target version (or null / {@link VersionNumber#LATEST} for head)
     * @throws IOException if extraction fails
     */
    public static void extract(ExtensionFileSystem objectFS, Path destPath, VersionNumber version) throws IOException {
        try (ExtensionFileSystem destFS = ExtensionFileSystem.of(destPath)) {
            extract(objectFS, destFS, version, false, "", OcflLogger.nop());
        }
    }

    /**
     * Extracts files from an OCFL object virtual filesystem into a destination directory for the latest version.
     *
     * @param objectFS virtual filesystem scoped to the OCFL object root
     * @param destPath path to destination directory
     * @throws IOException if extraction fails
     */
    public static void extract(ExtensionFileSystem objectFS, Path destPath) throws IOException {
        extract(objectFS, destPath, VersionNumber.LATEST);
    }

    /**
     * Extracts files from an OCFL object virtual filesystem into a destination virtual filesystem.
     *
     * @param objectFS virtual filesystem scoped to the OCFL object root
     * @param destFS   destination virtual filesystem
     * @param version  target version (or null / {@link VersionNumber#LATEST} for head)
     * @throws IOException if extraction fails
     */
    public static void extract(ExtensionFileSystem objectFS,
                               ExtensionFileSystem destFS,
                               VersionNumber version) throws IOException {
        extract(objectFS, destFS, version, false, "", OcflLogger.nop());
    }

    /**
     * Extracts files from an OCFL object virtual filesystem into a destination virtual filesystem.
     *
     * @param objectFS     virtual filesystem scoped to the OCFL object root
     * @param destFS       destination virtual filesystem
     * @param version      target version (or null / {@link VersionNumber#LATEST} for head)
     * @param withManifest whether to write manifest metadata
     * @param area         target content area (or null for default "content")
     * @param logger       target logger
     * @throws IOException if extraction fails
     */
    public static void extract(ExtensionFileSystem objectFS,
                               ExtensionFileSystem destFS,
                               VersionNumber version,
                               boolean withManifest,
                               String area,
                               OcflLogger logger) throws IOException {
        extract(objectFS, destFS, version, withManifest, area, null, logger);
    }

    /**
     * Extracts files from an OCFL object virtual filesystem into a destination virtual filesystem with a custom extension factory.
     *
     * @param objectFS     virtual filesystem scoped to the OCFL object root
     * @param destFS       destination virtual filesystem
     * @param version      target version (or null / {@link VersionNumber#LATEST} for head)
     * @param withManifest whether to write manifest metadata
     * @param area         target content area (or null for default "content")
     * @param extFactory   custom extension factory
     * @param logger       target logger
     * @throws IOException if extraction fails
     */
    public static void extract(ExtensionFileSystem objectFS,
                               ExtensionFileSystem destFS,
                               VersionNumber version,
                               boolean withManifest,
                               String area,
                               ExtensionFactory extFactory,
                               OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectFS, "objectFS must not be null");
        Objects.requireNonNull(destFS, "destFS must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        if (version == null || !version.isValid()) {
            version = VersionNumber.LATEST;
        }

        logger.debug("Extracting object with version: %s", version);
        OcflObject obj = loadObject(objectFS, extFactory, logger);

        try (Extractor extractor = obj.getExtractor().withDestFS(destFS)) {
            extractor.extract(version, withManifest, area);
        }
        logger.debug("Extraction complete for version: %s", version);
    }

    // =========================================================================
    // Extracting Metadata
    // =========================================================================

    /**
     * Extracts flat and indexed metadata from an OCFL object directory.
     *
     * @param objectPath directory path of the OCFL object
     * @return {@link Metadata} object containing id, versions, and file mappings
     * @throws IOException if metadata extraction fails
     */
    public static Metadata extractMetadata(Path objectPath) throws IOException {
        return extractMetadata(objectPath, OcflLogger.nop());
    }

    /**
     * Extracts metadata from an OCFL object directory with logging.
     *
     * @param objectPath directory path of the OCFL object
     * @param logger     target logger
     * @return {@link Metadata}
     * @throws IOException if metadata extraction fails
     */
    public static Metadata extractMetadata(Path objectPath, OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectPath, "objectPath must not be null");
        try (ExtensionFileSystem fs = ExtensionFileSystem.of(objectPath)) {
            return extractMetadata(fs, logger);
        }
    }

    /**
     * Extracts metadata from an OCFL object virtual filesystem.
     *
     * @param objectFS virtual filesystem scoped to the OCFL object root
     * @return {@link Metadata}
     * @throws IOException if metadata extraction fails
     */
    public static Metadata extractMetadata(ExtensionFileSystem objectFS) throws IOException {
        return extractMetadata(objectFS, OcflLogger.nop());
    }

    /**
     * Extracts metadata from an OCFL object virtual filesystem.
     *
     * @param objectFS virtual filesystem scoped to the OCFL object root
     * @param logger   target logger
     * @return {@link Metadata}
     * @throws IOException if metadata extraction fails
     */
    public static Metadata extractMetadata(ExtensionFileSystem objectFS, OcflLogger logger) throws IOException {
        Objects.requireNonNull(objectFS, "objectFS must not be null");
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        logger.debug("Extracting metadata from object at '%s'", objectFS.getRootPath());
        OcflObject obj = loadObject(objectFS, logger);
        try (Extractor extractor = obj.getExtractor().withDestFS(null)) {
            return extractor.getMetadata();
        }
    }

    // =========================================================================
    // Extension Manager Setup
    // =========================================================================

    /**
     * Sets up an {@link ExtensionFactory} and loads an {@link ExtensionManager} from the given configuration directory.
     *
     * @param params            extension configuration parameters
     * @param extensionConfigFS filesystem containing extension configurations
     * @param logger            target logger
     * @return initialized {@link ExtensionManager}
     * @throws IOException if extension loading fails
     */
    public static ExtensionManager setupExtensionManager(Map<String, String> params,
                                                        ExtensionFileSystem extensionConfigFS,
                                                        OcflLogger logger) throws IOException {
        if (logger == null) {
            logger = OcflLogger.nop();
        }
        ExtensionFactory factory = ExtensionFactory.create(params != null ? params : Map.of(), logger);
        if (extensionConfigFS != null) {
            return factory.loadExtensionManager(extensionConfigFS);
        }
        return null;
    }

    // =========================================================================
    // Factory & Logger Shortcuts
    // =========================================================================

    /**
     * Creates an {@link OcflLogger} wrapping a standard SLF4J {@link Logger}.
     *
     * @param baseLogger SLF4J logger
     * @return configured {@link OcflLogger}
     */
    public static OcflLogger createLogger(Logger baseLogger) {
        return OcflLogger.of(baseLogger);
    }

    /**
     * Creates a unified {@link FactoryObject} for the given OCFL specification version.
     *
     * @param version OCFL version
     * @return factory instance
     */
    public static FactoryObject createObjectFactory(OcflVersion version) {
        return OcflFactory.createObjectFactory(version);
    }

    /**
     * Creates a unified {@link FactoryStorageRoot} for the given OCFL specification version.
     *
     * @param version OCFL version
     * @return factory instance
     */
    public static FactoryStorageRoot createStorageRootFactory(OcflVersion version) {
        return OcflFactory.createStorageRootFactory(version);
    }

    // =========================================================================
    // OcflRepository Helpers (High-Level Developer Experience)
    // =========================================================================

    /**
     * Creates a high-level {@link OcflRepository} wrapping an existing {@link StorageRoot}.
     *
     * @param storageRoot storage root instance
     * @return repository instance
     */
    public static OcflRepository repository(StorageRoot storageRoot) {
        return OcflRepository.of(storageRoot);
    }

    /**
     * Loads a high-level {@link OcflRepository} from the given local storage root path.
     *
     * @param storageRootPath path to the storage root directory
     * @return repository instance
     * @throws IOException if loading fails
     */
    public static OcflRepository repository(Path storageRootPath) throws IOException {
        return OcflRepository.of(storageRootPath);
    }

    /**
     * Initializes a new OCFL storage root and returns a high-level {@link OcflRepository} for it.
     *
     * @param storageRootPath directory path where the storage root will be created
     * @param version         OCFL version
     * @param digestAlgorithm default digest algorithm
     * @return repository instance
     * @throws IOException if initialization fails
     */
    public static OcflRepository createRepository(Path storageRootPath,
                                                 OcflVersion version,
                                                 DigestAlgorithm digestAlgorithm) throws IOException {
        StorageRoot root = initStorageRoot(storageRootPath, version, digestAlgorithm);
        return OcflRepository.of(root);
    }

    /**
     * Initializes a new OCFL storage root in a virtual filesystem and returns a high-level {@link OcflRepository} for it.
     *
     * @param storageRootFS   virtual filesystem
     * @param version         OCFL version
     * @param digestAlgorithm default digest algorithm
     * @return repository instance
     * @throws IOException if initialization fails
     */
    public static OcflRepository createRepository(ExtensionFileSystem storageRootFS,
                                                 OcflVersion version,
                                                 DigestAlgorithm digestAlgorithm) throws IOException {
        StorageRoot root = initStorageRoot(storageRootFS, version, digestAlgorithm);
        return OcflRepository.of(root);
    }

    /**
     * Creates an in-memory {@link org.objectspace.gocfl.ocfl.lock.ObjectLock} suitable for single-node / JVM-local concurrency.
     *
     * @return in-memory object lock
     */
    public static org.objectspace.gocfl.ocfl.lock.ObjectLock inMemoryLock() {
        return org.objectspace.gocfl.ocfl.lock.ObjectLock.inMemory();
    }

    /**
     * Creates a builder for a database-backed distributed {@link org.objectspace.gocfl.ocfl.lock.DbObjectLock}.
     *
     * @param dataSource the SQL DataSource
     * @return builder instance
     */
    public static org.objectspace.gocfl.ocfl.lock.DbObjectLock.Builder dbLock(javax.sql.DataSource dataSource) {
        return org.objectspace.gocfl.ocfl.lock.ObjectLock.db(dataSource);
    }

    /**
     * Creates a builder for a Redis distributed {@link org.objectspace.gocfl.ocfl.lock.RedisObjectLock}.
     *
     * @param host Redis server hostname
     * @param port Redis server port
     * @return builder instance
     */
    public static org.objectspace.gocfl.ocfl.lock.RedisObjectLock.Builder redisLock(String host, int port) {
        return org.objectspace.gocfl.ocfl.lock.ObjectLock.redis(host, port);
    }

    /**
     * Creates a builder for a Redis distributed {@link org.objectspace.gocfl.ocfl.lock.RedisObjectLock} with a custom adapter.
     *
     * @param adapter modular Redis client adapter
     * @return builder instance
     */
    public static org.objectspace.gocfl.ocfl.lock.RedisObjectLock.Builder redisLock(org.objectspace.gocfl.ocfl.lock.RedisClientAdapter adapter) {
        return org.objectspace.gocfl.ocfl.lock.ObjectLock.redis(adapter);
    }

    /**
     * Creates an in-memory {@link InventoryCache} with default capacity and TTL.
     *
     * @return in-memory inventory cache
     */
    public static InventoryCache inMemoryCache() {
        return InventoryCache.inMemory();
    }

    /**
     * Creates an in-memory {@link ObjectMetadataStore}.
     *
     * @return in-memory object metadata store
     */
    public static ObjectMetadataStore inMemoryMetadataStore() {
        return ObjectMetadataStore.inMemory();
    }

    /**
     * Creates a database-backed {@link ObjectMetadataStore}.
     *
     * @param dataSource SQL DataSource
     * @return database metadata store
     */
    public static ObjectMetadataStore dbMetadataStore(javax.sql.DataSource dataSource) {
        return ObjectMetadataStore.database(dataSource);
    }
}
