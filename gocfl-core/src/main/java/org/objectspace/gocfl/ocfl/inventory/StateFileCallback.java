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
package org.objectspace.gocfl.ocfl.inventory;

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
