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
import org.objectspace.filesystem.WritableFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.factory.OcflFactory;
import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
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
 * Picocli command for initializing an empty OCFL storage root.
 *
 * <p>Supports local file system directories as well as S3 storage URIs ({@code s3://bucket/path}).</p>
 *
 * <p>Corresponds to the {@code gocfl init} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "init",
        description = "Initializes an empty OCFL storage root structure (local path or s3:// URI)"
)
public class InitCommand implements Callable<Integer> {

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
            paramLabel = "<path>"
    )
    private String path;

    @Option(
            names = {"--config", "-c"},
            description = "Path to TOML configuration file",
            paramLabel = "<file>"
    )
    private Path configFile;

    @Option(
            names = {"--ocfl-version", "-v"},
            description = "OCFL specification version for new storage root (1.0, 1.1; 2.0 prepared/draft)"
    )
    private String ocflVersion;

    @Option(
            names = {"--digest", "-d"},
            description = "Digest algorithm for OCFL checksums (sha512, sha256, blake2b-512)"
    )
    private String digest;

    @Option(
            names = {"--default-storageroot-extensions"},
            description = "Folder with initial extension configurations for new OCFL Storage Root",
            paramLabel = "<folder>"
    )
    private Path defaultStorageRootExtensions;

    @Option(
            names = {"--no-compress"},
            description = "Do not compress data in zip file (when creating archive storage roots)",
            defaultValue = "false"
    )
    private boolean noCompress;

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
        if (path == null || path.isBlank()) {
            System.err.println("Error: Missing required parameter <path>");
            return 1;
        }

        // Load TOML configuration (embedded default + optional user config file)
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

        // 1. Resolve OCFL Version (CLI flag overrides TOML config)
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

        // 2. Resolve Digest Algorithm (CLI flag overrides TOML config)
        String effectiveDigestStr = digest != null && !digest.isBlank()
                ? digest
                : config.getInit().getDigest();
        if (effectiveDigestStr == null || effectiveDigestStr.isBlank()) {
            effectiveDigestStr = "sha512";
        }

        DigestAlgorithm digestAlgorithm;
        try {
            digestAlgorithm = DigestAlgorithm.from(effectiveDigestStr);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid digest algorithm '" + effectiveDigestStr + "'. Supported algorithms include sha512, sha256, md5, sha1, blake2b-512");
            return 1;
        }

        // Resolve default storage root extensions folder
        Path effectiveStorageRootExtensions = defaultStorageRootExtensions;
        if (effectiveStorageRootExtensions == null && config.getInit().getStorageRootExtensionFolder() != null
                && !config.getInit().getStorageRootExtensionFolder().isBlank()) {
            effectiveStorageRootExtensions = ConfigLoader.resolvePath(config.getInit().getStorageRootExtensionFolder());
        }

        Path resolvedPath;
        try {
            resolvedPath = CliPathResolver.resolvePath(path, s3Config);
        } catch (Exception e) {
            System.err.println("Error resolving storage root path '" + path + "': " + e.getMessage());
            return 1;
        }

        try {
            // 3. Create destination folder if not present
            if (!Files.exists(resolvedPath)) {
                Files.createDirectories(resolvedPath);
            }

            OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger("org.objectspace.gocfl.cli.init"), version);

            // 4. Initialize storage root (with or without custom extension folder)
            Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "init");
            StorageRoot storageRoot;
            if (effectiveStorageRootExtensions != null && Files.isDirectory(effectiveStorageRootExtensions)) {
                ExtensionFactory extFactory = GocflExtensions.createFactory(extParams, logger);
                loadExtensionsFromFolder(extFactory, effectiveStorageRootExtensions);

                FactoryStorageRoot srFactory = OcflFactory.createStorageRootFactory(version, extFactory, logger);
                storageRoot = srFactory.newStorageRoot();
                WritableFileSystem rootFS = FileSystemUtils.openLocal(resolvedPath);
                storageRoot.withWriteFS(rootFS).withReadFS(rootFS);
                storageRoot.getInitializer().init();
            } else {
                storageRoot = Ocfl.initStorageRoot(resolvedPath, version, digestAlgorithm, extParams, null, logger);
            }

            if (!quiet) {
                String displayPath = CliPathResolver.isUri(path)
                        ? resolvedPath.toString()
                        : resolvedPath.toAbsolutePath().normalize().toString();
                System.out.println("Initialized empty OCFL Storage Root:");
                System.out.println("  Path:    " + displayPath);
                System.out.println("  Version: OCFL " + storageRoot.getVersion());
                System.out.println("  Digest:  " + digestAlgorithm.getIdentifier());
            }

            return 0;
        } catch (Exception e) {
            System.err.println("Error initializing storage root at '" + path + "': " + e.getMessage());
            return 1;
        }
    }

    private void loadExtensionsFromFolder(ExtensionFactory extFactory, Path folder) throws IOException {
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

    public Path getPath() {
        return path != null ? CliPathResolver.resolvePath(path) : null;
    }

    public String getRawPath() {
        return path;
    }

    public void setPath(Path path) {
        this.path = path != null ? path.toString() : null;
    }

    public void setPath(String path) {
        this.path = path;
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

    public Path getDefaultStorageRootExtensions() {
        return defaultStorageRootExtensions;
    }

    public void setDefaultStorageRootExtensions(Path defaultStorageRootExtensions) {
        this.defaultStorageRootExtensions = defaultStorageRootExtensions;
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
}
