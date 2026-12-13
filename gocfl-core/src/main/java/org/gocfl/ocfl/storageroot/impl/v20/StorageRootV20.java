package org.gocfl.ocfl.storageroot.impl.v20;

import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.impl.AbstractStorageRoot;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v2.0 implementation of {@link org.gocfl.ocfl.storageroot.StorageRoot}.
 */
public class StorageRootV20 extends AbstractStorageRoot {

    /**
     * Constructs a new {@code StorageRootV20} with default factory {@link StorageRootFactoryV20#INSTANCE}.
     */
    public StorageRootV20() {
        this(StorageRootFactoryV20.INSTANCE);
    }

    /**
     * Constructs a new {@code StorageRootV20} with a custom factory.
     *
     * @param factory storage root factory
     */
    public StorageRootV20(StorageRootFactory factory) {
        super(OcflVersion.V2_0, factory);
    }
}
