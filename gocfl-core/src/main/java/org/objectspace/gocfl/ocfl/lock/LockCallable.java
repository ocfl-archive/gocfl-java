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

/**
 * Functional interface for executing a value-returning task within a write lock.
 *
 * @param <T> the result type
 */
@FunctionalInterface
public interface LockCallable<T> {

    /**
     * Executes the task while holding the lock and returns a result.
     *
     * @return the result of the computation
     * @throws IOException if an I/O or locking error occurs
     */
    T call() throws IOException;
}
