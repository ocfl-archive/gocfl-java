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
import org.objectspace.gocfl.cli.config.DefaultTemplates;
import org.objectspace.gocfl.cli.config.GocflConfig;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Picocli command for initializing GOCFL configuration and extracting default extension templates.
 *
 * <p>Corresponds to the {@code gocfl initconfig} command in the original Go CLI.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "initconfig",
        description = "Initializes GOCFL user configuration and extracts extension templates"
)
public class InitConfigCommand implements Callable<Integer> {

    @Option(
            names = {"--help", "-h"},
            usageHelp = true,
            description = "Show this help message and exit."
    )
    private boolean helpRequested;

    @Parameters(
            index = "0",
            arity = "0..1",
            description = "Target configuration folder (default: ~/gocfl)",
            paramLabel = "<config-folder>"
    )
    private Path configFolder;

    @Option(
            names = {"--toml", "-t"},
            description = "Name of TOML config file (default: gocfl.toml)",
            defaultValue = "gocfl.toml"
    )
    private String tomlFile = "gocfl.toml";

    @Option(
            names = {"--extension-folder"},
            description = "Subfolder for extension templates (default: extensions)",
            defaultValue = "extensions"
    )
    private String extensionFolder = "extensions";

    @Option(
            names = {"--script-folder"},
            description = "Subfolder for extension scripts (default: scripts)",
            defaultValue = "scripts"
    )
    private String scriptFolder = "scripts";

    @Option(
            names = {"--fullconfig"},
            description = "Store all configuration options instead of minimal configuration",
            defaultValue = "false"
    )
    private boolean fullConfig;

    @Option(
            names = {"--extensions"},
            description = "Extract extension templates",
            defaultValue = "true",
            fallbackValue = "true"
    )
    private boolean extensions = true;

    @Option(
            names = {"--scripts"},
            description = "Extract extension scripts",
            defaultValue = "true",
            fallbackValue = "true"
    )
    private boolean scripts = true;

    @Option(
            names = {"--force", "-f"},
            description = "Overwrite existing configuration and template files",
            defaultValue = "false"
    )
    private boolean force;

    @Option(
            names = {"--quiet", "-q"},
            description = "Suppress informative console output",
            defaultValue = "false"
    )
    private boolean quiet;

    @Override
    public Integer call() {
        GocflConfig baseConfig = ConfigLoader.loadConfig((Path) null);

        // Resolve target config folder
        Path targetFolder;
        if (configFolder != null) {
            targetFolder = configFolder;
        } else if (baseConfig.getInitConfig().getConfigFolder() != null && !baseConfig.getInitConfig().getConfigFolder().isBlank()) {
            targetFolder = ConfigLoader.resolvePath(baseConfig.getInitConfig().getConfigFolder());
        } else {
            targetFolder = ConfigLoader.resolvePath("~/gocfl");
        }

        try {
            if (!Files.exists(targetFolder)) {
                Files.createDirectories(targetFolder);
            }

            int extractedExtensions = 0;
            Path extDir = targetFolder.resolve(extensionFolder);
            if (extensions) {
                extractedExtensions = DefaultTemplates.extractExtensionTemplates(extDir, force);
            }

            int extractedScripts = 0;
            Path scriptDir = targetFolder.resolve(scriptFolder);
            if (scripts) {
                extractedScripts = DefaultTemplates.extractScriptTemplates(scriptDir, force);
            }

            // Write TOML config file
            Path tomlPath = targetFolder.resolve(tomlFile);
            boolean tomlWritten = false;
            if (!Files.exists(tomlPath) || force) {
                String tomlContent = DefaultTemplates.loadDefaultToml();

                // If extensions were extracted, update paths in default.toml
                if (extensions) {
                    String srExtPath = extDir.resolve("storageroot").toAbsolutePath().toString().replace("\\", "/");
                    String objExtPath = extDir.resolve("object").toAbsolutePath().toString().replace("\\", "/");

                    tomlContent = tomlContent.replace(
                            "#StorageRootExtensions=\"../data/defaultextensions/storageroot\"",
                            "storagerootextensions = \"" + srExtPath + "\""
                    ).replace(
                            "#ObjectExtensions=\"../data/fullextensions/object\"",
                            "objectextensions = \"" + objExtPath + "\""
                    );
                }

                Files.writeString(tomlPath, tomlContent, StandardCharsets.UTF_8);
                tomlWritten = true;
            }

            if (!quiet) {
                System.out.println("Initialized GOCFL configuration:");
                System.out.println("  Config Folder:        " + targetFolder.toAbsolutePath().normalize());
                System.out.println("  TOML Configuration:   " + tomlPath.toAbsolutePath().normalize() + (tomlWritten ? " (written)" : " (existing, skipped)"));
                if (extensions) {
                    System.out.println("  Extension Templates:  " + extractedExtensions + " templates extracted to " + extDir.toAbsolutePath().normalize());
                }
                if (scripts) {
                    System.out.println("  Script Templates:     " + extractedScripts + " scripts extracted to " + scriptDir.toAbsolutePath().normalize());
                }
            }

            return 0;
        } catch (IOException e) {
            System.err.println("Error initializing configuration at '" + targetFolder + "': " + e.getMessage());
            return 1;
        }
    }

    public Path getConfigFolder() {
        return configFolder;
    }

    public void setConfigFolder(Path configFolder) {
        this.configFolder = configFolder;
    }

    public String getTomlFile() {
        return tomlFile;
    }

    public void setTomlFile(String tomlFile) {
        this.tomlFile = tomlFile;
    }

    public String getExtensionFolder() {
        return extensionFolder;
    }

    public void setExtensionFolder(String extensionFolder) {
        this.extensionFolder = extensionFolder;
    }

    public String getScriptFolder() {
        return scriptFolder;
    }

    public void setScriptFolder(String scriptFolder) {
        this.scriptFolder = scriptFolder;
    }

    public boolean isFullConfig() {
        return fullConfig;
    }

    public void setFullConfig(boolean fullConfig) {
        this.fullConfig = fullConfig;
    }

    public boolean isExtensions() {
        return extensions;
    }

    public void setExtensions(boolean extensions) {
        this.extensions = extensions;
    }

    public boolean isScripts() {
        return scripts;
    }

    public void setScripts(boolean scripts) {
        this.scripts = scripts;
    }

    public boolean isForce() {
        return force;
    }

    public void setForce(boolean force) {
        this.force = force;
    }

    public boolean isQuiet() {
        return quiet;
    }

    public void setQuiet(boolean quiet) {
        this.quiet = quiet;
    }
}
