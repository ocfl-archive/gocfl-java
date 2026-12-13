package org.gocfl.ocfl.storageroot;

import org.gocfl.ocfl.extension.ExtensionFactory;

import java.io.Closeable;
import java.io.IOException;

/**
 * Loader interface responsible for reading, checking and loading an existing OCFL storage root
 * and configuring its {@link org.gocfl.ocfl.extension.ExtensionManager}.
 */
public interface StorageRootLoader extends Closeable {

    /**
     * Reads the storage root configuration, detects version conformance, and loads extensions.
     *
     * @throws IOException if loading fails
     */
    void load() throws IOException;

    /**
     * Attaches the {@link StorageRoot} to be loaded.
     *
     * @param storageRoot target storage root
     * @return this loader for chaining
     */
    StorageRootLoader setStorageRoot(StorageRoot storageRoot);

    /**
     * Configures the {@link ExtensionFactory} used for loading extension managers.
     *
     * @param extensionFactory factory for extension instantiation
     * @return this loader for chaining
     */
    StorageRootLoader setExtensionFactory(ExtensionFactory extensionFactory);
}
