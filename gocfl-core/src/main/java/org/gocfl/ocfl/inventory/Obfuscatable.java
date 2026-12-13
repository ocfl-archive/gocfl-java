package org.gocfl.ocfl.inventory;

/**
 * Interface for metadata elements or extension data that support obfuscating sensitive information.
 */
public interface Obfuscatable {

    /**
     * Replaces sensitive information with randomized or sanitized identifiers.
     *
     * @throws Exception if obfuscation fails
     */
    void obfuscate() throws Exception;
}
