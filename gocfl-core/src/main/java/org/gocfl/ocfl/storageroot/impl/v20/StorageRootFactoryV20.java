package org.gocfl.ocfl.storageroot.impl.v20;

import org.gocfl.ocfl.storageroot.StorageRoot;
import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.gocfl.ocfl.storageroot.StorageRootLoader;
import org.gocfl.ocfl.storageroot.impl.DefaultStorageRootInitializer;
import org.gocfl.ocfl.storageroot.impl.DefaultStorageRootLoader;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Factory for OCFL v2.0 storage roots.
 */
public final class StorageRootFactoryV20 implements StorageRootFactory {

    public static final StorageRootFactoryV20 INSTANCE = new StorageRootFactoryV20();

    private StorageRootFactoryV20() {
    }

    @Override
    public OcflVersion getVersion() {
        return OcflVersion.V2_0;
    }

    @Override
    public StorageRoot newStorageRoot() {
        return new StorageRootV20(this);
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
