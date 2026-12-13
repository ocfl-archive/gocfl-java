open module org.gocfl {
    requires transitive org.gocfl.utils;
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;
    requires com.google.common.jimfs;

    exports org.gocfl.ocfl;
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
