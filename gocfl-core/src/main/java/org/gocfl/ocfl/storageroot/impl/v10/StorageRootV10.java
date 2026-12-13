package org.gocfl.ocfl.storageroot.impl.v10;

import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.impl.AbstractStorageRoot;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * OCFL v1.0 implementation of {@link org.gocfl.ocfl.storageroot.StorageRoot}.
 */
public class StorageRootV10 extends AbstractStorageRoot {

    /**
     * Constructs a new {@code StorageRootV10} with default factory {@link StorageRootFactoryV10#INSTANCE}.
     */
    public StorageRootV10() {
        this(StorageRootFactoryV10.INSTANCE);
    }

    /**
     * Constructs a new {@code StorageRootV10} with a custom factory.
     *
     * @param factory storage root factory
     */
    public StorageRootV10(StorageRootFactory factory) {
        super(OcflVersion.V1_0, factory);
    }
}
