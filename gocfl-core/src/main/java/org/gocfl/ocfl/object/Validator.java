package org.gocfl.ocfl.object;

import java.io.Closeable;
import java.io.IOException;

/**
 * Interface for validating an OCFL object structure, version sequences, inventories, sidecars, and fixities.
 */
public interface Validator extends Closeable {

    /**
     * Executes full validation of the OCFL object.
     *
     * @throws IOException if validation encounters fatal I/O errors
     */
    void validate() throws IOException;

    /**
     * Sets the {@link OcflObject} to validate.
     *
     * @param object target object
     * @return this validator
     */
    Validator withObject(OcflObject object);
}
