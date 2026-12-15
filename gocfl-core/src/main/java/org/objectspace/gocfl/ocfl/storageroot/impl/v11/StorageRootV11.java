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
package org.objectspace.gocfl.ocfl.storageroot.impl.v11;

import org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory;
import org.objectspace.gocfl.ocfl.storageroot.impl.AbstractStorageRoot;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.1 implementation of {@link org.objectspace.gocfl.ocfl.storageroot.StorageRoot}.
 */
public class StorageRootV11 extends AbstractStorageRoot {

    /**
     * Constructs a new {@code StorageRootV11} with default factory {@link StorageRootFactoryV11#INSTANCE}.
     */
    public StorageRootV11() {
        this(StorageRootFactoryV11.INSTANCE);
    }

    /**
     * Constructs a new {@code StorageRootV11} with a custom factory.
     *
     * @param factory storage root factory
     */
    public StorageRootV11(StorageRootFactory factory) {
        super(OcflVersion.V1_1, factory);
    }
}
