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
package org.objectspace.gocfl.ocfl.factory.impl.v10;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryObject;
import org.objectspace.gocfl.ocfl.factory.impl.AbstractFactoryObject;
import org.objectspace.gocfl.ocfl.inventory.InventorySpec;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Object Factory implementation for OCFL 1.0.
 */
public class FactoryObjectV10 extends AbstractFactoryObject {

    /**
     * Constructs a default {@code FactoryObjectV10} with standard extension factory and no-op logger.
     */
    public FactoryObjectV10() {
        this(ExtensionFactory.create(), OcflLogger.nop());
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
