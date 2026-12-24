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
open module org.objectspace.gocfl {
    requires transitive org.objectspace.gocfl.utils;
    requires transitive org.objectspace.filesystem;
    requires transitive java.sql;
    requires java.naming;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;

    exports org.objectspace.gocfl.ocfl;
    exports org.objectspace.gocfl.ocfl.repository;
    exports org.objectspace.gocfl.ocfl.lock;
    exports org.objectspace.gocfl.ocfl.cache;
    exports org.objectspace.gocfl.ocfl.metadata;
    exports org.objectspace.gocfl.ocfl.version;
    exports org.objectspace.gocfl.ocfl.validation;
    exports org.objectspace.gocfl.ocfl.inventory;
    exports org.objectspace.gocfl.ocfl.inventory.impl;
    exports org.objectspace.gocfl.ocfl.inventory.impl.v10;
    exports org.objectspace.gocfl.ocfl.inventory.impl.v11;
    exports org.objectspace.gocfl.ocfl.inventory.impl.v20;
    exports org.objectspace.gocfl.ocfl.logger;
    exports org.objectspace.gocfl.ocfl.logger.impl;
    exports org.objectspace.gocfl.ocfl.extension;
    exports org.objectspace.gocfl.ocfl.extension.config;
    exports org.objectspace.gocfl.ocfl.extension.hook;
    exports org.objectspace.gocfl.ocfl.extension.impl;
    exports org.objectspace.gocfl.ocfl.extension.io;
    exports org.objectspace.gocfl.extensions.initial;
    exports org.objectspace.gocfl.extensions.manager;
    exports org.objectspace.gocfl.ocfl.storageroot;
    exports org.objectspace.gocfl.ocfl.storageroot.impl;
    exports org.objectspace.gocfl.ocfl.storageroot.impl.v10;
    exports org.objectspace.gocfl.ocfl.storageroot.impl.v11;
    exports org.objectspace.gocfl.ocfl.storageroot.impl.v20;
    exports org.objectspace.gocfl.ocfl.object;
    exports org.objectspace.gocfl.ocfl.object.impl;
    exports org.objectspace.gocfl.ocfl.object.impl.v10;
    exports org.objectspace.gocfl.ocfl.object.impl.v11;
    exports org.objectspace.gocfl.ocfl.object.impl.v20;
    exports org.objectspace.gocfl.ocfl.factory;
    exports org.objectspace.gocfl.ocfl.factory.impl;
    exports org.objectspace.gocfl.ocfl.factory.impl.v10;
    exports org.objectspace.gocfl.ocfl.factory.impl.v11;
    exports org.objectspace.gocfl.ocfl.factory.impl.v20;
}
