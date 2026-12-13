package org.gocfl.ocfl.inventory;

import java.util.List;

/**
 * Callback functional interface for iterating over files across internal manifest paths and external state paths.
 */
@FunctionalInterface
public interface StateFileCallback {

    /**
     * Invoked for each file entry.
     *
     * @param internalPaths list of physical file paths in storage (from manifest)
     * @param externalPaths list of logical file paths in version state
     * @param digest content digest
     * @throws Exception if processing fails
     */
    void onFile(List<String> internalPaths, List<String> externalPaths, String digest) throws Exception;

    /**
     * Consumer adapter method.
     */
    default void accept(List<String> internalPaths, List<String> externalPaths, String digest) {
        try {
            onFile(internalPaths, externalPaths, digest);
        } catch (Exception e) {
            throw new RuntimeException("StateFileCallback error: " + e.getMessage(), e);
        }
    }
}
