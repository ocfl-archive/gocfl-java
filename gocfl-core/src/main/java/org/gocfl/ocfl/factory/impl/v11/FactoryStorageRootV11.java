package org.gocfl.ocfl.factory.impl.v11;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryStorageRoot;
import org.gocfl.ocfl.factory.impl.AbstractFactoryStorageRoot;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Storage Root Factory implementation for OCFL 1.1.
 */
public class FactoryStorageRootV11 extends AbstractFactoryStorageRoot {

    /**
     * Constructs a default {@code FactoryStorageRootV11} with standard extension factory and no-op logger.
     */
    public FactoryStorageRootV11() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryStorageRootV11} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryStorageRootV11(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V1_1, extensionFactory, logger);
    }

    @Override
    public FactoryStorageRoot copy() {
        FactoryStorageRootV11 copy = new FactoryStorageRootV11(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
