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

import org.objectspace.gocfl.cli.config.ConfigLoader;
import org.objectspace.gocfl.cli.config.DisplayConfig;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.config.S3Config;
import org.objectspace.gocfl.cli.display.DisplayServer;
import org.objectspace.gocfl.cli.fs.CliPathResolver;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.filesystem.FileInfo;
import org.objectspace.filesystem.ReadOnlyFileSystem;
import org.objectspace.gocfl.ocfl.extension.io.FileSystemUtils;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.OcflObject;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.awt.*;
import java.io.IOException;
import java.net.URI;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Picocli command for starting the interactive GOCFL web viewer and server.
 *
 * <p>Serves a web application for inspecting OCFL storage roots, viewing objects,
 * checking manifest and version states, previewing file details, and printing reports.</p>
 */
@Command(
        name = "display",
        aliases = {"serve", "web"},
        description = "Starts the GOCFL interactive web viewer and server"
)
public class DisplayCommand implements Callable<Integer> {

    @Option(
            names = {"--help", "-h"},
            usageHelp = true,
            description = "Show this help message and exit."
    )
    private boolean helpRequested;

    @Parameters(
            index = "0",
            arity = "0..1",
            description = "Path or S3 URI to the OCFL storage root directory or object folder",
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
            names = {"--display-addr", "--addr"},
            description = "Address/port to bind the display server (e.g. localhost:8080, :8080)",
            paramLabel = "<addr>"
    )
    private String addr;

    @Option(
            names = {"--display-templates", "--templates"},
            description = "Path to custom JTE templates folder",
            paramLabel = "<path>"
    )
    private String templatesDir;

    @Option(
            names = {"--display-static", "--static"},
            description = "Path to custom static assets folder",
            paramLabel = "<path>"
    )
    private String staticDir;

    @Option(
            names = {"--display-title", "--title"},
            description = "Custom title for the web interface",
            paramLabel = "<title>"
    )
    private String title;

    @Option(
            names = {"--display-polyfilled", "--polyfilled"},
            description = "Enable Paged.js polyfill for printing archive reports"
    )
    private Boolean polyfilled;

    @Option(
            names = {"--display-browser", "--browser"},
            description = "Open default web browser automatically upon server startup"
    )
    private boolean openBrowser;

    @Option(
            names = {"--object-id", "-i"},
            description = "Directly display a specific OCFL object by its ID",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--object-path", "-p"},
            description = "Relative path of an object in the storage root",
            paramLabel = "<path>"
    )
    private String objectPath;

    @Option(
            names = {"--s3-endpoint"},
            description = "S3 endpoint URL",
            paramLabel = "<url>"
    )
    private String s3Endpoint;

    @Option(
            names = {"--s3-region"},
            description = "S3 region",
            paramLabel = "<region>"
    )
    private String s3Region;

    @Option(
            names = {"--s3-access-key-id"},
            description = "S3 access key ID",
            paramLabel = "<key>"
    )
    private String s3AccessKeyId;

    @Option(
            names = {"--s3-secret-access-key"},
            description = "S3 secret access key",
            paramLabel = "<secret>"
    )
    private String s3SecretAccessKey;

    @Option(
            names = {"--s3-path-style"},
            description = "Use S3 path style addressing"
    )
    private Boolean s3PathStyle;

    @Option(
            names = {"--no-block"},
            hidden = true,
            description = "Internal testing flag: start server and return immediately"
    )
    private boolean noBlock;

    private DisplayServer displayServer;

    @Override
    public Integer call() throws Exception {
        GocflConfig config = ConfigLoader.loadConfig(configFile);
        DisplayConfig displayConfig = config.getDisplay();
        S3Config s3Config = config.getS3();

        String effectiveAddr = addr != null ? addr : (displayConfig != null && displayConfig.getAddr() != null ? displayConfig.getAddr() : "localhost:8080");
        String effectiveTemplates = templatesDir != null ? templatesDir : (displayConfig != null ? displayConfig.getTemplates() : null);
        boolean effectivePolyfilled = polyfilled != null ? polyfilled : false;
        String effectiveTitle = title != null ? title : "OCFL Archive";

        if (s3Endpoint != null) s3Config.setEndpoint(s3Endpoint);
        if (s3Region != null) s3Config.setRegion(s3Region);
        if (s3AccessKeyId != null) s3Config.setAccessKeyId(s3AccessKeyId);
        if (s3SecretAccessKey != null) s3Config.setAccessKey(s3SecretAccessKey);

        StorageRoot storageRoot = null;
        OcflObject singleObject = null;

        if (storageRootPath != null && !storageRootPath.isBlank()) {
            ReadOnlyFileSystem fs = CliPathResolver.resolveFileSystem(storageRootPath, s3Config);

            // Check if pointing to an object directly or a storage root
            if (isOcflObject(fs)) {
                singleObject = OcflObject.create().withReadFS(fs);
                singleObject.getLoader().load();
            } else {
                storageRoot = StorageRoot.create().withReadFS(fs);
                storageRoot.getLoader().load();
            }
        }

        displayServer = new DisplayServer(
                effectiveAddr,
                effectiveTitle,
                storageRoot,
                singleObject,
                staticDir,
                effectiveTemplates,
                effectivePolyfilled
        );

        displayServer.start();
        String url = displayServer.getUrl();
        System.out.println("GOCFL Display Server running at " + url);

        if (openBrowser) {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI.create(url));
                }
            } catch (Exception e) {
                System.err.println("Could not open browser: " + e.getMessage());
            }
        }

        if (noBlock) {
            return 0;
        }

        System.out.println("Press Ctrl+C to stop the server...");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (displayServer != null) {
                displayServer.close();
            }
        }));

        try {
            Thread.currentThread().join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return 0;
    }

    public DisplayServer getDisplayServer() {
        return displayServer;
    }

    private boolean isOcflObject(ReadOnlyFileSystem fs) {
        try {
            for (FileInfo entry : FileSystemUtils.list(fs, "")) {
                if (entry.name().startsWith("0=ocfl_object_")) {
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }
}
