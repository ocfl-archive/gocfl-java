package org.gocfl.ocfl.object;

import org.gocfl.ocfl.inventory.DigestAlgorithm;

import java.io.Closeable;
import java.io.IOException;
import java.util.List;

/**
 * Interface for initializing a new OCFL object directory and root conformance declaration.
 */
public interface Initializer extends Closeable {

    /**
     * Initializes the object with the given ID, primary digest algorithm, and optional fixity algorithms.
     *
     * @param id               object identifier
     * @param digestAlgorithm  primary digest algorithm (e.g. SHA-512)
     * @param fixityAlgorithms optional fixity digest algorithms
     * @throws IOException if initialization fails
     */
    void init(String id, DigestAlgorithm digestAlgorithm, List<DigestAlgorithm> fixityAlgorithms) throws IOException;

    /**
     * Sets the {@link OcflObject} to initialize.
     *
     * @param object target object
     * @return this initializer
     */
    Initializer withObject(OcflObject object);
}
