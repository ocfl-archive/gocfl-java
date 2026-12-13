package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.IOException;

/**
 * Hook interface for extensions that customize object paths in storage roots (e.g. storage layouts).
 */
public interface ExtensionStorageRootPath extends Extension {

    String HOOK_NAME = "StorageRootPath";

    /**
     * Builds or transforms the storage root path for an object ID.
     *
     * @param storageRoot storage root reference
     * @param objectId    the object identifier
     * @return relative path in the storage root
     * @throws IOException if calculation fails
     */
    String buildStorageRootPath(Object storageRoot, String objectId) throws IOException;

    /**
     * Writes the {@code ocfl_layout.json} configuration to the storage root.
     *
     * @param fsys virtual file system of the storage root
     * @throws IOException if writing fails
     */
    void writeLayout(ExtensionFileSystem fsys) throws IOException;
}
