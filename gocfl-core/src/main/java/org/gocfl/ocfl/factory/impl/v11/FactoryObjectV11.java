package org.gocfl.ocfl.factory.impl.v11;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryObject;
import org.gocfl.ocfl.factory.impl.AbstractFactoryObject;
import org.gocfl.ocfl.inventory.InventorySpec;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Object Factory implementation for OCFL 1.1.
 */
public class FactoryObjectV11 extends AbstractFactoryObject {

    /**
     * Constructs a default {@code FactoryObjectV11} with standard extension factory and no-op logger.
     */
    public FactoryObjectV11() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryObjectV11} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryObjectV11(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V1_1, InventorySpec.SPEC_1_1, extensionFactory, logger);
    }

    @Override
    public FactoryObject copy() {
        FactoryObjectV11 copy = new FactoryObjectV11(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
