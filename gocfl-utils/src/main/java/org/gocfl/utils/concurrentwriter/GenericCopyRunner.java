package org.gocfl.utils.concurrentwriter;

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
