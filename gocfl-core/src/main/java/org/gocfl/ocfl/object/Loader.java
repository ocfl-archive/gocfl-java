package org.gocfl.ocfl.object;

import org.gocfl.ocfl.extension.ExtensionFactory;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.Closeable;
import java.io.IOException;

/**
 * Interface for loading an existing OCFL object, resolving root inventory and extensions.
 */
public interface Loader extends Closeable {

    /**
     * Loads the object inventory, extensions, and version structure.
     *
     * @throws IOException if loading fails
     */
    void load() throws IOException;

    /**
     * Sets the {@link OcflObject} to load.
     *
     * @param object target object
     * @return this loader
     */
    Loader withObject(OcflObject object);

    /**
     * Returns the underlying virtual filesystem.
     *
     * @return virtual filesystem
     */
    ExtensionFileSystem getFS();

    /**
     * Sets the {@link ExtensionFactory} for extension loading.
     *
     * @param factory extension factory
     * @return this loader
     */
    Loader setExtensionFactory(ExtensionFactory factory);
}
