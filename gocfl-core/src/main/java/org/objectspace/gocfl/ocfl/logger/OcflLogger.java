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
package org.objectspace.gocfl.ocfl.logger;

import org.objectspace.gocfl.ocfl.logger.impl.Slf4jOcflLogger;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * Public logging interface for OCFL operations integrating structured logging and validation tracking.
 * <p>
 * This interface corresponds to {@code ocfllogger.OCFLLogger} in Go's {@code gocfl} library.
 * It provides structured contextual logging (via key-value attributes), specification version tracking
 * (via {@link OcflVersion}), and integrated validation reporting into a shared {@link ValidationStatus}.
 *
 * <h2>Usage Example</h2>
 * <pre>{@code
 * OcflLogger logger = OcflLogger.getLogger(MyService.class)
 *                               .withVersion(OcflVersion.V1_1)
 *                               .with("objectId", "urn:example:obj1")
 *                               .with("version", "v1");
 *
 * logger.info("Starting validation for object");
 *
 * if (inventoryMissing) {
 *     // Logs structured error AND registers in validationStatus:
 *     logger.validationError(ErrorCode.E001, "Inventory file missing in root: %s", "inventory.json");
 * }
 *
 * if (!logger.isValid()) {
 *     List<ValidationError> errors = logger.getValidationErrors();
 * }
 * }</pre>
 *
 * @see Slf4jOcflLogger
 * @see NopOcflLogger
 * @see ValidationStatus
 */
public interface OcflLogger {

    /**
     * Returns a new logger instance with the given key-value attribute added to the structured context.
     *
     * @param key   attribute key
     * @param value attribute string value
     * @return a new logger instance with updated context
     */
    OcflLogger with(String key, String value);

    /**
     * Returns a new logger instance with the given key-value attribute added to the structured context.
     * The value is converted via {@link String#valueOf(Object)}.
     *
     * @param key   attribute key
     * @param value attribute object value
     * @return a new logger instance with updated context
     */
    default OcflLogger with(String key, Object value) {
        return with(key, value != null ? String.valueOf(value) : "null");
    }

    /**
     * Returns a new logger instance configured with the specified OCFL specification version.
     *
     * @param version the target OCFL specification version
     * @return a new logger instance with updated version
     */
    OcflLogger withVersion(OcflVersion version);

    /**
     * Returns a new logger instance sharing a specific {@link ValidationStatus} collector.
     *
     * @param validationStatus validation status collector to use
     * @return a new logger instance with updated validation status
     */
    OcflLogger withValidationStatus(ValidationStatus validationStatus);

    /**
     * Returns the current OCFL specification version associated with this logger.
     *
     * @return the OCFL version
     */
    OcflVersion getVersion();

    /**
     * Returns an unmodifiable map of all structured contextual key-value attributes.
     *
     * @return map of context attributes
     */
    Map<String, String> getContext();

    /**
     * Logs an OCFL validation error or warning and records it in the internal {@link ValidationStatus}.
     * The official specification error description is looked up automatically using the logger's current {@link OcflVersion}.
     *
     * @param code    the validation error or warning code
     * @param message error message or format string
     * @param args    optional format arguments
     * @return this logger instance for method chaining
     */
    OcflLogger validationError(ErrorCode code, String message, Object... args);

    /**
     * Logs an OCFL validation error or warning with an explicit architectural context (e.g. "storage root", "inventory.json")
     * and records it in the internal {@link ValidationStatus}.
     *
     * @param code    the validation error or warning code
     * @param context architectural context string
     * @param message error message or format string
     * @param args    optional format arguments
     * @return this logger instance for method chaining
     */
    OcflLogger validationErrorWithContext(ErrorCode code, String context, String message, Object... args);

    /**
     * Logs an existing {@link ValidationError} and records it in the internal {@link ValidationStatus}.
     *
     * @param error the validation error instance
     * @return this logger instance for method chaining
     */
    OcflLogger validationError(ValidationError error);

    /**
     * Returns the underlying {@link ValidationStatus} collector.
     *
     * @return validation status collector
     */
    ValidationStatus getValidationStatus();

    /**
     * Returns all accumulated validation errors and warnings after deduplication and compaction.
     *
     * @return list of validation errors
     */
    List<ValidationError> getValidationErrors();

    /**
     * Clears all accumulated validation errors and warnings.
     */
    void clearValidationErrors();

    /**
     * Checks whether any validation errors (excluding warnings) have been recorded.
     *
     * @return {@code true} if no errors have occurred, {@code false} otherwise
     */
    default boolean isValid() {
        ValidationStatus status = getValidationStatus();
        return status == null || status.isValid();
    }

    /**
     * Checks whether any validation errors have occurred.
     *
     * @return {@code true} if errors exist, {@code false} otherwise
     */
    default boolean hasErrors() {
        ValidationStatus status = getValidationStatus();
        return status != null && status.hasErrors();
    }

    /**
     * Checks whether any validation warnings have occurred.
     *
     * @return {@code true} if warnings exist, {@code false} otherwise
     */
    default boolean hasWarnings() {
        ValidationStatus status = getValidationStatus();
        return status != null && status.hasWarnings();
    }

    // =========================================================================
    // Standard Logging Methods
    // =========================================================================

    /**
     * Logs a message at TRACE level.
     *
     * @param message log message or format string
     * @param args    optional message parameters
     */
    void trace(String message, Object... args);

    /**
     * Logs a message at DEBUG level.
     *
     * @param message log message or format string
     * @param args    optional message parameters
     */
    void debug(String message, Object... args);

    /**
     * Logs a message at INFO level.
     *
     * @param message log message or format string
     * @param args    optional message parameters
     */
    void info(String message, Object... args);

    /**
     * Logs a message at WARN level.
     *
     * @param message log message or format string
     * @param args    optional message parameters
     */
    void warn(String message, Object... args);

    /**
     * Logs a message at ERROR level.
     *
     * @param message log message or format string
     * @param args    optional message parameters
     */
    void error(String message, Object... args);

    /**
     * Logs an error message accompanied by an exception/throwable.
     *
     * @param message   log message
     * @param throwable cause or exception
     */
    void error(String message, Throwable throwable);

    /**
     * Logs an error message formatted with arguments and accompanied by an exception/throwable.
     *
     * @param throwable cause or exception
     * @param message   log message or format string
     * @param args      optional message parameters
     */
    void error(Throwable throwable, String message, Object... args);

    // =========================================================================
    // Static Factories
    // =========================================================================

    /**
     * Creates an {@link OcflLogger} wrapping the given SLF4J logger with default version {@link OcflVersion#DEFAULT}.
     *
     * @param baseLogger underlying SLF4J logger
     * @return a new OcflLogger instance
     */
    static OcflLogger of(Logger baseLogger) {
        return of(baseLogger, OcflVersion.DEFAULT);
    }

    /**
     * Creates an {@link OcflLogger} wrapping the given SLF4J logger and target OCFL version.
     *
     * @param baseLogger underlying SLF4J logger
     * @param version    target OCFL specification version
     * @return a new OcflLogger instance
     */
    static OcflLogger of(Logger baseLogger, OcflVersion version) {
        return new Slf4jOcflLogger(baseLogger, version);
    }

    /**
     * Creates an {@link OcflLogger} wrapping the given SLF4J logger, OCFL version, and initial validation status.
     *
     * @param baseLogger       underlying SLF4J logger
     * @param version          target OCFL specification version
     * @param validationStatus initial validation status collector
     * @return a new OcflLogger instance
     */
    static OcflLogger of(Logger baseLogger, OcflVersion version, ValidationStatus validationStatus) {
        return new Slf4jOcflLogger(baseLogger, Map.of(), version, validationStatus);
    }

    /**
     * Creates an {@link OcflLogger} for the specified class.
     *
     * @param clazz class for SLF4J logger name
     * @return a new OcflLogger instance
     */
    static OcflLogger getLogger(Class<?> clazz) {
        return of(LoggerFactory.getLogger(clazz));
    }

    /**
     * Creates an {@link OcflLogger} for the specified class and OCFL version.
     *
     * @param clazz   class for SLF4J logger name
     * @param version target OCFL specification version
     * @return a new OcflLogger instance
     */
    static OcflLogger getLogger(Class<?> clazz, OcflVersion version) {
        return of(LoggerFactory.getLogger(clazz), version);
    }

    /**
     * Creates an {@link OcflLogger} for the specified logger name.
     *
     * @param name logger name
     * @return a new OcflLogger instance
     */
    static OcflLogger getLogger(String name) {
        return of(LoggerFactory.getLogger(name));
    }

    /**
     * Creates an {@link OcflLogger} for the specified logger name and OCFL version.
     *
     * @param name    logger name
     * @param version target OCFL specification version
     * @return a new OcflLogger instance
     */
    static OcflLogger getLogger(String name, OcflVersion version) {
        return of(LoggerFactory.getLogger(name), version);
    }

    /**
     * Returns a no-op {@link OcflLogger} that discards all log messages but tracks validation status.
     *
     * @return a no-op OcflLogger instance
     */
    static OcflLogger nop() {
        return NopOcflLogger.create();
    }

    /**
     * Returns a no-op {@link OcflLogger} configured for the specified OCFL version.
     *
     * @param version target OCFL version
     * @return a no-op OcflLogger instance
     */
    static OcflLogger nop(OcflVersion version) {
        return NopOcflLogger.create(version);
    }
}
