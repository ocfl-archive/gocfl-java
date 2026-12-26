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
package org.objectspace.gocfl.cli;

import org.objectspace.gocfl.cli.cmd.AddCommand;
import org.objectspace.gocfl.cli.cmd.CreateCommand;
import org.objectspace.gocfl.cli.cmd.DisplayCommand;
import org.objectspace.gocfl.cli.cmd.ExtractCommand;
import org.objectspace.gocfl.cli.cmd.ExtractMetaCommand;
import org.objectspace.gocfl.cli.cmd.InitCommand;
import org.objectspace.gocfl.cli.cmd.InitConfigCommand;
import org.objectspace.gocfl.cli.cmd.StatCommand;
import org.objectspace.gocfl.cli.cmd.TestCommand;
import org.objectspace.gocfl.cli.cmd.UpdateCommand;
import org.objectspace.gocfl.cli.cmd.ValidateCommand;
import org.objectspace.gocfl.cli.cmd.VersionCommand;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import org.objectspace.gocfl.cli.config.GocflConfig;
import org.objectspace.gocfl.cli.config.LogConfig;
import org.objectspace.gocfl.cli.config.S3Config;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.HelpCommand;
import picocli.CommandLine.Option;
import picocli.CommandLine.ScopeType;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Main command line entry point for the GOCFL application.
 *
 * <p>Built on top of Picocli, providing structured command parsing, ANSI colors,
 * built-in help, global persistent flags matching {@code gocfl-cli}, and subcommands
 * for OCFL operations.</p>
 *
 * @author Juergen Enge
 */
@Command(
        name = "gocfl",
        description = "A fast and reliable OCFL creator, extractor and validator.",
        mixinStandardHelpOptions = true,
        versionProvider = VersionProvider.class,
        subcommands = {
                InitCommand.class,
                AddCommand.class,
                CreateCommand.class,
                UpdateCommand.class,
                ExtractCommand.class,
                ExtractMetaCommand.class,
                ValidateCommand.class,
                StatCommand.class,
                DisplayCommand.class,
                TestCommand.class,
                InitConfigCommand.class,
                VersionCommand.class,
                HelpCommand.class
        }
)
public class GocflCli implements Callable<Integer> {

    @Option(
            names = {"--config", "-c"},
            scope = ScopeType.INHERIT,
            description = "Path to TOML configuration file (default: embedded)",
            paramLabel = "<file>"
    )
    private Path configFile;

    @Option(
            names = {"--error-config"},
            scope = ScopeType.INHERIT,
            description = "Error config file (default: embedded)",
            paramLabel = "<file>"
    )
    private String errorConfig;

    @Option(
            names = {"--log-file"},
            scope = ScopeType.INHERIT,
            description = "Log output file (default: console)",
            paramLabel = "<file>"
    )
    private String logFile;

    @Option(
            names = {"--log-level"},
            scope = ScopeType.INHERIT,
            description = "Log level (CRITICAL|ERROR|WARNING|NOTICE|INFO|DEBUG|TRACE)",
            paramLabel = "<level>"
    )
    private String logLevel;

    @Option(
            names = {"--s3-endpoint"},
            scope = ScopeType.INHERIT,
            description = "S3 Endpoint URL override (e.g. http://localhost:9000 for MinIO/LocalStack)",
            paramLabel = "<url>"
    )
    private String s3Endpoint;

    @Option(
            names = {"--s3-region"},
            scope = ScopeType.INHERIT,
            description = "AWS / S3 Region (e.g. us-east-1, eu-central-1)",
            paramLabel = "<region>"
    )
    private String s3Region;

    @Option(
            names = {"--s3-access-key-id", "--s3-key"},
            scope = ScopeType.INHERIT,
            description = "AWS / S3 Access Key ID",
            paramLabel = "<key>"
    )
    private String s3AccessKeyId;

    @Option(
            names = {"--s3-secret-access-key", "--s3-secret"},
            scope = ScopeType.INHERIT,
            description = "AWS / S3 Secret Access Key",
            paramLabel = "<secret>"
    )
    private String s3SecretAccessKey;

    @Option(
            names = {"--autoconfig"},
            scope = ScopeType.INHERIT,
            description = "Enable automatic configuration"
    )
    private Boolean autoconfig;

    @Option(
            names = {"--lazy-extension-config"},
            scope = ScopeType.INHERIT,
            description = "Disable strict extension config validation and allow lazy mode"
    )
    private Boolean lazyExtensionConfig;

    @Override
    public Integer call() {
        CommandLine.usage(this, System.out);
        return 0;
    }

    /**
     * Applies any explicitly provided persistent CLI flags to the given {@link GocflConfig}.
     *
     * @param config configuration object to update in-place
     */
    public void applyConfigOverrides(GocflConfig config) {
        if (config == null) {
            return;
        }
        if (errorConfig != null && !errorConfig.isBlank()) {
            config.setErrorConfig(errorConfig.trim());
        }
        if (logFile != null && !logFile.isBlank()) {
            LogConfig log = config.getLog() != null ? config.getLog() : new LogConfig();
            log.setFile(logFile.trim());
            config.setLog(log);
        }
        if (logLevel != null && !logLevel.isBlank()) {
            LogConfig log = config.getLog() != null ? config.getLog() : new LogConfig();
            log.setLevel(logLevel.trim());
            config.setLog(log);
        }
        S3Config s3 = config.getS3() != null ? config.getS3() : new S3Config();
        if (s3Endpoint != null && !s3Endpoint.isBlank()) {
            s3.setEndpoint(s3Endpoint.trim());
        }
        if (s3Region != null && !s3Region.isBlank()) {
            s3.setRegion(s3Region.trim());
        }
        if (s3AccessKeyId != null && !s3AccessKeyId.isBlank()) {
            s3.setAccessKeyId(s3AccessKeyId.trim());
        }
        if (s3SecretAccessKey != null && !s3SecretAccessKey.isBlank()) {
            s3.setAccessKey(s3SecretAccessKey.trim());
        }
        config.setS3(s3);
        if (autoconfig != null) {
            config.setAutoconfig(autoconfig);
        }
        if (lazyExtensionConfig != null) {
            config.setLazyExtensionConfig(lazyExtensionConfig);
        }
    }

    public Path getConfigFile() {
        return configFile;
    }

    public String getErrorConfig() {
        return errorConfig;
    }

    public String getLogFile() {
        return logFile;
    }

    public String getLogLevel() {
        return logLevel;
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

    public Boolean getAutoconfig() {
        return autoconfig;
    }

    public Boolean getLazyExtensionConfig() {
        return lazyExtensionConfig;
    }

    /**
     * Creates and configures a Picocli {@link CommandLine} instance for GOCFL.
     *
     * @return configured CommandLine instance
     */
    public static CommandLine createCommandLine() {
        CommandLine cmd = new CommandLine(new GocflCli());
        CliExtensionHelper.configureExtensionOptions(cmd);
        return cmd;
    }

    /**
     * Executes the CLI with the provided command line arguments.
     *
     * @param args command line arguments
     * @return process exit code (0 for success, non-zero for error)
     */
    public static int execute(String... args) {
        return createCommandLine().execute(args);
    }

    /**
     * Main application entry point.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        int exitCode = execute(args);
        System.exit(exitCode);
    }
}
