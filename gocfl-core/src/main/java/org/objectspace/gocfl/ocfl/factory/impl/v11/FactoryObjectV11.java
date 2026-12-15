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
package org.objectspace.gocfl.ocfl.factory.impl.v11;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryObject;
import org.objectspace.gocfl.ocfl.factory.impl.AbstractFactoryObject;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Object Factory implementation for OCFL 1.1.
 */
public class FactoryObjectV11 extends AbstractFactoryObject {

    /**
     * Constructs a default {@code FactoryObjectV11} with standard extension factory and no-op logger.
     */
    public FactoryObjectV11() {
        this(ExtensionFactory.create(), OcflLogger.nop());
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
