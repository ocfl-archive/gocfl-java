package org.gocfl.ocfl.object;

import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.Closeable;
import java.io.IOException;

/**
 * Interface for mapping and accessing virtual filesystems of specific object versions.
 * <p>
 * Handles standard directory-based versions (OCFL 1.x) as well as archive-based version folders (e.g. zip in OCFL 2.0).
 */
public interface VersionFsMap extends Closeable {

    /**
     * Sets the base object virtual filesystem.
     *
     * @param baseFS base filesystem
     * @return this instance
     */
    VersionFsMap withBaseFS(ExtensionFileSystem baseFS);

    /**
     * Obtains the virtual filesystem rooted at the specified version directory.
     *
     * @param version version folder name (e.g. "v1", "v2")
     * @return version virtual filesystem
     * @throws IOException if resolution fails
     */
    ExtensionFileSystem getVersionFS(String version) throws IOException;
}
