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

package org.objectspace.gocfl.ocfl.lock;

/**
 * Thrown when an OCFL object is currently locked by another owner.
 */
public class ObjectLockedException extends LockException {

    private final String objectId;
    private final String lockOwner;

    public ObjectLockedException(String objectId, String lockOwner) {
        super("OCFL object '" + objectId + "' is currently locked by owner: " + lockOwner);
        this.objectId = objectId;
        this.lockOwner = lockOwner;
    }

    public ObjectLockedException(String objectId, String lockOwner, Throwable cause) {
        super("OCFL object '" + objectId + "' is currently locked by owner: " + lockOwner, cause);
        this.objectId = objectId;
        this.lockOwner = lockOwner;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getLockOwner() {
        return lockOwner;
    }
}
