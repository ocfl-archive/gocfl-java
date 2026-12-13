package org.gocfl.ocfl.storageroot;

import org.gocfl.ocfl.storageroot.impl.DefaultStorageRootFactory;
import org.gocfl.ocfl.storageroot.impl.v10.StorageRootFactoryV10;
import org.gocfl.ocfl.storageroot.impl.v11.StorageRootFactoryV11;
import org.gocfl.ocfl.storageroot.impl.v20.StorageRootFactoryV20;
import org.gocfl.ocfl.version.OcflVersion;

/**
 * Factory interface for creating versions of {@link StorageRoot}, {@link StorageRootLoader},
 * and {@link StorageRootInitializer}.
 */
public interface StorageRootFactory {

    /**
     * Returns the OCFL specification version associated with this factory.
     *
     * @return OCFL version
     */
    OcflVersion getVersion();

    /**
     * Creates a new uninitialized {@link StorageRoot} instance.
     *
     * @return new storage root
     */
    StorageRoot newStorageRoot();

    /**
     * Creates a new {@link StorageRootLoader} instance for this version.
     *
     * @return new storage root loader
     */
    StorageRootLoader newStorageRootLoader();

    /**
     * Creates a new {@link StorageRootInitializer} instance for this version.
     *
     * @return new storage root initializer
     */
    StorageRootInitializer newStorageRootInitializer();

    /**
     * Returns the appropriate {@link StorageRootFactory} for the specified OCFL version.
     *
     * @param version OCFL version
     * @return storage root factory for version
     */
    static StorageRootFactory forVersion(OcflVersion version) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        return switch (version) {
            case V1_0 -> StorageRootFactoryV10.INSTANCE;
            case V1_1 -> StorageRootFactoryV11.INSTANCE;
            case V2_0 -> StorageRootFactoryV20.INSTANCE;
            default -> new DefaultStorageRootFactory(version);
        };
    }
}
