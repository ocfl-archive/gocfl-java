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
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.Ocfl;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.object.StatInfo;
import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.slf4j.LoggerFactory;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;
import picocli.CommandLine.Spec;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Picocli command for displaying statistics of an OCFL storage root or object.
 *
 * <p>Corresponds to the {@code gocfl stat} (alias {@code gocfl info}) command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "stat",
        aliases = {"info"},
        description = "Displays statistics of an OCFL structure (local path, s3://, or vfs:/ URI)"
)
public class StatCommand implements Callable<Integer> {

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
            description = "Path or URI to the OCFL storage root (e.g. /data/ocfl, s3://bucket/root, vfs:/archive/root)",
            paramLabel = "<path>"
    )
    private String storageRootPath;

    @Option(
            names = {"--object-path", "-p"},
            description = "Object path to show statistics for",
            paramLabel = "<path>"
    )
    private String objectPath;

    @Option(
            names = {"--object-id", "-i"},
            description = "Object ID to show statistics for",
            paramLabel = "<id>"
    )
    private String objectId;

    @Option(
            names = {"--stat-info"},
            description = "Comma-separated list of info fields to show (Objects, ObjectVersions, ObjectVersionState, ObjectManifest, ObjectFolders, Extension, ExtensionConfigs, ObjectExtension, ObjectExtensionConfigs)",
            paramLabel = "<fields>"
    )
    private String statInfoOption;

    @Option(
            names = {"--quiet", "-q"},
            description = "Suppress informative console output",
            defaultValue = "false"
    )
    private boolean quiet;

    @Override
    public Integer call() {
        if (storageRootPath == null || storageRootPath.isBlank()) {
            System.err.println("Error: Missing required parameter <path>");
            return 1;
        }

        GocflConfig config = CliCommandSupport.loadConfig(root);

        String effectiveObjectPath = objectPath != null && !objectPath.isBlank()
                ? objectPath.trim()
                : (config.getStat() != null ? config.getStat().getObjectPath() : "");
        String effectiveObjectId = objectId != null && !objectId.isBlank()
                ? objectId.trim()
                : (config.getStat() != null ? config.getStat().getObjectId() : "");

        if (effectiveObjectPath != null && !effectiveObjectPath.isBlank()
                && effectiveObjectId != null && !effectiveObjectId.isBlank()) {
            System.err.println("Error: Do not use --object-path and --object-id at the same time");
            return 1;
        }

        List<String> infoKeys;
        if (statInfoOption != null && !statInfoOption.isBlank()) {
            infoKeys = new ArrayList<>();
            for (String part : statInfoOption.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    infoKeys.add(trimmed);
                }
            }
        } else if (config.getStat() != null && config.getStat().getInfo() != null) {
            infoKeys = config.getStat().getInfo();
        } else {
            infoKeys = List.of();
        }

        List<StatInfo> statInfos = new ArrayList<>();
        for (String key : infoKeys) {
            StatInfo parsed = StatInfo.fromKey(key);
            if (parsed == null) {
                System.err.println("Error: --stat-info invalid value '" + key + "'");
                return 1;
            }
            statInfos.add(parsed);
        }

        OcflLogger logger = quiet ? OcflLogger.nop() : OcflLogger.of(LoggerFactory.getLogger(StatCommand.class));

        try (VirtualFileSystem vfs = CliCommandSupport.createVfs(config);
             ReadOnlyFileSystem rootFS = CliCommandSupport.openReadOnly(storageRootPath, config, vfs)) {

            Map<String, String> extParams = CliExtensionHelper.resolveExtensionParams(spec, config, "stat");
            ExtensionFactory factory = GocflExtensions.createFactory(extParams, logger);

            StorageRoot storageRoot = Ocfl.loadStorageRoot(rootFS, factory, logger);
            Writer out = new OutputStreamWriter(System.out, StandardCharsets.UTF_8);
            storageRoot.stat(
                    out,
                    effectiveObjectPath != null ? effectiveObjectPath : "",
                    effectiveObjectId != null ? effectiveObjectId : "",
                    statInfos
            );
            out.flush();

            if (logger.hasErrors()) {
                System.err.println("stat completed with errors.");
                return 1;
            }
            return 0;
        } catch (Exception e) {
            System.err.println("Error reading statistics for '" + storageRootPath + "': " + e.getMessage());
            return 1;
        }
    }
}
