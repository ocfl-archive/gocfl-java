package org.gocfl.ocfl.factory.impl.v20;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryObject;
import org.gocfl.ocfl.factory.impl.AbstractFactoryObject;
import org.gocfl.ocfl.inventory.InventorySpec;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Object Factory implementation for OCFL 2.0.
 */
public class FactoryObjectV20 extends AbstractFactoryObject {

    /**
     * Constructs a default {@code FactoryObjectV20} with standard extension factory and no-op logger.
     */
    public FactoryObjectV20() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryObjectV20} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryObjectV20(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V2_0, InventorySpec.SPEC_2_0, extensionFactory, logger);
    }

    @Override
    public FactoryObject copy() {
        FactoryObjectV20 copy = new FactoryObjectV20(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
