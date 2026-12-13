package org.gocfl.utils.concurrentwriter;

import java.io.InputStream;
import java.util.Objects;

/**
 * Represents an asynchronous stream processor that consumes data from a dedicated input pipe.
 * <p>
 * Implementations are executed concurrently in dedicated virtual threads by {@link ConcurrentOutputStream}.
 * The runner must read from the provided {@link InputStream} until EOF is reached (or an exception occurs).
 */
@FunctionalInterface
public interface WriterRunner {

    /**
     * Executes the runner's stream processing logic on the provided reader stream.
     *
     * @param input the dedicated input stream to read data from until EOF
     * @throws Exception if any error occurs during processing
     */
    void run(InputStream input) throws Exception;

    /**
     * Returns a descriptive name/identifier for the runner, used for logging and error reporting.
     *
     * @return the runner name
     */
    default String getName() {
        return getClass().getSimpleName();
    }

    /**
     * Creates a {@link WriterRunner} from a name and a processing lambda.
     *
     * @param name     the runner identifier name
     * @param consumer stream consumer logic
     * @return a new WriterRunner instance
     */
    static WriterRunner of(String name, StreamConsumer consumer) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(consumer, "consumer must not be null");
        return new WriterRunner() {
            @Override
            public void run(InputStream input) throws Exception {
                consumer.accept(input);
            }

            @Override
            public String getName() {
                return name;
            }
        };
    }

    /**
     * Functional consumer that processes an {@link InputStream} and can throw exceptions.
     */
    @FunctionalInterface
    interface StreamConsumer {
        void accept(InputStream input) throws Exception;
    }
}
