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
import org.objectspace.gocfl.ocfl.inventory.VersionNumber;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.Extractor;
import org.objectspace.gocfl.ocfl.object.OcflObject;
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
            description = "Path or URI to the target destination folder",
            paramLabel = "<target-folder>"
    )
    private String destPath;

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

        // Load TOML configuration + global CLI overrides
        GocflConfig config = CliCommandSupport.loadConfig(root);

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

        // Check local target destination folder emptiness if local path
        if (!CliPathResolver.isS3Uri(destPath) && !CliPathResolver.isVfsUri(destPath)) {
            Path localDest = CliPathResolver.resolvePath(destPath, CliCommandSupport.effectiveS3Config(config));
            if (Files.exists(localDest)) {
                if (Files.isDirectory(localDest)) {
                    try (DirectoryStream<Path> stream = Files.newDirectoryStream(localDest)) {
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
                    Files.createDirectories(localDest);
                } catch (IOException e) {
                    System.err.println("Error creating target folder '" + destPath + "': " + e.getMessage());
                    return 1;
                }
            }
        }

        // Resolve target version number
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

        // Setup logger
        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(ExtractCommand.class));

        if (!quiet) {
            System.out.println("Opening storage root at: " + CliCommandSupport.displayPath(storageRootPath));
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

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             ReadOnlyFileSystem rootFS = CliCommandSupport.openReadOnly(storageRootPath, config, vfs);
             WritableFileSystem destEFS = CliCommandSupport.openWritable(destPath, config, vfs, true)) {

            // 2. Load storage root
            StorageRoot storageRoot = Ocfl.loadStorageRoot(rootFS, factory, logger);

            // 3. Resolve target object filesystem
            String relObjFolder = "";
            if (effectiveObjectId != null && !effectiveObjectId.isBlank()) {
                if (!storageRoot.objectExists(effectiveObjectId)) {
                    System.err.println("Error: Object '" + effectiveObjectId + "' does not exist in storage root");
                    return 1;
                }
                relObjFolder = storageRoot.idToFolder(effectiveObjectId);
            } else if (effectiveObjectPath != null && !effectiveObjectPath.isBlank()) {
                relObjFolder = effectiveObjectPath;
            }

            if (!relObjFolder.isEmpty() && !FileSystemUtils.exists(rootFS, relObjFolder)) {
                System.err.println("Error: Object directory does not exist at '" + relObjFolder + "'");
                return 1;
            }

            // 4. Load Object and perform extraction
            try (ReadOnlyFileSystem objFS = relObjFolder.isEmpty() ? rootFS : rootFS.sub(relObjFolder)) {
                OcflObject object = Ocfl.loadObject(objFS, factory, logger);
                try (Extractor extractor = object.getExtractor().withDestFS(destEFS)) {
                    extractor.extract(targetVersion, effectiveManifest, effectiveArea);
                }
            }

            if (!quiet) {
                System.out.println("Extraction done without errors.");
            }
            return 0;
        } catch (Exception e) {
            System.err.println("Error extracting object: " + e.getMessage());
            return 1;
        }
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
