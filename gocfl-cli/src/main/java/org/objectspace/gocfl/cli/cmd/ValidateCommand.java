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
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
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
 * Picocli command for validating an OCFL storage root or specific OCFL object.
 *
 * <p>Validates an entire OCFL storage root structure and all its contained objects, or
 * targets a single object by ID ({@code --object-id}) or relative path ({@code --object-path}).</p>
 *
 * <p>Supports local file system paths and S3 storage URIs ({@code s3://bucket/path}).</p>
 *
 * <p>Corresponds to the {@code gocfl validate} (and alias {@code gocfl check}) command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "validate",
        aliases = {"check"},
        description = "Validates an OCFL storage root or a specific OCFL object"
)
public class ValidateCommand implements Callable<Integer> {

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

    @Option(
            names = {"--config", "-c"},
            description = "Path to TOML configuration file",
            paramLabel = "<file>"
    )
    private Path configFile;

    @Option(
            names = {"--object-id", "-i"},
            description = "Validate only the object with the specified ID in the storage root",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--object-path", "-o"},
            description = "Validate only the object at the specified relative path in the storage root",
            paramLabel = "<path>"
    )
    private String objectPath;

    @Option(
            names = {"--default-storageroot-extensions"},
            description = "Folder with initial extension configurations for OCFL Storage Root",
            paramLabel = "<folder>"
    )
    private Path defaultStorageRootExtensions;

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

        // Resolve object ID and object path filters
        String effectiveObjectId = objectId != null && !objectId.isBlank()
                ? objectId
                : (config.getValidate() != null ? config.getValidate().getObjectId() : null);

        String effectiveObjectPath = objectPath != null && !objectPath.isBlank()
                ? objectPath
                : (config.getValidate() != null ? config.getValidate().getObjectPath() : null);

        if (effectiveObjectId != null && !effectiveObjectId.isBlank()
                && effectiveObjectPath != null && !effectiveObjectPath.isBlank()) {
            System.err.println("Error: Cannot specify both '--object-id' and '--object-path' simultaneously");
            return 1;
        }

        // Resolve storage root path
        Path resolvedStorageRoot;
        try {
            resolvedStorageRoot = CliPathResolver.resolvePath(storageRootPath, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving storage root path '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }

        if (!Files.exists(resolvedStorageRoot)) {
            System.err.println("Error: Storage root directory does not exist: " + storageRootPath);
            return 1;
        }

        // Resolve default extension folders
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

        // Setup logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(ValidateCommand.class));

        if (!quiet) {
            String displayRoot = CliPathResolver.isUri(storageRootPath)
                    ? resolvedStorageRoot.toString()
                    : resolvedStorageRoot.toAbsolutePath().normalize().toString();
            System.out.println("Validating OCFL structure at: " + displayRoot);
        }

        // Setup Extension Factory
        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "validate");
        ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);
        if (effectiveStorageRootExtensions != null && Files.isDirectory(effectiveStorageRootExtensions)) {
            try {
                loadStorageRootExtensionsFromFolder(factory, effectiveStorageRootExtensions);
            } catch (IOException e) {
                System.err.println("Error loading storage root default extensions: " + e.getMessage());
                return 1;
            }
        }
        if (effectiveObjectExtensions != null && Files.isDirectory(effectiveObjectExtensions)) {
            try {
                loadObjectExtensionsFromFolder(factory, effectiveObjectExtensions);
            } catch (IOException e) {
                System.err.println("Error loading default object extensions: " + e.getMessage());
                return 1;
            }
        }

        // Case 1: Validate Single Object by ID or Path
        if ((effectiveObjectId != null && !effectiveObjectId.isBlank())
                || (effectiveObjectPath != null && !effectiveObjectPath.isBlank())) {
            Path targetObjPath;
            String objDisplayId;

            if (effectiveObjectId != null && !effectiveObjectId.isBlank()) {
                objDisplayId = effectiveObjectId;
                StorageRoot storageRoot;
                try {
                    storageRoot = Ocfl.loadStorageRoot(resolvedStorageRoot, factory, logger);
                } catch (Exception e) {
                    System.err.println("Error opening storage root at '" + storageRootPath + "': " + e.getMessage());
                    return 1;
                }

                String relFolder;
                try {
                    relFolder = storageRoot.idToFolder(effectiveObjectId);
                } catch (IOException e) {
                    System.err.println("Error resolving folder path for object '" + effectiveObjectId + "': " + e.getMessage());
                    return 1;
                }
                targetObjPath = resolvedStorageRoot.resolve(relFolder);
            } else {
                objDisplayId = effectiveObjectPath;
                targetObjPath = resolvedStorageRoot.resolve(effectiveObjectPath);
            }

            if (!Files.exists(targetObjPath)) {
                System.err.println("Error: Object directory does not exist: " + targetObjPath);
                return 1;
            }

            ValidationStatus status;
            try {
                status = Ocfl.validateObject(targetObjPath, factory, logger);
            } catch (Exception e) {
                System.err.println("Error validating object '" + objDisplayId + "': " + e.getMessage());
                return 1;
            }

            if (status.hasErrors() || !status.isValid() || logger.hasErrors()) {
                System.err.println("Validation failed for object '" + objDisplayId + "' with " + status.getErrors().size() + " error(s).");
                return 1;
            }

            if (!quiet) {
                System.out.println("Validation successful: Object '" + objDisplayId + "' is valid.");
            }
            return 0;
        }

        // Case 2: Validate Whole Storage Root & All Contained Objects
        StorageRoot storageRoot;
        try {
            storageRoot = Ocfl.loadStorageRoot(resolvedStorageRoot, factory, logger);
        } catch (Exception e) {
            System.err.println("Error opening storage root at '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }

        try {
            storageRoot.check();
        } catch (Exception e) {
            System.err.println("Storage root validation check failed: " + e.getMessage());
            return 1;
        }

        List<String> objectFolders = new ArrayList<>();
        try {
            objectFolders = storageRoot.getObjectFolders();
        } catch (Exception e) {
            System.err.println("Warning: Error scanning object folders: " + e.getMessage());
        }

        boolean anyObjectFailed = false;
        for (String relObjFolder : objectFolders) {
            Path objPath = resolvedStorageRoot.resolve(relObjFolder);
            try {
                ValidationStatus objStatus = Ocfl.validateObject(objPath, factory, logger);
                if (objStatus.hasErrors() || !objStatus.isValid()) {
                    anyObjectFailed = true;
                }
            } catch (Exception e) {
                System.err.println("Error validating object at '" + relObjFolder + "': " + e.getMessage());
                anyObjectFailed = true;
            }
        }

        if (logger.hasErrors() || anyObjectFailed) {
            System.err.println("Validation failed: OCFL storage root at '" + storageRootPath + "' has validation errors.");
            return 1;
        }

        if (!quiet) {
            System.out.println("Validation successful: OCFL storage root and " + objectFolders.size() + " contained object(s) are valid.");
        }
        return 0;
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

    public String getObjectId() {
        return objectId;
    }

    public String getObjectPath() {
        return objectPath;
    }

    public Path getDefaultStorageRootExtensions() {
        return defaultStorageRootExtensions;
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
