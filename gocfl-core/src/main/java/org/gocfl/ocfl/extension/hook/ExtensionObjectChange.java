package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for lifecycle events when an OCFL object is being modified or a new version is created.
 */
public interface ExtensionObjectChange extends Extension {

    String HOOK_NAME = "ObjectChange";

    default void updateObjectBefore() throws IOException {}
    default void updateObjectAfter() throws IOException {}
}
