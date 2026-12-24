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
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;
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
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Picocli command for extracting an OCFL object version to a target directory.
 *
 * <p>Opens an existing OCFL storage root and exports the state of a specific version
 * (or head version) of an OCFL object into a target directory.</p>
 *
 * <p>Supports local file system paths and S3 storage URIs ({@code s3://bucket/path}) for both
 * the storage root and the target folder.</p>
 *
 * <p>Corresponds to the {@code gocfl extract} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "extract",
        description = "Extracts an OCFL object version to a target directory"
)
public class ExtractCommand implements Callable<Integer> {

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
            description = "Path or S3 URI to the target destination folder",
            paramLabel = "<target-folder>"
    )
    private String destPath;

    @Option(
            names = {"--config", "-c"},
            description = "Path to TOML configuration file",
            paramLabel = "<file>"
    )
    private Path configFile;

    @Option(
            names = {"--object-id", "-i"},
            description = "Object ID of the OCFL object to extract",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--object-path", "-p"},
            description = "Relative path of the object in the storage root",
            paramLabel = "<path>"
    )
    private String objectPath;

    @Option(
            names = {"--version"},
            description = "Version to extract (e.g. v1, v2, latest; default: latest)",
            paramLabel = "<version>"
    )
    private String version;

    @Option(
            names = {"--with-manifest"},
            description = "Generate manifest file in object extraction folder"
    )
    private Boolean withManifest;

    @Option(
            names = {"--area"},
            description = "Data area to extract (default: content)",
            paramLabel = "<area>"
    )
    private String area;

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
        if (destPath == null || destPath.isBlank()) {
            System.err.println("Error: Missing required parameter <target-folder>");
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
        Path resolvedDest;
        try {
            resolvedStorageRoot = CliPathResolver.resolvePath(storageRootPath, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving storage root path '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }
        try {
            resolvedDest = CliPathResolver.resolvePath(destPath, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving target destination path '" + destPath + "': " + e.getMessage());
            return 1;
        }

        if (!Files.exists(resolvedStorageRoot)) {
            System.err.println("Error: Storage root directory does not exist: " + storageRootPath);
            return 1;
        }

        // Determine effective values
        String effectiveObjectId = objectId != null && !objectId.isBlank()
                ? objectId
                : config.getExtract().getObjectId();

        String effectiveObjectPath = objectPath != null && !objectPath.isBlank()
                ? objectPath
                : config.getExtract().getObjectPath();

        if (effectiveObjectId != null && !effectiveObjectId.isBlank()
                && effectiveObjectPath != null && !effectiveObjectPath.isBlank()) {
            System.err.println("Error: Do not use --object-path and --object-id at the same time");
            return 1;
        }

        String effectiveVersion = version != null && !version.isBlank()
                ? version
                : config.getExtract().getVersion();
        if (effectiveVersion == null || effectiveVersion.isBlank()) {
            effectiveVersion = "latest";
        }

        boolean effectiveManifest = withManifest != null
                ? withManifest
                : config.getExtract().isManifest();

        String effectiveArea = area != null && !area.isBlank()
                ? area
                : config.getExtract().getArea();
        if (effectiveArea == null || effectiveArea.isBlank()) {
            effectiveArea = "content";
        }

        // Resolve default object extensions folder
        Path effectiveObjectExtensions = defaultObjectExtensions;
        if (effectiveObjectExtensions == null && config.getAdd().getObjectExtensionFolder() != null
                && !config.getAdd().getObjectExtensionFolder().isBlank()) {
            effectiveObjectExtensions = ConfigLoader.resolvePath(config.getAdd().getObjectExtensionFolder());
        }

        // Check target destination folder
        if (Files.exists(resolvedDest)) {
            if (Files.isDirectory(resolvedDest)) {
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(resolvedDest)) {
                    if (stream.iterator().hasNext()) {
                        System.err.println("Error: Target folder '" + destPath + "' is not empty");
                        return 1;
                    }
                } catch (IOException e) {
                    System.err.println("Error reading target folder '" + destPath + "': " + e.getMessage());
                    return 1;
                }
            }
        } else {
            try {
                Files.createDirectories(resolvedDest);
            } catch (IOException e) {
                System.err.println("Error creating target folder '" + destPath + "': " + e.getMessage());
                return 1;
            }
        }

        // Setup logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(ExtractCommand.class));

        if (!quiet) {
            String displayRoot = CliPathResolver.isUri(storageRootPath)
                    ? resolvedStorageRoot.toString()
                    : resolvedStorageRoot.toAbsolutePath().normalize().toString();
            System.out.println("Opening storage root at: " + displayRoot);
        }

        // 1. Setup Extension Factory
        Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "extract");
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

        // 3. Resolve target object directory path
        Path objFullPath;
        if (effectiveObjectId != null && !effectiveObjectId.isBlank()) {
            try {
                if (!storageRoot.objectExists(effectiveObjectId)) {
                    System.err.println("Error: Object '" + effectiveObjectId + "' does not exist in storage root");
                    return 1;
                }
                String relFolder = storageRoot.idToFolder(effectiveObjectId);
                objFullPath = resolvedStorageRoot.resolve(relFolder);
            } catch (IOException e) {
                System.err.println("Error resolving folder path for object '" + effectiveObjectId + "': " + e.getMessage());
                return 1;
            }
        } else if (effectiveObjectPath != null && !effectiveObjectPath.isBlank()) {
            objFullPath = resolvedStorageRoot.resolve(effectiveObjectPath);
        } else {
            objFullPath = resolvedStorageRoot;
        }

        if (!Files.exists(objFullPath)) {
            System.err.println("Error: Object directory does not exist at '" + objFullPath + "'");
            return 1;
        }

        // 4. Resolve target version number
        VersionNumber targetVersion;
        if ("latest".equalsIgnoreCase(effectiveVersion)) {
            targetVersion = VersionNumber.LATEST;
        } else {
            try {
                targetVersion = VersionNumber.from(effectiveVersion);
            } catch (IllegalArgumentException e) {
                System.err.println("Error: Invalid version number '" + effectiveVersion + "': " + e.getMessage());
                return 1;
            }
        }

        // 5. Load Object and perform extraction
        OcflObject object;
        try {
            object = Ocfl.loadObject(objFullPath, factory, logger);
        } catch (Exception e) {
            System.err.println("Error loading object at '" + objFullPath + "': " + e.getMessage());
            return 1;
        }

        try (WritableFileSystem destEFS = FileSystemUtils.openLocal(resolvedDest);
             Extractor extractor = object.getExtractor().withDestFS(destEFS)) {
            extractor.extract(targetVersion, effectiveManifest, effectiveArea);
        } catch (Exception e) {
            System.err.println("Error extracting object: " + e.getMessage());
            return 1;
        }

        if (!quiet) {
            System.out.println("Extraction done without errors.");
        }
        return 0;
    }

    public Path getStorageRootPath() {
        return storageRootPath != null ? CliPathResolver.resolvePath(storageRootPath) : null;
    }

    public String getRawStorageRootPath() {
        return storageRootPath;
    }

    public Path getDestPath() {
        return destPath != null ? CliPathResolver.resolvePath(destPath) : null;
    }

    public String getRawDestPath() {
        return destPath;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getObjectPath() {
        return objectPath;
    }

    public String getVersion() {
        return version;
    }

    public Boolean getWithManifest() {
        return withManifest;
    }

    public String getArea() {
        return area;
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
