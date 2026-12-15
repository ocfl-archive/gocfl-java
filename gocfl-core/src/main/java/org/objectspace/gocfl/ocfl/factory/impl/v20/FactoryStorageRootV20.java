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
package org.objectspace.gocfl.ocfl.factory.impl.v20;

import org.objectspace.gocfl.ocfl.extension.ExtensionFactory;
import org.objectspace.gocfl.ocfl.factory.FactoryStorageRoot;
import org.objectspace.gocfl.ocfl.factory.impl.AbstractFactoryStorageRoot;
import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Unified Storage Root Factory implementation for OCFL 2.0.
 */
public class FactoryStorageRootV20 extends AbstractFactoryStorageRoot {

    /**
     * Constructs a default {@code FactoryStorageRootV20} with standard extension factory and no-op logger.
     */
    public FactoryStorageRootV20() {
        this(ExtensionFactory.create(), OcflLogger.nop());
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
