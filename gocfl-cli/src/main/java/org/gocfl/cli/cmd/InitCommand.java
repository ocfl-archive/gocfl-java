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

import org.gocfl.extensions.GocflExtensions;
import org.gocfl.ocfl.Ocfl;
import org.gocfl.ocfl.extension.Extension;
import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;
import org.gocfl.ocfl.factory.FactoryStorageRoot;
import org.gocfl.ocfl.factory.OcflFactory;
import org.gocfl.ocfl.inventory.DigestAlgorithm;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.storageroot.StorageRoot;
import org.gocfl.ocfl.version.OcflVersion;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Picocli command for initializing an empty OCFL storage root.
 *
 * <p>Corresponds to the {@code gocfl init} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "init",
        description = "Initializes an empty OCFL storage root structure",
        mixinStandardHelpOptions = true
)
public class InitCommand implements Callable<Integer> {

    @Parameters(
            index = "0",
            description = "Path to the OCFL storage root directory",
            paramLabel = "<path>"
    )
    private Path path;

    @Option(
            names = {"--ocfl-version", "-v"},
            description = "OCFL specification version for new storage root (1.0, 1.1; 2.0 prepared/draft; default: ${DEFAULT-VALUE})",
            defaultValue = "1.1"
    )
    private String ocflVersion = "1.1";

    @Option(
            names = {"--digest", "-d"},
            description = "Digest algorithm for OCFL checksums (sha512, sha256, blake2b-512; default: ${DEFAULT-VALUE})",
            defaultValue = "sha512"
    )
    private String digest = "sha512";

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
        if (path == null) {
            System.err.println("Error: Missing required parameter <path>");
            return 1;
        }

        // 1. Resolve OCFL Version
        OcflVersion version;
        try {
            version = OcflVersion.from(ocflVersion);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid OCFL version '" + ocflVersion + "'. Supported versions: 1.0, 1.1, 2.0");
            return 1;
        }

        // 2. Resolve Digest Algorithm
        DigestAlgorithm digestAlgorithm;
        try {
            digestAlgorithm = DigestAlgorithm.fromIdentifier(digest);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: Invalid digest algorithm '" + digest + "'. Supported algorithms include sha512, sha256, md5, sha1, blake2b-512");
            return 1;
        }

        try {
            // 3. Create destination folder if not present
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }

            OcflLogger logger = OcflLogger.of(LoggerFactory.getLogger("org.gocfl.cli.init"), version);

            // 4. Initialize storage root (with or without custom extension folder)
            StorageRoot storageRoot;
            if (defaultStorageRootExtensions != null && Files.isDirectory(defaultStorageRootExtensions)) {
                ExtensionFactory extFactory = GocflExtensions.createFactory();
                loadExtensionsFromFolder(extFactory, defaultStorageRootExtensions);

                FactoryStorageRoot srFactory = OcflFactory.createStorageRootFactory(version, extFactory, logger);
                storageRoot = srFactory.newStorageRoot();
                storageRoot.withWritePath(path).withReadPath(path);
                storageRoot.getInitializer().init();
            } else {
                storageRoot = Ocfl.initStorageRoot(path, version, digestAlgorithm, logger);
            }

            if (!quiet) {
                System.out.println("Initialized empty OCFL Storage Root:");
                System.out.println("  Path:    " + path.toAbsolutePath().normalize());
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
                        ExtensionFileSystem extFS = ExtensionFileSystem.of(entry);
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
        return path;
    }

    public void setPath(Path path) {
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
