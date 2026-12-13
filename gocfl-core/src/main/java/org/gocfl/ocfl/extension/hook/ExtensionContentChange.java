package org.gocfl.ocfl.extension.hook;

import org.gocfl.ocfl.extension.Extension;

import java.io.IOException;

/**
 * Hook interface for lifecycle events when content files are added, updated, or removed in an object version.
 */
public interface ExtensionContentChange extends Extension {

    String HOOK_NAME = "ContentChange";

    default void addFileBefore(String path, String area) throws IOException {}
    default void updateFileBefore(String path, String area) throws IOException {}
    default void deleteFileBefore(String path, String area) throws IOException {}

    default void addFileAfter(String path, String area) throws IOException {}
    default void updateFileAfter(String path, String area) throws IOException {}
    default void deleteFileAfter(String path, String area) throws IOException {}
}
