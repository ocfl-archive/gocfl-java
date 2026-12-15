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
package org.objectspace.gocfl.utils.concurrentwriter;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;

/**
 * Standard {@link WriterRunner} implementation that streams all bytes from the input pipe
 * directly into a destination {@link OutputStream}.
 */
public class GenericCopyRunner implements WriterRunner {

    private final OutputStream target;
    private final String name;
    private volatile Throwable error;

    /**
     * Constructs a new GenericCopyRunner with the specified target output stream and descriptive name.
     *
     * @param target the target output stream to write copied data into
     * @param name   the runner name identifier
     */
    public GenericCopyRunner(OutputStream target, String name) {
        this.target = Objects.requireNonNull(target, "target OutputStream must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
    }

    /**
     * Constructs a GenericCopyRunner with a default name.
     *
     * @param target the target output stream
     */
    public GenericCopyRunner(OutputStream target) {
        this(target, "GenericCopyRunner");
    }

    @Override
    public void run(InputStream input) throws Exception {
        try {
            input.transferTo(target);
            target.flush();
        } catch (Throwable t) {
            this.error = t;
            throw t;
        }
    }

    @Override
    public String getName() {
        return name;
    }

    /**
     * Returns the target {@link OutputStream}.
     *
     * @return the destination output stream
     */
    public OutputStream getTarget() {
        return target;
    }

    /**
     * Returns any error encountered during stream copying, or {@code null} if completed successfully.
     *
     * @return copy error or null
     */
    public Throwable getError() {
        return error;
    }
}
