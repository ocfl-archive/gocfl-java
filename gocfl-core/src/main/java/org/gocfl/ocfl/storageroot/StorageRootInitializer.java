package org.gocfl.ocfl.storageroot;

import java.io.Closeable;
import java.io.IOException;

/**
 * Initializer interface responsible for creating and bootstrapping a new OCFL storage root directory,
 * writing conformance declarations (e.g. {@code 0=ocfl_1.1}), writing specification documents,
 * and initializing extension configurations and storage layout.
 */
public interface StorageRootInitializer extends Closeable {

    /**
     * Initializes the storage root directory structure, conformance file, extensions, and layout.
     *
     * @throws IOException if initialization fails
     */
    void init() throws IOException;

    /**
     * Attaches the {@link StorageRoot} to be initialized.
     *
     * @param storageRoot target storage root
     * @return this initializer for chaining
     */
    StorageRootInitializer setStorageRoot(StorageRoot storageRoot);
}
