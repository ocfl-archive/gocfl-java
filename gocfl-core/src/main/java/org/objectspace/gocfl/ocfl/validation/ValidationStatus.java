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
package org.objectspace.gocfl.ocfl.validation;

import java.io.Serial;
import java.io.Serializable;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Collects and manages validation errors and warnings encountered during an OCFL validation run.
 */
public class ValidationStatus implements Serializable, Iterable<ValidationError> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final List<ValidationError> errors;

    /**
     * Creates an empty ValidationStatus collector.
     */
    public ValidationStatus() {
        this.errors = new ArrayList<>();
    }

    /**
     * Creates a ValidationStatus collector initialized with the given collection of errors.
     *
     * @param initialErrors the initial validation errors
     */
    public ValidationStatus(Collection<ValidationError> initialErrors) {
        this.errors = new ArrayList<>();
        if (initialErrors != null) {
            this.errors.addAll(initialErrors);
        }
    }

    /**
     * Static factory method to create a new empty status collector.
     *
     * @return a new ValidationStatus instance
     */
    public static ValidationStatus newStatus() {
        return new ValidationStatus();
    }

    /**
     * Appends a validation error or warning to this status.
     *
     * @param validationError the validation error to add
     */
    public synchronized void add(ValidationError validationError) {
        if (validationError != null) {
            errors.add(validationError);
        }
    }

    /**
     * Appends a validation error or warning for the given error code and description.
     *
     * @param code error code
     * @param description specific error description
     */
    public synchronized void add(ErrorCode code, String description) {
        if (code != null) {
            ValidationError err = ValidationErrors.getValidationError(code);
            add(err.appendDescription(description));
        }
    }

    /**
     * Appends a validation error or warning for the given error code, context and description.
     *
     * @param code error code
     * @param context architectural context
     * @param description specific error description
     */
    public synchronized void add(ErrorCode code, String context, String description) {
        if (code != null) {
            ValidationError err = ValidationErrors.getValidationError(code);
            add(err.appendContext(context).appendDescription(description));
        }
    }

    /**
     * Appends all given validation errors to this status.
     *
     * @param validationErrors collection of validation errors to add
     */
    public synchronized void addAll(Collection<ValidationError> validationErrors) {
        if (validationErrors != null) {
            validationErrors.stream().filter(Objects::nonNull).forEach(errors::add);
        }
    }

    /**
     * Appends all validation errors from another status collector.
     *
     * @param other another ValidationStatus collector
     */
    public synchronized void addAll(ValidationStatus other) {
        if (other != null) {
            addAll(other.getAll());
        }
    }

    /**
     * Removes duplicate errors from this Status and sorts them.
     * Two entries are considered duplicates if they have the same context, error code, and description2.
     * Errors with "storage root" in the context are sorted first.
     *
     * @return this ValidationStatus for method chaining
     */
    public synchronized ValidationStatus compact() {
        Collections.sort(errors);

        List<ValidationError> compacted = new ArrayList<>();
        ValidationError previous = null;

        for (ValidationError current : errors) {
            if (previous == null || !isDuplicate(previous, current)) {
                compacted.add(current);
                previous = current;
            }
        }

        errors.clear();
        errors.addAll(compacted);
        return this;
    }

    private static boolean isDuplicate(ValidationError e1, ValidationError e2) {
        return Objects.equals(e1.getContext(), e2.getContext()) &&
                e1.getCode() == e2.getCode() &&
                Objects.equals(e1.getDescription2(), e2.getDescription2());
    }

    /**
     * Returns an unmodifiable list of all collected validation entries (errors and warnings).
     *
     * @return all validation errors and warnings
     */
    public synchronized List<ValidationError> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(errors));
    }

    /**
     * Returns all entries that represent errors (severity Error).
     *
     * @return list of validation errors
     */
    public synchronized List<ValidationError> getErrors() {
        return errors.stream()
                .filter(ValidationError::isError)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Returns all entries that represent warnings (severity Warning).
     *
     * @return list of validation warnings
     */
    public synchronized List<ValidationError> getWarnings() {
        return errors.stream()
                .filter(ValidationError::isWarning)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Checks if any errors have been recorded.
     *
     * @return true if at least one error is present, false otherwise
     */
    public synchronized boolean hasErrors() {
        return errors.stream().anyMatch(ValidationError::isError);
    }

    /**
     * Checks if any warnings have been recorded.
     *
     * @return true if at least one warning is present, false otherwise
     */
    public synchronized boolean hasWarnings() {
        return errors.stream().anyMatch(ValidationError::isWarning);
    }

    /**
     * Checks if this status contains an entry with the specified error code.
     *
     * @param code error code to check
     * @return true if present, false otherwise
     */
    public synchronized boolean hasCode(ErrorCode code) {
        if (code == null) {
            return false;
        }
        return errors.stream().anyMatch(e -> e.getCode() == code);
    }

    /**
     * Checks if this status contains an entry with the specified error code string.
     *
     * @param codeString error code string (e.g. "E036")
     * @return true if present, false otherwise
     */
    public synchronized boolean hasCode(String codeString) {
        if (codeString == null || codeString.isBlank()) {
            return false;
        }
        return errors.stream().anyMatch(e -> e.getCode().getCode().equalsIgnoreCase(codeString.trim()));
    }

    /**
     * Checks if the validated resource is valid (contains no errors). Warnings do not invalidate the resource.
     *
     * @return true if no errors are present, false otherwise
     */
    public synchronized boolean isValid() {
        return !hasErrors();
    }

    /**
     * Returns the total number of collected validation entries.
     *
     * @return entry count
     */
    public synchronized int size() {
        return errors.size();
    }

    /**
     * Checks if no entries have been recorded.
     *
     * @return true if empty, false otherwise
     */
    public synchronized boolean isEmpty() {
        return errors.isEmpty();
    }

    /**
     * Clears all recorded entries.
     */
    public synchronized void clear() {
        errors.clear();
    }

    @Override
    public synchronized Iterator<ValidationError> iterator() {
        return new ArrayList<>(errors).iterator();
    }

    @Override
    public synchronized String toString() {
        return String.format("ValidationStatus[total=%d, errors=%d, warnings=%d, valid=%b]",
                size(), getErrors().size(), getWarnings().size(), isValid());
    }
}
