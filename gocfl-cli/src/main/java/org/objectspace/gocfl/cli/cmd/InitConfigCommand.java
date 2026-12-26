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

import com.fasterxml.jackson.dataformat.toml.TomlMapper;
import org.objectspace.gocfl.cli.GocflCli;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.ConfigLoader;
import org.objectspace.gocfl.cli.config.DefaultTemplates;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.extension.AutoconfigResult;
import org.objectspace.gocfl.ocfl.extension.Autoconfigurable;
import org.objectspace.gocfl.ocfl.extension.ConfigNotice;
import org.objectspace.gocfl.ocfl.extension.DefaultConfigProvider;
import org.objectspace.gocfl.ocfl.extension.Extension;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.InitializableConfig;
import org.objectspace.gocfl.ocfl.extension.RegisteredExtension;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ParentCommand;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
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

    @ParentCommand
    private GocflCli root;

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
            names = {"--storageroot-extensions"},
            split = ",",
            description = "Comma-separated list of storage root default extensions to extract (use '*' for all)",
            paramLabel = "<ext>"
    )
    private List<String> storageRootExtensions;

    @Option(
            names = {"--object-extensions"},
            split = ",",
            description = "Comma-separated list of object default extensions to extract (use '*' for all)",
            paramLabel = "<ext>"
    )
    private List<String> objectExtensions;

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
        GocflConfig baseConfig = CliCommandSupport.loadConfig(root);

        // Resolve target config folder
        Path targetFolder;
        if (configFolder != null) {
            targetFolder = configFolder;
        } else if (baseConfig.getInitConfig().getConfigFolder() != null && !baseConfig.getInitConfig().getConfigFolder().isBlank()) {
            targetFolder = ConfigLoader.resolvePath(baseConfig.getInitConfig().getConfigFolder());
        } else {
            try {
                String prompted = promptConfigFolder(
                        new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8)),
                        new PrintWriter(System.out, true)
                );
                targetFolder = ConfigLoader.resolvePath(prompted);
            } catch (IOException e) {
                System.err.println("Error: " + e.getMessage());
                return 1;
            }
        }

        List<String> effectiveSrExts = storageRootExtensions != null
                ? storageRootExtensions
                : baseConfig.getInitConfig().getStorageRootExtensions();
        List<String> effectiveObjExts = objectExtensions != null
                ? objectExtensions
                : baseConfig.getInitConfig().getObjectExtensions();
        boolean effectiveFullConfig = fullConfig || baseConfig.getInitConfig().isFullConfig();

        try {
            if (!Files.exists(targetFolder)) {
                Files.createDirectories(targetFolder);
            }

            ExtensionFactory factory = GocflExtensions.createFactory();
            OcflLogger logger = OcflLogger.nop();
            List<RegisteredExtension> registered = factory.getRegisteredExtensions(logger);

            int extractedExtensions = 0;
            Path extDir = targetFolder.resolve(extensionFolder);
            List<String> missingWarnings = new ArrayList<>();
            if (extensions) {
                extractedExtensions = extractDefaultConfigs(registered, extDir, force, effectiveSrExts, effectiveObjExts, missingWarnings);
                if (!quiet) {
                    for (String warning : missingWarnings) {
                        System.out.println("  WARNING: " + warning);
                    }
                }
            }

            int initializedExtensions = 0;
            Path scriptDir = targetFolder.resolve(scriptFolder);
            Map<String, AutoconfigResult> autoResults = new LinkedHashMap<>();
            Map<String, List<ConfigNotice>> noticesByExt = new LinkedHashMap<>();
            Set<String> seenInit = new HashSet<>();

            for (RegisteredExtension entry : registered) {
                Extension ext = entry.extension();
                String canonicalName = ext.getName();
                if (!seenInit.add(canonicalName)) {
                    continue;
                }
                AutoconfigResult res = null;
                if (scripts && ext instanceof InitializableConfig initExt) {
                    res = initExt.initConfig(scriptDir.toAbsolutePath().normalize().toString(), logger);
                    initializedExtensions++;
                } else if (ext instanceof Autoconfigurable autoExt) {
                    res = autoExt.autoconfig(logger);
                }
                if (res != null) {
                    autoResults.put(canonicalName, res);
                    if (!res.getNotices().isEmpty()) {
                        noticesByExt.put(canonicalName, res.getNotices());
                    }
                }
            }

            // Write TOML config file
            Path tomlPath = targetFolder.resolve(tomlFile);
            boolean tomlWritten = false;
            if (!Files.exists(tomlPath) || force) {
                String tomlContent;
                if (extensions) {
                    String srExtPath = extDir.resolve("storageroot").toAbsolutePath().normalize().toString().replace("\\", "/");
                    String objExtPath = extDir.resolve("object").toAbsolutePath().normalize().toString().replace("\\", "/");
                    if (baseConfig.getInit() != null) {
                        baseConfig.getInit().setStorageRootExtensionFolder(srExtPath);
                    }
                    if (baseConfig.getAdd() != null) {
                        baseConfig.getAdd().setObjectExtensionFolder(objExtPath);
                    }
                }

                if (effectiveFullConfig) {
                    TomlMapper mapper = new TomlMapper();
                    tomlContent = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(baseConfig);
                } else {
                    tomlContent = DefaultTemplates.loadDefaultToml();

                    // If extensions were extracted, update paths in default.toml
                    if (extensions) {
                        String srExtPath = extDir.resolve("storageroot").toAbsolutePath().normalize().toString().replace("\\", "/");
                        String objExtPath = extDir.resolve("object").toAbsolutePath().normalize().toString().replace("\\", "/");

                        tomlContent = tomlContent.replace(
                                "#StorageRootExtensions=\"../data/defaultextensions/storageroot\"",
                                "storagerootextensions = \"" + srExtPath + "\""
                        ).replace(
                                "#ObjectExtensions=\"../data/fullextensions/object\"",
                                "objectextensions = \"" + objExtPath + "\""
                        );
                    }
                }

                // Append autoconfigured values if present (grouped by TOML section)
                StringBuilder extra = new StringBuilder();
                for (Map.Entry<String, AutoconfigResult> entry : autoResults.entrySet()) {
                    String section = CliExtensionHelper.tomlSectionForExtension(entry.getKey());
                    Map<String, String> values = entry.getValue().getValues();
                    if (values != null && !values.isEmpty()) {
                        extra.append("\n# autoconfig values for ").append(entry.getKey()).append(" (").append(section).append(")\n");
                        for (Map.Entry<String, String> kv : values.entrySet()) {
                            extra.append("# ").append(section).append('.').append(kv.getKey())
                                    .append(" = ").append(formatTomlValue(section, kv.getKey(), kv.getValue())).append('\n');
                        }
                    }
                }
                if (!extra.isEmpty()) {
                    tomlContent = tomlContent + extra;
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
                    System.out.println("  Initialized Scripts:  " + initializedExtensions + " extension(s) initialized in " + scriptDir.toAbsolutePath().normalize());
                }
                if (!noticesByExt.isEmpty()) {
                    System.out.println("  Notices:");
                    for (Map.Entry<String, List<ConfigNotice>> entry : noticesByExt.entrySet()) {
                        CliExtensionHelper.logNotices(entry.getKey(), entry.getValue(), null, true);
                    }
                }
            }

            return 0;
        } catch (IOException e) {
            System.err.println("Error initializing configuration at '" + targetFolder + "': " + e.getMessage());
            return 1;
        }
    }

    /**
     * Prompts the user interactively for a target configuration folder when neither a positional
     * argument nor {@code [initconfig].configfolder} is configured.
     */
    static String promptConfigFolder(BufferedReader in, PrintWriter out) throws IOException {
        String userHome = System.getProperty("user.home", "");
        String homeOption = !userHome.isBlank()
                ? Path.of(userHome, "gocfl").toString().replace('\\', '/')
                : "";
        String cwdOption = Path.of("").toAbsolutePath().normalize().toString().replace('\\', '/');

        out.println("No config folder specified. Where should the configuration files be saved?");
        out.println(!homeOption.isEmpty()
                ? "  1) Home folder: " + homeOption
                : "  1) Home folder (unavailable)");
        out.println(!cwdOption.isEmpty()
                ? "  2) Current folder: " + cwdOption
                : "  2) Current folder (unavailable)");
        out.println("  3) Custom path");
        out.println("  4) Cancel");
        out.print("Select an option [1-4] or enter a path: ");
        out.flush();

        String line = in.readLine();
        String choice = line != null ? line.trim() : "";
        if (choice.isEmpty()) {
            throw new IOException("no config folder specified; provide a path argument: gocfl initconfig <path>");
        }
        return switch (choice) {
            case "1" -> {
                if (homeOption.isEmpty()) {
                    throw new IOException("cannot determine home directory; please specify a path argument: gocfl initconfig <path>");
                }
                yield homeOption;
            }
            case "2" -> {
                if (cwdOption.isEmpty()) {
                    throw new IOException("cannot determine current directory; please specify a path argument: gocfl initconfig <path>");
                }
                yield cwdOption;
            }
            case "3" -> {
                out.print("Enter config folder path: ");
                out.flush();
                String customLine = in.readLine();
                String customPath = customLine != null ? customLine.trim() : "";
                if (customPath.isEmpty()) {
                    throw new IOException("no config folder path entered; aborting");
                }
                yield customPath;
            }
            case "4", "q", "Q", "quit", "cancel" -> throw new IOException("initconfig aborted by user");
            default -> choice;
        };
    }

    static ExtensionSelection parseSelectedExtensions(List<String> selected) {
        if (selected == null || selected.isEmpty()) {
            return new ExtensionSelection(true, Set.of());
        }
        Set<String> want = new LinkedHashSet<>();
        for (String raw : selected) {
            if (raw == null) {
                continue;
            }
            String name = raw.trim();
            if (name.isEmpty()) {
                continue;
            }
            if ("*".equals(name)) {
                return new ExtensionSelection(true, Set.of());
            }
            want.add(name);
        }
        if (want.isEmpty()) {
            return new ExtensionSelection(true, Set.of());
        }
        return new ExtensionSelection(false, want);
    }

    record ExtensionSelection(boolean includeAll, Set<String> names) {
    }

    private static int extractDefaultConfigs(
            List<RegisteredExtension> registered,
            Path targetDir,
            boolean overwrite,
            List<String> storageRootExts,
            List<String> objectExts,
            List<String> warnings) throws IOException {
        ExtensionSelection srSel = parseSelectedExtensions(storageRootExts);
        ExtensionSelection objSel = parseSelectedExtensions(objectExts);
        Set<String> foundSr = new HashSet<>();
        Set<String> foundObj = new HashSet<>();

        int count = 0;
        Set<String> seen = new HashSet<>();
        for (RegisteredExtension entry : registered) {
            Extension ext = entry.extension();
            if (!(ext instanceof DefaultConfigProvider provider)) {
                continue;
            }
            if (!seen.add(ext.getName())) {
                continue;
            }
            Map<String, byte[]> configs = provider.getDefaultConfigs();
            if (configs == null) {
                continue;
            }
            for (Map.Entry<String, byte[]> fileEntry : configs.entrySet()) {
                String relPath = fileEntry.getKey().replace('\\', '/');
                String[] parts = relPath.split("/", 3);
                if (parts.length >= 2) {
                    String scope = parts[0];
                    String extDirName = parts[1];
                    if ("storageroot".equals(scope)) {
                        if (!srSel.includeAll() && !srSel.names().contains(extDirName)) {
                            continue;
                        }
                        foundSr.add(extDirName);
                    } else if ("object".equals(scope)) {
                        if (!objSel.includeAll() && !objSel.names().contains(extDirName)) {
                            continue;
                        }
                        foundObj.add(extDirName);
                    }
                }
                Path destFile = targetDir.resolve(relPath);
                if (Files.exists(destFile) && !overwrite) {
                    continue;
                }
                if (destFile.getParent() != null) {
                    Files.createDirectories(destFile.getParent());
                }
                Files.write(destFile, fileEntry.getValue());
                count++;
            }
        }

        if (warnings != null) {
            if (!srSel.includeAll()) {
                for (String missing : new TreeSet<>(srSel.names())) {
                    if (!foundSr.contains(missing)) {
                        warnings.add("requested storageroot default extension '" + missing + "' not found among registered extensions");
                    }
                }
            }
            if (!objSel.includeAll()) {
                for (String missing : new TreeSet<>(objSel.names())) {
                    if (!foundObj.contains(missing)) {
                        warnings.add("requested object default extension '" + missing + "' not found among registered extensions");
                    }
                }
            }
        }
        return count;
    }

    static List<String> parseStringSliceValue(String val) {
        if (val == null) {
            return List.of();
        }
        String trimmed = val.trim();
        if (trimmed.isEmpty() || "[]".equals(trimmed)) {
            return List.of();
        }
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            String inner = trimmed.substring(1, trimmed.length() - 1).trim();
            if (inner.isEmpty()) {
                return List.of();
            }
            return List.of(inner.split("\\s+"));
        }
        return List.of(trimmed);
    }

    private static String formatTomlValue(String section, String key, String raw) {
        if (raw == null) {
            return "\"\"";
        }
        if ("thumbnail".equals(section) && (key.endsWith(".mime") || key.endsWith(".pronoms"))) {
            List<String> items = parseStringSliceValue(raw);
            StringBuilder arr = new StringBuilder("[");
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    arr.append(", ");
                }
                arr.append('"').append(items.get(i).replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            }
            return arr.append(']').toString();
        }
        if ("true".equalsIgnoreCase(raw) || "false".equalsIgnoreCase(raw)) {
            return raw.toLowerCase();
        }
        return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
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

    public List<String> getStorageRootExtensions() {
        return storageRootExtensions;
    }

    public void setStorageRootExtensions(List<String> storageRootExtensions) {
        this.storageRootExtensions = storageRootExtensions;
    }

    public List<String> getObjectExtensions() {
        return objectExtensions;
    }

    public void setObjectExtensions(List<String> objectExtensions) {
        this.objectExtensions = objectExtensions;
    }
}
