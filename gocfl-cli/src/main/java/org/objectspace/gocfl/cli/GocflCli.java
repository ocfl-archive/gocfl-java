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
import org.objectspace.gocfl.cli.cmd.InitCommand;
import org.objectspace.gocfl.cli.cmd.InitConfigCommand;
import org.objectspace.gocfl.cli.cmd.UpdateCommand;
import org.objectspace.gocfl.cli.cmd.ValidateCommand;
import org.objectspace.gocfl.cli.config.CliExtensionHelper;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.HelpCommand;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.concurrent.Callable;

/**
 * Main command line entry point for the GOCFL application.
 *
 * <p>Built on top of Picocli, providing structured command parsing, ANSI colors,
 * built-in help, and subcommands for OCFL operations.</p>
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
                ValidateCommand.class,
                DisplayCommand.class,
                InitConfigCommand.class,
                HelpCommand.class
        }
)
public class GocflCli implements Callable<Integer> {

    @Override
    public Integer call() {
        CommandLine.usage(this, System.out);
        return 0;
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
