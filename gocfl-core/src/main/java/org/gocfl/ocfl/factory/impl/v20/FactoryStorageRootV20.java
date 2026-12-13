package org.gocfl.ocfl.factory.impl.v20;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryStorageRoot;
import org.gocfl.ocfl.factory.impl.AbstractFactoryStorageRoot;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Storage Root Factory implementation for OCFL 2.0.
 */
public class FactoryStorageRootV20 extends AbstractFactoryStorageRoot {

    /**
     * Constructs a default {@code FactoryStorageRootV20} with standard extension factory and no-op logger.
     */
    public FactoryStorageRootV20() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryStorageRootV20} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryStorageRootV20(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V2_0, extensionFactory, logger);
    }

    @Override
    public FactoryStorageRoot copy() {
        FactoryStorageRootV20 copy = new FactoryStorageRootV20(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
