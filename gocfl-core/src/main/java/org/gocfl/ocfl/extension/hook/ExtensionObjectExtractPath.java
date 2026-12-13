package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for extensions that manipulate external extraction paths.
 */
public interface ExtensionObjectExtractPath extends Extension {

    String HOOK_NAME = "ObjectExtractPath";

    /**
     * Builds or transforms the extraction destination path for a content file.
     *
     * @param originalPath original relative file path
     * @param area         content area name (or empty/null)
     * @return transformed extract path
     * @throws IOException if calculation fails
     */
    String buildObjectExtractPath(String originalPath, String area) throws IOException;
}
