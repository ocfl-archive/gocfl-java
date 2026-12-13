package org.gocfl.ocfl.storageroot.impl.v11;

import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.impl.AbstractStorageRoot;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.1 implementation of {@link org.gocfl.ocfl.storageroot.StorageRoot}.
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
