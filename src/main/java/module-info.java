open module org.gocfl {
    requires com.fasterxml.jackson.databind;

    exports org.gocfl.ocfl.version;
    exports org.gocfl.ocfl.validation;
    exports org.gocfl.ocfl.inventory;
    exports org.gocfl.ocfl.inventory.impl;
    exports org.gocfl.ocfl.inventory.impl.v10;
    exports org.gocfl.ocfl.inventory.impl.v11;
    exports org.gocfl.ocfl.inventory.impl.v20;
}
