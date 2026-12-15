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
 * Standard and community extensions for the Oxford Common File Layout (OCFL).
 */
open module org.objectspace.gocfl.extensions {
    requires transitive org.objectspace.gocfl;
    requires transitive org.objectspace.gocfl.utils;
    requires com.google.common.jimfs;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.core;
    requires org.slf4j;
    requires java.desktop;
    requires java.net.http;
    requires org.objectspace.indexer;

    exports org.objectspace.gocfl.extensions;
    exports org.objectspace.gocfl.extensions.digest0001;
    exports org.objectspace.gocfl.extensions.layout0002;
    exports org.objectspace.gocfl.extensions.layout0003;
    exports org.objectspace.gocfl.extensions.layout0004;
    exports org.objectspace.gocfl.extensions.layout0006;
    exports org.objectspace.gocfl.extensions.layout0007;
    exports org.objectspace.gocfl.extensions.digest0009;
    exports org.objectspace.gocfl.extensions.layout0010;
    exports org.objectspace.gocfl.extensions.layout0011;
    exports org.objectspace.gocfl.extensions.layout0012;
    exports org.objectspace.gocfl.extensions.contentsubpath;
    exports org.objectspace.gocfl.extensions.filesystem;
    exports org.objectspace.gocfl.extensions.metafile;
    exports org.objectspace.gocfl.extensions.thumbnail;
    exports org.objectspace.gocfl.extensions.timestamp;
    exports org.objectspace.gocfl.extensions.mets;
    exports org.objectspace.gocfl.extensions.indexer;
}
