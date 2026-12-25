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
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.object.VersionWriter;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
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
 * Picocli command for updating an existing OCFL object in an existing storage root.
 *
 * <p>Opens an existing OCFL storage root and creates a new version for an existing object
 * by ingesting updated files from a source directory or single file.</p>
 *
 * <p>Supports local file system paths and S3 storage URIs ({@code s3://bucket/path}) for both
 * the storage root and the source directory.</p>
 *
 * <p>Corresponds to the {@code gocfl update} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "update",
        description = "Updates an existing object in an OCFL storage root with a new version"
)
public class UpdateCommand implements Callable<Integer> {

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
            description = "Path or URI to the OCFL storage root directory (e.g. /data/ocfl, s3://my-bucket/root, vfs:/archive/root)",
            paramLabel = "<storage-root>"
    )
    private String storageRootPath;

    @Parameters(
            index = "1",
            description = "Path or URI to the source folder containing files for the new version",
            paramLabel = "<source-path>"
    )
    private String sourcePath;

    @Option(
            names = {"--object-id", "-i"},
            required = true,
            description = "Object ID of the existing OCFL object to update (required)",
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
            names = {"--digest", "-d"},
            description = "Digest algorithm for OCFL checksums (e.g. sha512, sha256)"
    )
    private String digest;

    @Option(
            names = {"--fixity", "-f"},
            description = "Comma-separated list of digest algorithms for fixity (e.g. sha256,md5)",
            paramLabel = "<algorithms>"
    )
    private String fixity;

    @Option(
            names = {"--deduplicate"},
            description = "Check and deduplicate files with identical checksums"
    )
    private Boolean deduplicate;

    @Option(
            names = {"--echo"},
            description = "Update strategy 'echo' (reflects deletions; if not set, update strategy is 'contribute')"
    )
    private Boolean echo;

    @Option(
            names = {"--no-compress"},
            description = "Do not compress data in zip file",
            defaultValue = "false"
    )
    private boolean noCompress;

    @Option(
            names = {"--default-object-extensions"},
            description = "Folder with initial extension configurations for OCFL objects",
            paramLabel = "<folder>"
    )
    private Path defaultObjectExtensions;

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

        // Resolve user metadata, message, deduplicate, echo
        String effectiveMessage = message != null && !message.isBlank()
                ? message
                : config.getUpdate().getMessage();
        if (effectiveMessage == null || effectiveMessage.isBlank()) {
            effectiveMessage = "update";
        }

        String effectiveUserName = userName != null && !userName.isBlank()
                ? userName
                : (config.getUpdate().getUser() != null ? config.getUpdate().getUser().getName() : "unknown user");
        if (effectiveUserName == null || effectiveUserName.isBlank()) {
            effectiveUserName = "unknown user";
        }

        String effectiveUserAddress = userAddress != null && !userAddress.isBlank()
                ? userAddress
                : (config.getUpdate().getUser() != null ? config.getUpdate().getUser().getAddress() : "https://github.com/ocfl-archive/gocfl");
        if (effectiveUserAddress == null || effectiveUserAddress.isBlank()) {
            effectiveUserAddress = "https://github.com/ocfl-archive/gocfl";
        }

        boolean effectiveDeduplicate = deduplicate != null
                ? deduplicate
                : config.getUpdate().isDeduplicate();

        boolean effectiveEcho = echo != null
                ? echo
                : config.getUpdate().isEcho();

        // Resolve default object extensions folder
        Path effectiveObjectExtensions = defaultObjectExtensions;
        if (effectiveObjectExtensions == null && config.getAdd().getObjectExtensionFolder() != null
                && !config.getAdd().getObjectExtensionFolder().isBlank()) {
            effectiveObjectExtensions = ConfigLoader.resolvePath(config.getAdd().getObjectExtensionFolder());
        }

        // Resolve fixity algorithms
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

        // Setup logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(UpdateCommand.class));

        if (!quiet) {
            System.out.println("Opening storage root at: " + CliCommandSupport.displayPath(storageRootPath));
        }

        // 1. Setup Extension Factory
        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "update");
        ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
        if (effectiveObjectExtensions != null) {
            if (Files.isDirectory(effectiveObjectExtensions)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(effectiveObjectExtensions)) {
                    for (Path extDir : stream) {
                        if (Files.isDirectory(extDir)) {
                            Path extConfigFile = extDir.resolve("config.json");
                            if (Files.exists(extConfigFile)) {
                                String json = Files.readString(extConfigFile);
                                Extension ext = factory.loadExtensionData(json, FileSystemUtils.openLocal(extDir, true));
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

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             WritableFileSystem rootFS = CliCommandSupport.openWritable(storageRootPath, config, vfs, false)) {

            // 2. Load storage root
            StorageRoot storageRoot;
            try {
                storageRoot = Ocfl.loadStorageRoot(rootFS, factory, logger);
            } catch (Exception e) {
                System.err.println("Error opening storage root at '" + storageRootPath + "': " + e.getMessage());
                return 1;
            }

            // 3. Check if object exists
            if (!storageRoot.objectExists(objectId)) {
                System.err.println("Error: Object '" + objectId + "' does not exist in storage root");
                return 1;
            }

            // 4. Resolve object folder path
            String relFolder = storageRoot.idToFolder(objectId);

            // 5. Load Object
            try (ReadOnlyFileSystem objFS = rootFS.sub(relFolder)) {
                OcflObject object = Ocfl.loadObject(objFS, factory, logger);

                // 6. Write new Version
                try (VersionWriter writer = object.startUpdate(effectiveMessage, effectiveUserName, effectiveUserAddress, effectiveEcho)) {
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
                System.out.println("Successfully updated object '" + objectId + "' in storage root.");
            }
            return 0;
        } catch (Exception e) {
            System.err.println("Error updating object '" + objectId + "': " + e.getMessage());
            return 1;
        }
    }

    public Path getStorageRootPath() {
        return storageRootPath != null ? CliPathResolver.resolvePath(storageRootPath) : null;
    }

    public String getRawStorageRootPath() {
        return storageRootPath;
    }

    public Path getSourcePath() {
        return sourcePath != null ? CliPathResolver.resolvePath(sourcePath) : null;
    }

    public String getRawSourcePath() {
        return sourcePath;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getMessage() {
        return message;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserAddress() {
        return userAddress;
    }

    public String getDigest() {
        return digest;
    }

    public String getFixity() {
        return fixity;
    }

    public Boolean getDeduplicate() {
        return deduplicate;
    }

    public Boolean getEcho() {
        return echo;
    }

    public boolean isNoCompress() {
        return noCompress;
    }

    public Path getDefaultObjectExtensions() {
        return defaultObjectExtensions;
    }

    public boolean isQuiet() {
        return quiet;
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
}
