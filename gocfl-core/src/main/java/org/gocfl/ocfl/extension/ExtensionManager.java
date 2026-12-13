package org.gocfl.ocfl.extension;

import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.IOException;
import java.util.List;

/**
 * Base interface for an OCFL extension manager that orchestrates, sorts, and excludes active extensions.
 */
public interface ExtensionManager extends Extension {

    /**
     * Returns an unmodifiable list of all extensions managed by this manager.
     *
     * @return list of active extensions
     */
    List<Extension> getExtensions();

    /**
     * Adds an extension to be managed.
     *
     * @param extension the extension to add
     * @throws IllegalArgumentException or IOException if the extension cannot be added
     */
    void add(Extension extension);

    /**
     * Organizes and finalizes all registered extensions according to configured sort and exclusion rules.
     */
    void finalizeManager();

    /**
     * Returns the configuration for a specific extension by name.
     *
     * @param extensionName unique extension name
     * @return configuration object
     * @throws IllegalArgumentException if the extension is not active
     */
    Object getConfigName(String extensionName);

    /**
     * Sets the initial extension associated with this manager.
     *
     * @param initial initial extension instance
     */
    void setInitial(InitialExtension initial);

    /**
     * Returns the initial extension associated with this manager.
     *
     * @return initial extension instance or {@code null}
     */
    InitialExtension getInitial();

    /**
     * Writes the storage root layout configurations for all active layout extensions.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void storeRootLayout(ExtensionFileSystem fsys) throws IOException;

    /**
     * Writes the top-level {@code ocfl_layout.json} configuration.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void writeLayout(ExtensionFileSystem fsys) throws IOException;
}
