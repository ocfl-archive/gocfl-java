package org.gocfl.ocfl.storageroot.impl;

import org.gocfl.ocfl.storageroot.StorageRoot;
import org.gocfl.ocfl.storageroot.StorageRootFactory;
import org.gocfl.ocfl.storageroot.StorageRootInitializer;
import org.gocfl.ocfl.storageroot.StorageRootLoader;
import org.gocfl.ocfl.storageroot.impl.v10.StorageRootV10;
import org.gocfl.ocfl.storageroot.impl.v11.StorageRootV11;
import org.gocfl.ocfl.storageroot.impl.v20.StorageRootV20;
import org.gocfl.ocfl.version.OcflVersion;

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
