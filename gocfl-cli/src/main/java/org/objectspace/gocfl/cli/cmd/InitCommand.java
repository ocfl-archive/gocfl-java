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
            paramLabel = "<path>"
    )
    private String path;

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

    @Override
    public Integer call() {
        if (path == null || path.isBlank()) {
            System.err.println("Error: Missing required parameter <path>");
            return 1;
        }

        // Load TOML configuration (embedded default + optional user config file + global CLI overrides)
        GocflConfig config = CliCommandSupport.loadConfig(root);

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

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             WritableFileSystem rootFS = CliCommandSupport.openWritable(path, config, vfs, true)) {

            OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger("org.objectspace.gocfl.cli.init"), version);

            // 4. Initialize storage root (with or without custom extension folder)
            Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "init");
            StorageRoot storageRoot;
            if (effectiveStorageRootExtensions != null && Files.isDirectory(effectiveStorageRootExtensions)) {
                ExtensionFactory extFactory = GocflExtensions.createFactory(extParams, logger);
                loadExtensionsFromFolder(extFactory, effectiveStorageRootExtensions);

                FactoryStorageRoot srFactory = OcflFactory.createStorageRootFactory(version, extFactory, logger);
                storageRoot = srFactory.newStorageRoot()
                        .withWriteFS(rootFS)
                        .withReadFS(rootFS)
                        .withDigestAlgorithm(digestAlgorithm);
                storageRoot.getInitializer().init();
            } else {
                storageRoot = Ocfl.initStorageRoot(rootFS, version, digestAlgorithm, extParams, null, logger);
            }

            if (!quiet) {
                System.out.println("Initialized empty OCFL Storage Root:");
                System.out.println("  Path:    " + CliCommandSupport.displayPath(path));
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
