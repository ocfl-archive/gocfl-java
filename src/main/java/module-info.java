open module org.gocfl {
    requires com.fasterxml.jackson.databind;
    requires org.slf4j;

    exports org.gocfl.ocfl.version;
    exports org.gocfl.ocfl.validation;
    exports org.gocfl.ocfl.inventory;
    exports org.gocfl.ocfl.inventory.impl;
    exports org.gocfl.ocfl.inventory.impl.v10;
    exports org.gocfl.ocfl.inventory.impl.v11;
    exports org.gocfl.ocfl.inventory.impl.v20;
    exports org.gocfl.ocfl.logger;
    exports org.gocfl.ocfl.logger.impl;
}
