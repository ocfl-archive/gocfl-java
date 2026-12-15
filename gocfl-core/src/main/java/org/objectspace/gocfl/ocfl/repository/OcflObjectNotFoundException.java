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
package org.objectspace.gocfl.ocfl.repository;

import java.io.FileNotFoundException;

/**
 * Exception thrown when an OCFL object is not found in the repository.
 * <p>
 * Extends {@link FileNotFoundException} to maintain backward compatibility with standard I/O exception handling.
 */
public class OcflObjectNotFoundException extends FileNotFoundException {

    private final String objectId;

    public OcflObjectNotFoundException(String objectId) {
        super("OCFL object not found in repository: " + objectId);
        this.objectId = objectId;
    }

    public OcflObjectNotFoundException(String objectId, String message) {
        super(message);
        this.objectId = objectId;
    }

    /**
     * Returns the identifier of the missing OCFL object.
     *
     * @return object ID
     */
    public String getObjectId() {
        return objectId;
    }
}
