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
package org.objectspace.gocfl.ocfl.storageroot.impl.v10;

import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.storageroot.impl.DefaultStorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.impl.DefaultStorageRootLoader;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for OCFL v1.0 storage roots.
 */
public final class StorageRootFactoryV10 implements StorageRootFactory {

    public static final StorageRootFactoryV10 INSTANCE = new StorageRootFactoryV10();

    private StorageRootFactoryV10() {
    }

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V1_0;
    }

    @Override
    public StorageRoot newStorageRoot() {
        return new StorageRootV10(this);
    }

    @Override
    public StorageRootLoader newStorageRootLoader() {
        return new DefaultStorageRootLoader();
    }

    @Override
    public StorageRootInitializer newStorageRootInitializer() {
        return new DefaultStorageRootInitializer();
    }
}
