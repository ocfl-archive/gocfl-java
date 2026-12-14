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
open module org.gocfl {
    requires transitive org.gocfl.utils;
    requires transitive java.sql;
    requires java.naming;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;
    requires com.google.common.jimfs;

    exports org.gocfl.ocfl;
    exports org.gocfl.ocfl.repository;
    exports org.gocfl.ocfl.lock;
    exports org.gocfl.ocfl.cache;
    exports org.gocfl.ocfl.metadata;
    exports org.gocfl.ocfl.version;
    exports org.gocfl.ocfl.validation;
    exports org.gocfl.ocfl.inventory;
    exports org.gocfl.ocfl.inventory.impl;
    exports org.gocfl.ocfl.inventory.impl.v10;
    exports org.gocfl.ocfl.inventory.impl.v11;
    exports org.gocfl.ocfl.inventory.impl.v20;
    exports org.gocfl.ocfl.logger;
    exports org.gocfl.ocfl.logger.impl;
    exports org.gocfl.ocfl.extension;
    exports org.gocfl.ocfl.extension.config;
    exports org.gocfl.ocfl.extension.hook;
    exports org.gocfl.ocfl.extension.impl;
    exports org.gocfl.ocfl.extension.io;
    exports org.gocfl.extensions.initial;
    exports org.gocfl.extensions.manager;
    exports org.gocfl.ocfl.storageroot;
    exports org.gocfl.ocfl.storageroot.impl;
    exports org.gocfl.ocfl.storageroot.impl.v10;
    exports org.gocfl.ocfl.storageroot.impl.v11;
    exports org.gocfl.ocfl.storageroot.impl.v20;
    exports org.gocfl.ocfl.object;
    exports org.gocfl.ocfl.object.impl;
    exports org.gocfl.ocfl.object.impl.v10;
    exports org.gocfl.ocfl.object.impl.v11;
    exports org.gocfl.ocfl.object.impl.v20;
    exports org.gocfl.ocfl.factory;
    exports org.gocfl.ocfl.factory.impl;
    exports org.gocfl.ocfl.factory.impl.v10;
    exports org.gocfl.ocfl.factory.impl.v11;
    exports org.gocfl.ocfl.factory.impl.v20;
}
