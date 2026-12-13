package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;
import java.io.InputStream;

/**
 * Hook interface for extensions processing data streams on-the-fly.
 */
public interface ExtensionStream extends Extension {

    String HOOK_NAME = "Stream";

    /**
     * Streams object or content data to the extension.
     *
     * @param stream input stream of data
     * @throws IOException if streaming fails
     */
    void streamObject(InputStream stream) throws IOException;
}
