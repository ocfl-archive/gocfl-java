package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for extensions that can trigger and create additional object versions (e.g. migration extensions).
 */
public interface ExtensionNewVersion extends Extension {

    String HOOK_NAME = "Version";

    /**
     * Checks if this extension requires a new version to be created.
     *
     * @return {@code true} if a new version is required
     */
    boolean needNewVersion();

    /**
     * Executes the creation and population of the new version.
     *
     * @throws IOException if version creation fails
     */
    void doNewVersion() throws IOException;
}
