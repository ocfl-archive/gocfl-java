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

/**
 * Command line interface for GOCFL (Oxford Common File Layout) operations.
 */
open module org.objectspace.gocfl.cli {
    requires transitive org.objectspace.gocfl;
    requires transitive org.objectspace.gocfl.utils;
    requires transitive org.objectspace.gocfl.extensions;
    requires org.objectspace.filesystem.s3;
    requires org.objectspace.filesystem.config;
    requires software.amazon.awssdk.auth;
    requires software.amazon.awssdk.regions;
    requires info.picocli;
    requires org.slf4j;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.dataformat.toml;
    requires jdk.httpserver;
    requires gg.jte;
    requires gg.jte.runtime;
    requires java.desktop;
    requires java.net.http;

    exports org.objectspace.gocfl.cli;
    exports org.objectspace.gocfl.cli.cmd;
    exports org.objectspace.gocfl.cli.config;
    exports org.objectspace.gocfl.cli.fs;
    exports org.objectspace.gocfl.cli.display;
    exports org.objectspace.gocfl.cli.display.model;
}
