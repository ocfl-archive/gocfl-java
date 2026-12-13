package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;
import org.gocfl.ocfl.extension.io.ExtensionFileSystem;

import java.io.IOException;
import java.util.Map;

/**
 * Hook interface for extensions providing technical or domain metadata for objects or files.
 */
public interface ExtensionMetadata extends Extension {

    String HOOK_NAME = "Metadata";

    /**
     * Extracts and returns metadata maps provided by this extension.
     *
     * @param fsys   virtual file system of the object or storage root
     * @param object object reference
     * @return map of metadata key to metadata object
     * @throws IOException if extraction fails
     */
    Map<String, Object> getMetadata(ExtensionFileSystem fsys, Object object) throws IOException;
}
