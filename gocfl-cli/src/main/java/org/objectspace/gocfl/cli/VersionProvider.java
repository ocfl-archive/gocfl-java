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

/**
 * Provides the application version information for the CLI.
 *
 * @author Juergen Enge
 */
public class VersionProvider implements IVersionProvider {

    @Override
    public String[] getVersion() {
        Package pkg = GocflCli.class.getPackage();
        String version = (pkg != null && pkg.getImplementationVersion() != null)
                ? pkg.getImplementationVersion()
                : "1.0.0-SNAPSHOT";

        return new String[]{
                "gocfl-java " + version,
                "OCFL Specification: 1.0, 1.1 (2.0 prepared / draft)",
                "JVM: " + System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")",
                "OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")"
        };
    }
}
