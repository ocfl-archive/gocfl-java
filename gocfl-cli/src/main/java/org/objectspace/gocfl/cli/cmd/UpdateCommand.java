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

import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.ConfigLoader;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.config.S3Config;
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
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine.Model.CommandSpec;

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
            description = "Path or S3 URI to the OCFL storage root directory (e.g. /data/ocfl or s3://my-bucket/root)",
            paramLabel = "<storage-root>"
    )
    private String storageRootPath;

    @Parameters(
            index = "1",
            description = "Path or S3 URI to the source folder containing files for the new version",
            paramLabel = "<source-path>"
    )
    private String sourcePath;

    @Option(
            names = {"--config", "-c"},
            description = "Path to TOML configuration file",
            paramLabel = "<file>"
    )
    private Path configFile;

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

    @Option(
            names = {"--s3-endpoint"},
            description = "S3 Endpoint URL override (e.g. http://localhost:9000 for MinIO/LocalStack)",
            paramLabel = "<url>"
    )
    private String s3Endpoint;

    @Option(
            names = {"--s3-region"},
            description = "AWS / S3 Region (e.g. us-east-1, eu-central-1)",
            paramLabel = "<region>"
    )
    private String s3Region;

    @Option(
            names = {"--s3-access-key-id", "--s3-key"},
            description = "AWS / S3 Access Key ID",
            paramLabel = "<key>"
    )
    private String s3AccessKeyId;

    @Option(
            names = {"--s3-secret-access-key", "--s3-secret"},
            description = "AWS / S3 Secret Access Key",
            paramLabel = "<secret>"
    )
    private String s3SecretAccessKey;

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

        // Load TOML configuration
        GocflConfig config = ConfigLoader.loadConfig(configFile);

        // Resolve S3 configuration (CLI flags override TOML config)
        S3Config s3Config = config.getS3() != null ? config.getS3() : new S3Config();
        if (s3Endpoint != null && !s3Endpoint.isBlank()) {
            s3Config.setEndpoint(s3Endpoint);
        }
        if (s3Region != null && !s3Region.isBlank()) {
            s3Config.setRegion(s3Region);
        }
        if (s3AccessKeyId != null && !s3AccessKeyId.isBlank()) {
            s3Config.setAccessKeyId(s3AccessKeyId);
        }
        if (s3SecretAccessKey != null && !s3SecretAccessKey.isBlank()) {
            s3Config.setAccessKey(s3SecretAccessKey);
        }

        Path resolvedStorageRoot;
        Path resolvedSource;
        try {
            resolvedStorageRoot = CliPathResolver.resolvePath(storageRootPath, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving storage root path '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }
        try {
            resolvedSource = CliPathResolver.resolvePath(sourcePath, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving source path '" + sourcePath + "': " + e.getMessage());
            return 1;
        }

        if (!Files.exists(resolvedStorageRoot)) {
            System.err.println("Error: Storage root directory does not exist: " + storageRootPath);
            return 1;
        }
        if (!Files.exists(resolvedSource)) {
            System.err.println("Error: Source path does not exist: " + sourcePath);
            return 1;
        }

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
            String displayRoot = CliPathResolver.isUri(storageRootPath)
                    ? resolvedStorageRoot.toString()
                    : resolvedStorageRoot.toAbsolutePath().normalize().toString();
            System.out.println("Opening storage root at: " + displayRoot);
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

        // 2. Load storage root
        StorageRoot storageRoot;
        try {
            storageRoot = Ocfl.loadStorageRoot(resolvedStorageRoot, factory, logger);
        } catch (Exception e) {
            System.err.println("Error opening storage root at '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }

        // 3. Check if object exists
        try {
            if (!storageRoot.objectExists(objectId)) {
                System.err.println("Error: Object '" + objectId + "' does not exist in storage root");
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
        Path objFullPath = resolvedStorageRoot.resolve(relFolder);

        // 5. Load Object
        OcflObject object;
        try {
            object = Ocfl.loadObject(objFullPath, factory, logger);
        } catch (Exception e) {
            System.err.println("Error loading object '" + objectId + "' at '" + objFullPath + "': " + e.getMessage());
            return 1;
        }

        // 6. Write new Version
        try (VersionWriter writer = object.startUpdate(effectiveMessage, effectiveUserName, effectiveUserAddress, effectiveEcho)) {
            if (!fixityAlgs.isEmpty()) {
                writer.withFixity(fixityAlgs);
            }
            if (Files.isDirectory(resolvedSource)) {
                writer.addFolder(FileSystemUtils.openLocal(resolvedSource, true), effectiveDeduplicate, "");
            } else {
                Path parent = resolvedSource.getParent() != null ? resolvedSource.getParent() : Path.of(".");
                writer.addFile(FileSystemUtils.openLocal(parent, true), resolvedSource.getFileName().toString(), effectiveDeduplicate, "", false, false);
            }
        } catch (Exception e) {
            System.err.println("Error updating object '" + objectId + "': " + e.getMessage());
            return 1;
        }

        if (!quiet) {
            System.out.println("Successfully updated object '" + objectId + "' in storage root.");
        }
        return 0;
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
        return s3Endpoint;
    }

    public String getS3Region() {
        return s3Region;
    }

    public String getS3AccessKeyId() {
        return s3AccessKeyId;
    }

    public String getS3SecretAccessKey() {
        return s3SecretAccessKey;
    }
}
