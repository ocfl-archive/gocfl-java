package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for extensions that manipulate the logical path stored in the version inventory state.
 */
public interface ExtensionObjectStatePath extends Extension {

    String HOOK_NAME = "ObjectStatePath";

    /**
     * Builds or transforms the version state path for an object file.
     *
     * @param originalPath original logical file path
     * @param area         content area name (or empty/null)
     * @return transformed state path
     * @throws IOException if calculation fails
     */
    String buildObjectStatePath(String originalPath, String area) throws IOException;
}
