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
package org.gocfl.cli.cmd;

import org.gocfl.cli.config.ConfigLoader;
import org.gocfl.cli.config.GocflConfig;
import org.gocfl.extensions.GocflExtensions;
import org.gocfl.ocfl.Ocfl;
import org.gocfl.ocfl.extension.Extension;
import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.gocfl.ocfl.inventory.DigestAlgorithm;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.object.OcflObject;
import org.gocfl.ocfl.object.VersionWriter;
import org.gocfl.ocfl.storageroot.StorageRoot;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Picocli command for adding a new OCFL object to an existing storage root.
 *
 * <p>Opens an existing OCFL storage root and creates a new object with an initial
 * version (v1) containing the files from the specified source folder.</p>
 *
 * <p>Corresponds to the {@code gocfl add} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "add",
        description = "Adds a new object to an existing OCFL storage root",
        mixinStandardHelpOptions = true
)
public class AddCommand implements Callable<Integer> {

    @Parameters(
            index = "0",
            description = "Path to the OCFL storage root directory",
            paramLabel = "<storage-root>"
    )
    private Path storageRootPath;

    @Parameters(
            index = "1",
            description = "Path to the source folder containing files to add",
            paramLabel = "<source-path>"
    )
    private Path sourcePath;

    @Option(
            names = {"--config", "-c"},
            description = "Path to TOML configuration file",
            paramLabel = "<file>"
    )
    private Path configFile;

    @Option(
            names = {"--object-id", "-i"},
            required = true,
            description = "Object ID for the new OCFL object",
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
            names = {"--fixity", "-f"},
            description = "Comma-separated list of digest algorithms for fixity (e.g. sha256,md5)",
            paramLabel = "<algorithms>"
    )
    private String fixity;

    @Option(
            names = {"--digest", "-d"},
            description = "Digest algorithm for OCFL checksums (sha512, sha256, blake2b-512)"
    )
    private String digest;

    @Option(
            names = {"--deduplicate"},
            description = "Check and deduplicate files with identical checksums"
    )
    private Boolean deduplicate;

    @Option(
            names = {"--default-object-extensions"},
            description = "Folder with initial extension configurations for new OCFL objects",
            paramLabel = "<folder>"
    )
    private Path defaultObjectExtensions;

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
        if (storageRootPath == null) {
            System.err.println("Error: Missing required parameter <storage-root>");
            return 1;
        }
        if (sourcePath == null) {
            System.err.println("Error: Missing required parameter <source-path>");
            return 1;
        }
        if (!Files.exists(storageRootPath)) {
            System.err.println("Error: Storage root directory does not exist: " + storageRootPath);
            return 1;
        }
        if (!Files.exists(sourcePath)) {
            System.err.println("Error: Source path does not exist: " + sourcePath);
            return 1;
        }

        // Load TOML configuration
        GocflConfig config = ConfigLoader.loadConfig(configFile);

        // Resolve user metadata and message (CLI overrides TOML config)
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

        // Resolve default object extensions folder
        Path effectiveObjectExtensions = defaultObjectExtensions;
        if (effectiveObjectExtensions == null && config.getAdd().getObjectExtensionFolder() != null
                && !config.getAdd().getObjectExtensionFolder().isBlank()) {
            effectiveObjectExtensions = ConfigLoader.resolvePath(config.getAdd().getObjectExtensionFolder());
        }

        // Setup logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(AddCommand.class));

        if (!quiet) {
            System.out.println("Opening storage root at: " + storageRootPath.toAbsolutePath());
        }

        // 1. Setup Extension Factory
        ExtensionFactory factory = GocflExtensions.createFactory();
        if (effectiveObjectExtensions != null) {
            if (Files.isDirectory(effectiveObjectExtensions)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(effectiveObjectExtensions)) {
                    for (Path extDir : stream) {
                        if (Files.isDirectory(extDir)) {
                            Path configFile = extDir.resolve("config.json");
                            if (Files.exists(configFile)) {
                                String json = Files.readString(configFile);
                                Extension ext = factory.loadExtensionData(json, ExtensionFileSystem.of(extDir));
                                if (ext != null) {
                                    factory.addObjectDefaultExtension(ext);
                                }
                            }
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Error loading default object extensions: " + e.getMessage());
                    return 1;
                }
            } else {
                System.err.println("Warning: Default object extensions directory does not exist: " + effectiveObjectExtensions);
            }
        }

        // 2. Load storage root
        StorageRoot storageRoot;
        try {
            storageRoot = Ocfl.loadStorageRoot(storageRootPath, factory, logger);
        } catch (Exception e) {
            System.err.println("Error opening storage root at '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }

        // 3. Check if object already exists
        try {
            if (storageRoot.objectExists(objectId)) {
                System.err.println("Error: Object '" + objectId + "' already exists in storage root");
                return 1;
            }
        } catch (IOException e) {
            System.err.println("Error checking object existence for '" + objectId + "': " + e.getMessage());
            return 1;
        }

        // 4. Resolve object folder path
        String relFolder;
        try {
            relFolder = storageRoot.idToFolder(objectId);
        } catch (IOException e) {
            System.err.println("Error resolving folder path for object '" + objectId + "': " + e.getMessage());
            return 1;
        }
        Path objFullPath = storageRootPath.resolve(relFolder);

        // 5. Parse Digest & Fixity algorithms
        DigestAlgorithm primaryDigest;
        try {
            if (digest != null && !digest.isBlank()) {
                primaryDigest = DigestAlgorithm.from(digest);
            } else if (storageRoot.getDigest() != null) {
                primaryDigest = storageRoot.getDigest();
            } else if (config.getAdd().getDigest() != null && !config.getAdd().getDigest().isBlank()) {
                primaryDigest = DigestAlgorithm.from(config.getAdd().getDigest());
            } else {
                primaryDigest = DigestAlgorithm.SHA512;
            }
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid digest algorithm: " + e.getMessage());
            return 1;
        }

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

        // 6. Initialize Object
        OcflObject object;
        try {
            object = Ocfl.initObject(
                    objFullPath,
                    objectId,
                    storageRoot.getVersion(),
                    primaryDigest,
                    factory,
                    logger
            );
        } catch (Exception e) {
            System.err.println("Error initializing object '" + objectId + "' at '" + objFullPath + "': " + e.getMessage());
            return 1;
        }

        // 7. Write new Version v1
        try (VersionWriter writer = object.startUpdate(effectiveMessage, effectiveUserName, effectiveUserAddress)) {
            if (!fixityAlgs.isEmpty()) {
                writer.withFixity(fixityAlgs);
            }
            if (Files.isDirectory(sourcePath)) {
                writer.addFolder(ExtensionFileSystem.of(sourcePath), effectiveDeduplicate, "");
            } else {
                Path parent = sourcePath.getParent() != null ? sourcePath.getParent() : Path.of(".");
                writer.addFile(ExtensionFileSystem.of(parent), sourcePath.getFileName().toString(), effectiveDeduplicate, "", false, false);
            }
        } catch (Exception e) {
            System.err.println("Error adding files to object '" + objectId + "': " + e.getMessage());
            return 1;
        }

        if (!quiet) {
            System.out.println("Successfully added object '" + objectId + "' (version v1) to storage root.");
        }
        return 0;
    }
}
