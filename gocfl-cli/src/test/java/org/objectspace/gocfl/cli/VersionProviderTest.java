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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CLI Version Provider Tests")
public class VersionProviderTest {

    @Test
    @DisplayName("Should provide non-empty version strings containing gocfl-java and system details")
    void testGetVersion() {
        VersionProvider provider = new VersionProvider();
        String[] versionInfo = provider.getVersion();

        assertThat(versionInfo).isNotNull().isNotEmpty();
        assertThat(versionInfo[0]).startsWith("gocfl-java ");
        assertThat(String.join("\n", versionInfo)).contains("OCFL Specification: ");
        assertThat(String.join("\n", versionInfo)).contains("JVM: ");
        assertThat(String.join("\n", versionInfo)).contains("OS: ");
    }

    @Test
    @DisplayName("CLI --version option should output version info and exit with code 0")
    void testCliVersionOption() {
        CommandLine cmd = GocflCli.createCommandLine();
        StringWriter sw = new StringWriter();
        cmd.setOut(new PrintWriter(sw));

        int exitCode = cmd.execute("--version");
        assertThat(exitCode).isEqualTo(0);

        String output = sw.toString();
        assertThat(output).contains("gocfl-java ");
        assertThat(output).contains("OCFL Specification: ");
    }
}
