package org.gocfl.ocfl.storageroot.impl.v10;

import org.gocfl.ocfl.storageroot.StorageRoot;
import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.gocfl.ocfl.storageroot.StorageRootLoader;
import org.gocfl.ocfl.storageroot.impl.DefaultStorageRootInitializer;
import org.gocfl.ocfl.storageroot.impl.DefaultStorageRootLoader;
import org.gocfl.ocfl.version.OcflVersion;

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
