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
package org.objectspace.gocfl.ocfl.storageroot.impl;

import org.objectspace.gocfl.ocfl.storageroot.StorageRoot;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootFactory;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.objectspace.gocfl.ocfl.storageroot.StorageRootLoader;
import org.objectspace.gocfl.ocfl.storageroot.impl.v10.StorageRootV10;
import org.objectspace.gocfl.ocfl.storageroot.impl.v11.StorageRootV11;
import org.objectspace.gocfl.ocfl.storageroot.impl.v20.StorageRootV20;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.Objects;

/**
 * Standard implementation of {@link StorageRootFactory}.
 */
public class DefaultStorageRootFactory implements StorageRootFactory {

    private final OcflVersion version;

    /**
     * Constructs a new {@code DefaultStorageRootFactory} for the specified OCFL version.
     *
     * @param version OCFL specification version
     */
    public DefaultStorageRootFactory(OcflVersion version) {
        this.version = Objects.requireNonNull(version, "version must not be null");
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public StorageRoot newStorageRoot() {
        return switch (version) {
            case V1_0 -> new StorageRootV10();
            case V1_1 -> new StorageRootV11();
            case V2_0 -> new StorageRootV20();
            default -> new StorageRootV11();
        };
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
