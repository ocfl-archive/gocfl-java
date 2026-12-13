package org.gocfl.utils.concurrentwriter;

import java.io.IOException;
import java.io.Serial;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Exception thrown when one or more concurrent stream runner workers fail during execution.
 * <p>
 * Aggregates all worker exceptions and attaches them as suppressed exceptions.
 */
public class ConcurrentStreamException extends IOException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Map<String, Throwable> runnerErrors;

    /**
     * Constructs a ConcurrentStreamException aggregating errors from multiple runners.
     *
     * @param runnerErrors map of runner name to cause exception
     */
    public ConcurrentStreamException(Map<String, Throwable> runnerErrors) {
        super(buildMessage(runnerErrors));
        this.runnerErrors = runnerErrors != null ? Collections.unmodifiableMap(runnerErrors) : Collections.emptyMap();
        if (runnerErrors != null) {
            for (Throwable t : runnerErrors.values()) {
                if (t != null) {
                    addSuppressed(t);
                }
            }
        }
    }

    /**
     * Constructs a ConcurrentStreamException with a custom message and list of causes.
     *
     * @param message custom message
     * @param causes  list of causes
     */
    public ConcurrentStreamException(String message, List<Throwable> causes) {
        super(message);
        this.runnerErrors = Collections.emptyMap();
        if (causes != null) {
            for (Throwable t : causes) {
                if (t != null) {
                    addSuppressed(t);
                }
            }
        }
    }

    private static String buildMessage(Map<String, Throwable> errors) {
        if (errors == null || errors.isEmpty()) {
            return "Concurrent stream processing failed with unknown errors";
        }
        String details = errors.entrySet().stream()
                .map(e -> String.format("[%s: %s]", e.getKey(), e.getValue().getMessage()))
                .collect(Collectors.joining(", "));
        return String.format("%d stream runner(s) failed: %s", errors.size(), details);
    }

    /**
     * Returns an unmodifiable map of runner names to their respective failure causes.
     *
     * @return map of runner failures
     */
    public Map<String, Throwable> getRunnerErrors() {
        return runnerErrors;
    }
}
