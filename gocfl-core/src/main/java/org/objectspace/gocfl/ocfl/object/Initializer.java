/*
 * Copyright 2026 University Library Basel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.objectspace.gocfl.ocfl.object;

import org.objectspace.gocfl.ocfl.inventory.DigestAlgorithm;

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
