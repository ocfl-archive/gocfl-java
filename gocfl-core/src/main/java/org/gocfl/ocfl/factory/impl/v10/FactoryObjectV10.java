package org.gocfl.ocfl.factory.impl.v10;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.factory.FactoryObject;
import org.gocfl.ocfl.factory.impl.AbstractFactoryObject;
import org.gocfl.ocfl.inventory.InventorySpec;
import org.gocfl.ocfl.logger.OcflLogger;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Object Factory implementation for OCFL 1.0.
 */
public class FactoryObjectV10 extends AbstractFactoryObject {

    /**
     * Constructs a default {@code FactoryObjectV10} with standard extension factory and no-op logger.
     */
    public FactoryObjectV10() {
        this(ExtensionFactory.getDefault(), OcflLogger.nop());
    }

    /**
     * Constructs a {@code FactoryObjectV10} with custom extension factory and logger.
     *
     * @param extensionFactory extension factory
     * @param logger OCFL logger
     */
    public FactoryObjectV10(ExtensionFactory extensionFactory, OcflLogger logger) {
        super(OcflVersion.V1_0, InventorySpec.SPEC_1_0, extensionFactory, logger);
    }

    @Override
    public FactoryObject copy() {
        FactoryObjectV10 copy = new FactoryObjectV10(extensionFactory, logger);
        copy.withConfig(config);
        return copy;
    }
}
