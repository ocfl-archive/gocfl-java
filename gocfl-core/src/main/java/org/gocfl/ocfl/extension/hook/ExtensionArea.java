package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

/**
 * Hook interface for extensions managing dedicated content areas within an object.
 */
public interface ExtensionArea extends Extension {

    String HOOK_NAME = "Area";

    /**
     * Returns the relative path for the specified content area.
     *
     * @param area area name
     * @return internal relative path
     */
    String getAreaPath(String area);
}
