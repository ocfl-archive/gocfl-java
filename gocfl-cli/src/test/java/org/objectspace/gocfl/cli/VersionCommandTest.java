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

import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("VersionCommand and BuildInfo Tests")
public class VersionCommandTest {

    @Test
    @DisplayName("Should parse direct non-test dependencies and resolve versions")
    void testParseDirectDependencies() throws Exception {
        String samplePom = """
                <project>
                    <properties>
                        <custom.version>2.3.4</custom.version>
                    </properties>
                    <dependencies>
                        <dependency>
                            <groupId>org.example</groupId>
                            <artifactId>direct-lib</artifactId>
                            <version>${custom.version}</version>
                        </dependency>
                        <dependency>
                            <groupId>org.example</groupId>
                            <artifactId>managed-lib</artifactId>
                        </dependency>
                        <dependency>
                            <groupId>org.example</groupId>
                            <artifactId>test-lib</artifactId>
                            <version>9.9.9</version>
                            <scope>test</scope>
                        </dependency>
                        <dependency>
                            <groupId>org.example</groupId>
                            <artifactId>provided-lib</artifactId>
                            <version>8.8.8</version>
                            <scope>provided</scope>
                        </dependency>
                    </dependencies>
                </project>
                """;

        List<BuildInfo.DependencyInfo> deps = BuildInfo.parseDirectDependencies(
                new ByteArrayInputStream(samplePom.getBytes(StandardCharsets.UTF_8)),
                Map.of("org.example:managed-lib", "1.2.3"),
                "1.0.0-SNAPSHOT"
        );

        assertThat(deps).containsExactly(
                new BuildInfo.DependencyInfo("org.example:direct-lib", "2.3.4"),
                new BuildInfo.DependencyInfo("org.example:managed-lib", "1.2.3")
        );
    }

    @Test
    @DisplayName("Should format build metadata in go.mod-like format")
    void testFormatVersionInfo() {
        BuildInfo.BuildMetadata meta = new BuildInfo.BuildMetadata(
                "org.objectspace.gocfl:gocfl-cli",
                "1.2.3",
                "21.0.5",
                "abcdef123456",
                "2026-12-26T12:00:00Z",
                "true",
                List.of(
                        new BuildInfo.DependencyInfo("org.objectspace.gocfl:gocfl-core", "1.2.3"),
                        new BuildInfo.DependencyInfo("info.picocli:picocli", "4.7.6")
                )
        );

        String formatted = BuildInfo.formatVersionInfo(meta);
        String expected = """
                module org.objectspace.gocfl:gocfl-cli 1.2.3
                java 21.0.5
                vcs.revision abcdef123456
                vcs.time 2026-12-26T12:00:00Z
                vcs.modified true

                require (
                	org.objectspace.gocfl:gocfl-core 1.2.3
                	info.picocli:picocli 4.7.6
                )
                """;
        assertThat(formatted).isEqualTo(expected);
    }

    @Test
    @DisplayName("CLI version subcommand should print module, java, and direct dependencies")
    void testVersionSubcommand() {
        CommandLine cmd = GocflCli.createCommandLine();
        StringWriter sw = new StringWriter();
        cmd.setOut(new PrintWriter(sw));

        int exitCode = cmd.execute("version");
        assertThat(exitCode).isZero();

        String output = sw.toString();
        assertThat(output).contains("module org.objectspace.gocfl:gocfl-cli ");
        assertThat(output).contains("java ");
        assertThat(output).contains("require (");
        assertThat(output).contains("\torg.objectspace.gocfl:gocfl-core ");
        assertThat(output).contains("\tinfo.picocli:picocli ");
        assertThat(output).doesNotContain("junit-jupiter");
    }
}
