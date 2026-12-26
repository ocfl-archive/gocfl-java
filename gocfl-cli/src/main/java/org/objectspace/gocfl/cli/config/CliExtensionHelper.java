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
package org.objectspace.gocfl.cli.config;

import org.objectspace.gocfl.extensions.GocflExtensions;
import org.objectspace.gocfl.ocfl.extension.AutoconfigResult;
import org.objectspace.gocfl.ocfl.extension.Autoconfigurable;
import org.objectspace.gocfl.ocfl.extension.ConfigNotice;
import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.extension.ExternalParam;
import org.objectspace.gocfl.ocfl.extension.NoticeLevel;
import org.objectspace.gocfl.ocfl.extension.RegisteredExtension;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Model.OptionSpec;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Utility helper for managing dynamic CLI extension parameters and resolving their effective values.
 */
public final class CliExtensionHelper {

    private CliExtensionHelper() {
    }

    /**
     * Dynamically registers extension options on Picocli subcommands based on registered extensions.
     *
     * @param rootCommand CommandLine instance
     */
    public static void configureExtensionOptions(CommandLine rootCommand) {
        if (rootCommand == null) {
            return;
        }
        ExtensionFactory factory = GocflExtensions.createFactory();
        for (Map.Entry<String, CommandLine> entry : rootCommand.getSubcommands().entrySet()) {
            String subcmdName = entry.getKey();
            CommandLine subCmd = entry.getValue();
            CommandSpec spec = subCmd.getCommandSpec();
            List<ExternalParam> params = factory.getExternalParams(subcmdName);
            for (ExternalParam param : params) {
                String optionName = "--" + param.getParamName();
                if (!spec.optionsMap().containsKey(optionName)) {
                    OptionSpec.Builder builder = OptionSpec.builder(optionName)
                            .description(param.getDescription())
                            .paramLabel("string")
                            .type(String.class);
                    if (param.getDefaultValue() != null && !param.getDefaultValue().isEmpty()) {
                        builder.defaultValue(param.getDefaultValue());
                    }
                    spec.addOption(builder.build());
                }
            }
        }
    }

    /**
     * Resolves extension parameters for a command from CLI options and TOML configuration.
     *
     * @param spec        Picocli command specification
     * @param config      loaded TOML configuration
     * @param commandName name of the executing command (e.g. "create", "add", "extract")
     * @return resolved parameter map for {@link ExtensionFactory}
     */
    public static Map<String, String> resolveExtensionParams(CommandSpec spec, GocflConfig config, String commandName) {
        Map<String, String> result = new HashMap<>();
        ExtensionFactory factory = GocflExtensions.createFactory();
        List<ExternalParam> params = factory.getExternalParams(commandName);

        for (ExternalParam p : params) {
            String flagName = p.getParamName();
            String optionKey = "--" + flagName;
            String flagValue = null;

            if (spec != null && spec.commandLine() != null && spec.commandLine().getParseResult() != null) {
                if (spec.commandLine().getParseResult().hasMatchedOption(optionKey)) {
                    flagValue = spec.commandLine().getParseResult().matchedOptionValue(optionKey, p.getDefaultValue());
                }
            }

            String configValue = null;
            if (config != null && config.getExtension() != null) {
                Object extObj = config.getExtension().get(p.getExtensionName());
                if (extObj instanceof Map<?, ?> extMap) {
                    Object val = extMap.get(p.getParam());
                    if (val != null) {
                        configValue = val.toString();
                    }
                }
            }

            String effectiveValue = null;
            if (configValue == null || configValue.isEmpty()) {
                effectiveValue = flagValue;
            } else if (flagValue != null && !flagValue.isEmpty() && !flagValue.equals(p.getDefaultValue())) {
                effectiveValue = flagValue;
            } else {
                effectiveValue = configValue;
            }

            if (effectiveValue != null && !effectiveValue.isEmpty()) {
                result.put(flagName, effectiveValue);
            }
        }

        // Include any additional extension parameters from TOML config (e.g. [extension.NNNN-metafile])
        if (config != null && config.getExtension() != null) {
            for (Map.Entry<String, Object> entry : config.getExtension().entrySet()) {
                String extName = entry.getKey();
                if (entry.getValue() instanceof Map<?, ?> map) {
                    for (Map.Entry<?, ?> prop : map.entrySet()) {
                        String key = "ext-" + extName + "-" + prop.getKey();
                        if (!result.containsKey(key) && prop.getValue() != null) {
                            result.put(key, prop.getValue().toString());
                        }
                    }
                }
            }
        }

        // Handle strict / lazy extension config validation parameter
        boolean isStrict = config == null || !config.isLazyExtensionConfig();
        result.put(ExtensionFactory.PARAM_STRICT_EXTENSION_CONFIG, String.valueOf(isStrict));

        return result;
    }

    /**
     * Runs {@link Autoconfigurable#autoconfig(OcflLogger)} for every registered extension
     * (deduplicated by extension name) and logs structured {@link ConfigNotice} entries.
     *
     * @param factory extension factory to inspect
     * @param logger  optional logger
     * @return map of extension name to its {@link AutoconfigResult}
     */
    public static Map<String, AutoconfigResult> runExtensionsAutoconfig(ExtensionFactory factory, OcflLogger logger) {
        Map<String, AutoconfigResult> results = new LinkedHashMap<>();
        if (factory == null) {
            return results;
        }
        Set<String> seen = new HashSet<>();
        for (RegisteredExtension entry : factory.getRegisteredExtensions(logger)) {
            if (!(entry.extension() instanceof Autoconfigurable auto)) {
                continue;
            }
            String canonicalName = entry.extension().getName();
            if (!seen.add(canonicalName)) {
                continue;
            }
            try {
                AutoconfigResult res = auto.autoconfig(logger);
                if (res != null) {
                    results.put(canonicalName, res);
                    logNotices(canonicalName, res.getNotices(), logger, false);
                }
            } catch (Exception e) {
                if (logger != null) {
                    logger.warn("Autoconfig failed for extension '%s': %s", canonicalName, e.getMessage());
                }
            }
        }
        return results;
    }

    /**
     * Maps an extension name to the top-level TOML section key used for autoconfig values.
     *
     * @param extensionName canonical extension name
     * @return TOML section prefix (e.g. {@code "indexer"} or {@code "thumbnail"})
     */
    public static String tomlSectionForExtension(String extensionName) {
        if ("NNNN-indexer".equals(extensionName)) {
            return "indexer";
        }
        if ("NNNN-thumbnail".equals(extensionName)) {
            return "thumbnail";
        }
        return extensionName;
    }

    /**
     * Logs structured {@link ConfigNotice} items either to the given {@link OcflLogger} or console output.
     *
     * @param extensionName source extension name
     * @param notices       notices to emit
     * @param logger        optional logger
     * @param printToConsole if {@code true}, writes notices directly to stdout/stderr
     */
    public static void logNotices(String extensionName, List<ConfigNotice> notices, OcflLogger logger, boolean printToConsole) {
        if (notices == null || notices.isEmpty()) {
            return;
        }
        for (ConfigNotice notice : notices) {
            if (logger != null) {
                switch (notice.level()) {
                    case ERROR -> logger.error("[%s] %s", extensionName, notice);
                    case WARNING -> logger.warn("[%s] %s", extensionName, notice);
                    case INFO -> logger.info("[%s] %s", extensionName, notice);
                }
            }
            if (printToConsole) {
                if (notice.level() == NoticeLevel.ERROR || notice.level() == NoticeLevel.WARNING) {
                    System.err.println("  " + extensionName + ": " + notice);
                } else {
                    System.out.println("  " + extensionName + ": " + notice);
                }
            }
        }
    }
}
