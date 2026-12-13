package org.gocfl.ocfl.validation;

import java.io.Serial;
import java.util.Collection;

/**
 * Go-compatible alias for {@link ValidationStatus}.
 */
public class Status extends ValidationStatus {

    @Serial
    private static final long serialVersionUID = 1L;

    public Status() {
        super();
    }

    public Status(Collection<ValidationError> initialErrors) {
        super(initialErrors);
    }

    /**
     * Static factory method matching Go's {@code validation.NewStatus()}.
     *
     * @return a new Status instance
     */
    public static Status newStatus() {
        return new Status();
    }
}
