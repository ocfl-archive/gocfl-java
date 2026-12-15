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

import picocli.CommandLine.IVersionProvider;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Provides the application version information for the CLI, including
 * build-time Git commit and repository metadata when available.
 *
 * @author Juergen Enge
 */
public class VersionProvider implements IVersionProvider {

    private static final String GIT_PROPERTIES_RESOURCE = "/git.properties";

    @Override
    public String[] getVersion() {
        Properties gitProps = loadGitProperties();

        String version = gitProps.getProperty("git.build.version");
        if (version == null || version.isBlank()) {
            Package pkg = GocflCli.class.getPackage();
            version = (pkg != null && pkg.getImplementationVersion() != null)
                    ? pkg.getImplementationVersion()
                    : "1.0.0-SNAPSHOT";
        }

        String commitAbbrev = gitProps.getProperty("git.commit.id.abbrev");
        String commitFull = gitProps.getProperty("git.commit.id");
        String commitId = (commitAbbrev != null && !commitAbbrev.isBlank()) ? commitAbbrev : commitFull;
        String commitTime = gitProps.getProperty("git.commit.time");
        String branch = gitProps.getProperty("git.branch");
        String dirty = gitProps.getProperty("git.dirty");
        String describe = gitProps.getProperty("git.commit.id.describe");

        StringBuilder mainLine = new StringBuilder("gocfl-java ").append(version);
        if (commitId != null && !commitId.isBlank()) {
            mainLine.append(" (commit: ").append(commitId);
            if ("true".equalsIgnoreCase(dirty) && (describe == null || !describe.contains("-dirty"))) {
                mainLine.append("-dirty");
            }
            if (commitTime != null && !commitTime.isBlank()) {
                mainLine.append(", ").append(commitTime);
            }
            mainLine.append(")");
        }

        List<String> lines = new ArrayList<>();
        lines.add(mainLine.toString());
        if (branch != null && !branch.isBlank() && !"HEAD".equalsIgnoreCase(branch)) {
            lines.add("Git Branch: " + branch);
        }
        lines.add("OCFL Specification: 1.0, 1.1 (2.0 prepared / draft)");
        lines.add("JVM: " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
        lines.add("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")");

        return lines.toArray(new String[0]);
    }

    static Properties loadGitProperties() {
        Properties props = new Properties();
        try (InputStream in = VersionProvider.class.getResourceAsStream(GIT_PROPERTIES_RESOURCE)) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception ignored) {
            // Gracefully ignore if git.properties is not available
        }
        return props;
    }
}
