package org.gocfl.ocfl.factory.impl.v10;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryStorageRoot;
import org.gocfl.ocfl.factory.impl.AbstractFactoryStorageRoot;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Storage Root Factory implementation for OCFL 1.0.
 */
public class FactoryStorageRootV10 extends AbstractFactoryStorageRoot {

    /**
     * Constructs a default {@code FactoryStorageRootV10} with standard extension factory and no-op logger.
     */
    public FactoryStorageRootV10() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryStorageRootV10} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryStorageRootV10(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V1_0, extensionFactory, logger);
    }

    @Override
    public FactoryStorageRoot copy() {
        FactoryStorageRootV10 copy = new FactoryStorageRootV10(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
