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
package org.objectspace.gocfl.cli.cmd;

import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.filesystem.VirtualFileSystem;
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.ConfigLoader;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.fs.CliPathResolver;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Picocli command for creating a new OCFL storage root with initial content of one object.
 *
 * <p>Initializes an empty OCFL storage root and ingests the contents of a source directory
 * as the initial version of a new OCFL object. This command is a combined operation of
 * {@link InitCommand} and {@link AddCommand}.</p>
 *
 * <p>Supports local file system paths and S3 storage URIs ({@code s3://bucket/path}) for both
 * the storage root and the source directory.</p>
 *
 * <p>Corresponds to the {@code gocfl create} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "create",
        description = "Creates a new OCFL storage root and ingests an initial object (combines init and add)"
)
public class CreateCommand implements Callable<Integer> {

    @ParentCommand
    private GocflCli root;

    @Spec
    private CommandSpec spec;

    @Option(
            names = {"--help", "-h"},
            usageHelp = true,
            description = "Show this help message and exit."
    )
    private boolean helpRequested;

    @Parameters(
            index = "0",
            description = "Path or URI to the new OCFL storage root directory (e.g. /data/ocfl, s3://my-bucket/root, vfs:/archive/root)",
            paramLabel = "<storage-root>"
    )
    private String storageRootPath;

    @Parameters(
            index = "1",
            description = "Path or URI to the source folder containing files to add",
            paramLabel = "<source-path>"
    )
    private String sourcePath;

    @Option(
            names = {"--object-id", "-i"},
            required = true,
            description = "Object ID for the new OCFL object (required)",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--message", "-m"},
            description = "Commit message for the new object version",
            paramLabel = "<message>"
    )
    private String message;

    @Option(
            names = {"--user-name", "-u"},
            description = "User name for the new object version",
            paramLabel = "<name>"
    )
    private String userName;

    @Option(
            names = {"--user-address", "-a"},
            description = "User address (email or URI) for the new object version",
            paramLabel = "<address>"
    )
    private String userAddress;

    @Option(
            names = {"--ocfl-version", "-v"},
            description = "OCFL specification version for new storage root (1.0, 1.1; default: 1.1)"
    )
    private String ocflVersion;

    @Option(
            names = {"--digest", "-d"},
            description = "Digest algorithm for OCFL checksums (sha512, sha256, blake2b-512)"
    )
    private String digest;

    @Option(
            names = {"--fixity", "-f"},
            description = "Comma-separated list of digest algorithms for fixity (e.g. sha256,md5)",
            paramLabel = "<algorithms>"
    )
    private String fixity;

    @Option(
            names = {"--default-storageroot-extensions"},
            description = "Folder with initial extension configurations for new OCFL Storage Root",
            paramLabel = "<folder>"
    )
    private Path defaultStorageRootExtensions;

    @Option(
            names = {"--default-object-extensions"},
            description = "Folder with initial extension configurations for new OCFL objects",
            paramLabel = "<folder>"
    )
    private Path defaultObjectExtensions;

    @Option(
            names = {"--deduplicate"},
            description = "Check and deduplicate files with identical checksums"
    )
    private Boolean deduplicate;

    @Option(
            names = {"--no-compress"},
            description = "Do not compress data in zip file",
            defaultValue = "false"
    )
    private boolean noCompress;

    @Option(
            names = {"--quiet", "-q"},
            description = "Suppress informative console output",
            defaultValue = "false"
    )
    private boolean quiet;

    @Override
    public Integer call() {
        if (storageRootPath == null || storageRootPath.isBlank()) {
            System.err.println("Error: Missing required parameter <storage-root>");
            return 1;
        }
        if (sourcePath == null || sourcePath.isBlank()) {
            System.err.println("Error: Missing required parameter <source-path>");
            return 1;
        }
        if (objectId == null || objectId.isBlank()) {
            System.err.println("Error: Missing required option '--object-id'");
            return 1;
        }

        // Load TOML configuration + global CLI overrides
        GocflConfig config = CliCommandSupport.loadConfig(root);

        // 1. Resolve OCFL Version
        String effectiveVersionStr = ocflVersion != null && !ocflVersion.isBlank()
                ? ocflVersion
                : config.getInit().getOcflVersion();
        if (effectiveVersionStr == null || effectiveVersionStr.isBlank()) {
            effectiveVersionStr = "1.1";
        }

        OcflVersion version;
        try {
            version = OcflVersion.from(effectiveVersionStr);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid OCFL version '" + effectiveVersionStr + "'. Supported versions: 1.0, 1.1, 2.0");
            return 1;
        }

        // 2. Resolve Primary Digest Algorithm
        String effectiveDigestStr = digest != null && !digest.isBlank()
                ? digest
                : (config.getInit().getDigest() != null && !config.getInit().getDigest().isBlank()
                ? config.getInit().getDigest()
                : config.getAdd().getDigest());
        if (effectiveDigestStr == null || effectiveDigestStr.isBlank()) {
            effectiveDigestStr = "sha512";
        }

        DigestAlgorithm primaryDigest;
        try {
            primaryDigest = DigestAlgorithm.from(effectiveDigestStr);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid digest algorithm '" + effectiveDigestStr + "'. Supported algorithms include sha512, sha256, md5, sha1, blake2b-512");
            return 1;
        }

        // 3. Resolve Fixity algorithms
        List<DigestAlgorithm> fixityAlgs = new ArrayList<>();
        if (fixity != null && !fixity.isBlank()) {
            for (String f : fixity.split(",")) {
                String trimmed = f.trim();
                if (!trimmed.isEmpty()) {
                    try {
                        fixityAlgs.add(DigestAlgorithm.from(trimmed));
                    } catch (IllegalArgumentException e) {
                        System.err.println("Error: Invalid fixity algorithm '" + trimmed + "': " + e.getMessage());
                        return 1;
                    }
                }
            }
        } else if (config.getAdd().getFixity() != null && !config.getAdd().getFixity().isEmpty()) {
            for (String f : config.getAdd().getFixity()) {
                String trimmed = f.trim();
                if (!trimmed.isEmpty()) {
                    try {
                        fixityAlgs.add(DigestAlgorithm.from(trimmed));
                    } catch (IllegalArgumentException e) {
                        System.err.println("Error: Invalid fixity algorithm from config '" + trimmed + "': " + e.getMessage());
                        return 1;
                    }
                }
            }
        }

        // 4. Resolve default extension folders
        Path effectiveStorageRootExtensions = defaultStorageRootExtensions;
        if (effectiveStorageRootExtensions == null && config.getInit().getStorageRootExtensionFolder() != null
                && !config.getInit().getStorageRootExtensionFolder().isBlank()) {
            effectiveStorageRootExtensions = ConfigLoader.resolvePath(config.getInit().getStorageRootExtensionFolder());
        }

        Path effectiveObjectExtensions = defaultObjectExtensions;
        if (effectiveObjectExtensions == null && config.getAdd().getObjectExtensionFolder() != null
                && !config.getAdd().getObjectExtensionFolder().isBlank()) {
            effectiveObjectExtensions = ConfigLoader.resolvePath(config.getAdd().getObjectExtensionFolder());
        }

        // 5. Resolve user metadata, message, deduplicate
        String effectiveMessage = message != null && !message.isBlank()
                ? message
                : config.getAdd().getMessage();
        if (effectiveMessage == null || effectiveMessage.isBlank()) {
            effectiveMessage = "initial commit";
        }

        String effectiveUserName = userName != null && !userName.isBlank()
                ? userName
                : (config.getAdd().getUser() != null ? config.getAdd().getUser().getName() : "unknown user");
        if (effectiveUserName == null || effectiveUserName.isBlank()) {
            effectiveUserName = "unknown user";
        }

        String effectiveUserAddress = userAddress != null && !userAddress.isBlank()
                ? userAddress
                : (config.getAdd().getUser() != null ? config.getAdd().getUser().getAddress() : "https://github.com/ocfl-archive/gocfl");
        if (effectiveUserAddress == null || effectiveUserAddress.isBlank()) {
            effectiveUserAddress = "https://github.com/ocfl-archive/gocfl";
        }

        boolean effectiveDeduplicate = deduplicate != null
                ? deduplicate
                : config.getAdd().isDeduplicate();

        // 6. Validate local target directory emptiness if local path
        if (!CliPathResolver.isS3Uri(storageRootPath) && !CliPathResolver.isVfsUri(storageRootPath)) {
            Path resolvedStorageRoot;
            try {
                resolvedStorageRoot = CliPathResolver.resolvePath(storageRootPath, CliCommandSupport.effectiveS3Config(config));
            } catch (Exception e) {
                System.err.println("Error resolving storage root path '" + storageRootPath + "': " + e.getMessage());
                return 1;
            }
            try {
                if (Files.exists(resolvedStorageRoot)) {
                    if (!Files.isDirectory(resolvedStorageRoot)) {
                        System.err.println("Error: Target path exists and is not a directory: " + storageRootPath);
                        return 1;
                    }
                    try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(resolvedStorageRoot)) {
                        if (dirStream.iterator().hasNext()) {
                            System.err.println("Error: Target directory is not empty: " + storageRootPath);
                            return 1;
                        }
                    }
                } else {
                    Files.createDirectories(resolvedStorageRoot);
                }
            } catch (IOException e) {
                System.err.println("Error preparing storage root directory '" + storageRootPath + "': " + e.getMessage());
                return 1;
            }
        }

        // Setup Logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(CreateCommand.class), version);

        // 7. Setup Extension Factory
        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "create");
        ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
        if (effectiveStorageRootExtensions != null) {
            if (Files.isDirectory(effectiveStorageRootExtensions)) {
                try {
                    loadStorageRootExtensionsFromFolder(factory, effectiveStorageRootExtensions);
                } catch (IOException e) {
                    System.err.println("Error loading storage root default extensions: " + e.getMessage());
                    return 1;
                }
            } else {
                System.err.println("Warning: Default storage root extensions directory does not exist: " + effectiveStorageRootExtensions);
            }
        }

        if (effectiveObjectExtensions != null) {
            if (Files.isDirectory(effectiveObjectExtensions)) {
                try {
                    loadObjectExtensionsFromFolder(factory, effectiveObjectExtensions);
                } catch (IOException e) {
                    System.err.println("Error loading default object extensions: " + e.getMessage());
                    return 1;
                }
            } else {
                System.err.println("Warning: Default object extensions directory does not exist: " + effectiveObjectExtensions);
            }
        }

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             WritableFileSystem rootFS = CliCommandSupport.openWritable(storageRootPath, config, vfs, true)) {

            // 8. Initialize Storage Root
            StorageRoot storageRoot;
            if (effectiveStorageRootExtensions != null && Files.isDirectory(effectiveStorageRootExtensions)) {
                FactoryStorageRoot srFactory = OcflFactory.createStorageRootFactory(version, factory, logger);
                storageRoot = srFactory.newStorageRoot()
                        .withWriteFS(rootFS)
                        .withReadFS(rootFS)
                        .withDigestAlgorithm(primaryDigest);
                storageRoot.getInitializer().init();
            } else {
                storageRoot = Ocfl.initStorageRoot(rootFS, version, primaryDigest, extParams, null, logger);
            }

            // 9. Resolve Object path
            String relFolder = storageRoot.idToFolder(objectId);

            // 10. Initialize Object
            ReadOnlyFileSystem subObj = rootFS.subCreate(relFolder);
            if (!(subObj instanceof WritableFileSystem objFS)) {
                System.err.println("Error: Object filesystem is not writable for '" + relFolder + "'");
                return 1;
            }
            try (WritableFileSystem writableObjFS = objFS) {
                OcflObject object = Ocfl.initObject(
                        writableObjFS,
                        objectId,
                        storageRoot.getVersion(),
                        primaryDigest,
                        factory,
                        logger
                );

                // 11. Write Version v1
                try (VersionWriter writer = object.startUpdate(effectiveMessage, effectiveUserName, effectiveUserAddress)) {
                    if (!fixityAlgs.isEmpty()) {
                        writer.withFixity(fixityAlgs);
                    }
                    if (!CliPathResolver.isS3Uri(sourcePath) && !CliPathResolver.isVfsUri(sourcePath)) {
                        Path localSource = CliPathResolver.resolvePath(sourcePath, CliCommandSupport.effectiveS3Config(config));
                        if (!Files.exists(localSource)) {
                            System.err.println("Error: Source path does not exist: " + sourcePath);
                            return 1;
                        }
                        if (Files.isDirectory(localSource)) {
                            try (ReadOnlyFileSystem srcFS = FileSystemUtils.openLocal(localSource, true)) {
                                writer.addFolder(srcFS, effectiveDeduplicate, "");
                            }
                        } else {
                            Path parent = localSource.getParent() != null ? localSource.getParent() : Path.of(".");
                            try (ReadOnlyFileSystem srcFS = FileSystemUtils.openLocal(parent, true)) {
                                writer.addFile(srcFS, localSource.getFileName().toString(), effectiveDeduplicate, "", false, false);
                            }
                        }
                    } else {
                        try (ReadOnlyFileSystem srcFS = CliCommandSupport.openReadOnly(sourcePath, config, vfs)) {
                            writer.addFolder(srcFS, effectiveDeduplicate, "");
                        }
                    }
                }
            }

            if (!quiet) {
                System.out.println("Initialized empty OCFL Storage Root at: " + CliCommandSupport.displayPath(storageRootPath));
                System.out.println("Successfully created object '" + objectId + "' (version v1) in storage root.");
            }

            return 0;
        } catch (Exception e) {
            System.err.println("Error creating storage root/object at '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }
    }

    private void loadStorageRootExtensionsFromFolder(ExtensionFactory extFactory, Path folder) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    Path configJson = entry.resolve("config.json");
                    if (Files.exists(configJson)) {
                        String json = Files.readString(configJson);
                        ReadOnlyFileSystem extFS = FileSystemUtils.openLocal(entry, true);
                        Extension ext = extFactory.loadExtensionData(json, extFS);
                        if (ext != null) {
                            extFactory.addStorageRootDefaultExtension(ext);
                        }
                    }
                }
            }
        }
    }

    private void loadObjectExtensionsFromFolder(ExtensionFactory extFactory, Path folder) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder)) {
            for (Path entry : stream) {
                if (Files.isDirectory(entry)) {
                    Path configJson = entry.resolve("config.json");
                    if (Files.exists(configJson)) {
                        String json = Files.readString(configJson);
                        ReadOnlyFileSystem extFS = FileSystemUtils.openLocal(entry, true);
                        Extension ext = extFactory.loadExtensionData(json, extFS);
                        if (ext != null) {
                            extFactory.addObjectDefaultExtension(ext);
                        }
                    }
                }
            }
        }
    }

    public Path getStorageRootPath() {
        return storageRootPath != null ? CliPathResolver.resolvePath(storageRootPath) : null;
    }

    public String getRawStorageRootPath() {
        return storageRootPath;
    }

    public void setStorageRootPath(Path storageRootPath) {
        this.storageRootPath = storageRootPath != null ? storageRootPath.toString() : null;
    }

    public void setStorageRootPath(String storageRootPath) {
        this.storageRootPath = storageRootPath;
    }

    public Path getSourcePath() {
        return sourcePath != null ? CliPathResolver.resolvePath(sourcePath) : null;
    }

    public String getRawSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(Path sourcePath) {
        this.sourcePath = sourcePath != null ? sourcePath.toString() : null;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public String getObjectId() {
        return objectId;
    }

    public void setObjectId(String objectId) {
        this.objectId = objectId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserAddress() {
        return userAddress;
    }

    public void setUserAddress(String userAddress) {
        this.userAddress = userAddress;
    }

    public String getOcflVersion() {
        return ocflVersion;
    }

    public void setOcflVersion(String ocflVersion) {
        this.ocflVersion = ocflVersion;
    }

    public String getDigest() {
        return digest;
    }

    public void setDigest(String digest) {
        this.digest = digest;
    }

    public String getFixity() {
        return fixity;
    }

    public void setFixity(String fixity) {
        this.fixity = fixity;
    }

    public Path getDefaultStorageRootExtensions() {
        return defaultStorageRootExtensions;
    }

    public void setDefaultStorageRootExtensions(Path defaultStorageRootExtensions) {
        this.defaultStorageRootExtensions = defaultStorageRootExtensions;
    }

    public Path getDefaultObjectExtensions() {
        return defaultObjectExtensions;
    }

    public void setDefaultObjectExtensions(Path defaultObjectExtensions) {
        this.defaultObjectExtensions = defaultObjectExtensions;
    }

    public Boolean getDeduplicate() {
        return deduplicate;
    }

    public void setDeduplicate(Boolean deduplicate) {
        this.deduplicate = deduplicate;
    }

    public boolean isNoCompress() {
        return noCompress;
    }

    public void setNoCompress(boolean noCompress) {
        this.noCompress = noCompress;
    }

    public boolean isQuiet() {
        return quiet;
    }

    public void setQuiet(boolean quiet) {
        this.quiet = quiet;
    }

    public String getS3Endpoint() {
        return root != null ? root.getS3Endpoint() : null;
    }

    public String getS3Region() {
        return root != null ? root.getS3Region() : null;
    }

    public String getS3AccessKeyId() {
        return root != null ? root.getS3AccessKeyId() : null;
    }

    public String getS3SecretAccessKey() {
        return root != null ? root.getS3SecretAccessKey() : null;
    }

    public Path getConfigFile() {
        return root != null ? root.getConfigFile() : null;
    }
}
