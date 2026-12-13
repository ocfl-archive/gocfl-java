package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for extensions that manipulate the physical path of files within an object version content directory.
 */
public interface ExtensionObjectContentPath extends Extension {

    String HOOK_NAME = "ObjectContentPath";

    /**
     * Builds or transforms the manifest content path for an object file.
     *
     * @param originalPath original logical file path
     * @param area         content area name (or empty/null)
     * @return transformed manifest path
     * @throws IOException if calculation fails
     */
    String buildObjectManifestPath(String originalPath, String area) throws IOException;
}
