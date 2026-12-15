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

import java.io.IOException;
import java.time.Duration;

/**
 * No-op implementation of {@link ObjectLock} that bypasses synchronization.
 */
public enum NoOpObjectLock implements ObjectLock {
    INSTANCE;

    private static final LockHandle NO_OP_HANDLE = () -> {};

    @Override
    public LockHandle lockWrite(String objectId) {
        return NO_OP_HANDLE;
    }

    @Override
    public LockHandle lockWrite(String objectId, Duration timeout) {
        return NO_OP_HANDLE;
    }

    @Override
    public void doInWriteLock(String objectId, LockAction action) throws IOException {
        action.run();
    }

    @Override
    public <T> T doInWriteLock(String objectId, LockCallable<T> callable) throws IOException {
        return callable.call();
    }

    @Override
    public void doInWriteLock(String objectId, Duration timeout, LockAction action) throws IOException {
        action.run();
    }

    @Override
    public <T> T doInWriteLock(String objectId, Duration timeout, LockCallable<T> callable) throws IOException {
        return callable.call();
    }
}
