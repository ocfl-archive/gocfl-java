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

import org.objectspace.gocfl.cli.BuildInfo;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.PrintWriter;
import java.util.concurrent.Callable;

/**
 * Picocli subcommand that prints version details, VCS metadata, and direct Maven dependencies,
 * mirroring {@code gocfl version} in {@code ../gocfl/gocfl-cli/gocfl/cmd/version.go}.
 */
@Command(
        name = "version",
        description = "Show version details and direct module dependencies"
)
public class VersionCommand implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Option(
            names = {"--help", "-h"},
            usageHelp = true,
            description = "Show this help message and exit."
    )
    private boolean helpRequested;

    @Override
    public Integer call() {
        PrintWriter out = spec != null && spec.commandLine() != null
                ? spec.commandLine().getOut()
                : new PrintWriter(System.out, true);
        out.print(BuildInfo.formatVersionInfo());
        out.flush();
        return 0;
    }
}
