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
 * Exception thrown when a file is not found within an OCFL object state.
 * <p>
 * Extends {@link FileNotFoundException} to maintain backward compatibility with standard I/O exception handling.
 */
public class OcflFileNotFoundException extends FileNotFoundException {

    private final String objectId;
    private final String logicalPath;

    public OcflFileNotFoundException(String objectId, String logicalPath) {
        super("File '" + logicalPath + "' not found in OCFL object: " + objectId);
        this.objectId = objectId;
        this.logicalPath = logicalPath;
    }

    public OcflFileNotFoundException(String objectId, String logicalPath, String message) {
        super(message);
        this.objectId = objectId;
        this.logicalPath = logicalPath;
    }

    /**
     * Returns the identifier of the OCFL object.
     *
     * @return object ID
     */
    public String getObjectId() {
        return objectId;
    }

    /**
     * Returns the logical path of the missing file.
     *
     * @return logical path
     */
    public String getLogicalPath() {
        return logicalPath;
    }
}
