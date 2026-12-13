/**
 * Public logging API and contracts for OCFL-aware logging and validation error tracking.
 * <p>
 * This package provides {@link org.gocfl.ocfl.logger.OcflLogger}, a structured logging interface
 * inspired by Go's {@code gocfl/pkg/ocfllogger} and built on modern Java's SLF4J 2.0+ Fluent Logging API.
 * It integrates OCFL specification versioning, contextual key-value pairs, and real-time validation error
 * collection in {@link org.gocfl.ocfl.validation.ValidationStatus}.
 *
 * <h2>Key Features</h2>
 * <ul>
 *   <li><b>Contextual Structured Logging:</b> Fluent addition of key-value attributes (e.g. {@code objectId}, {@code version}).</li>
 *   <li><b>Specification Version Awareness:</b> Logger instances carry an {@link org.gocfl.ocfl.version.OcflVersion}.</li>
 *   <li><b>Integrated Validation:</b> {@code validationError(...)} records errors in {@link org.gocfl.ocfl.validation.ValidationStatus}
 *       and logs them with structured metadata at the appropriate log level.</li>
 *   <li><b>No-Op Support:</b> {@link org.gocfl.ocfl.logger.NopOcflLogger} for high-performance testing and non-logging operations.</li>
 * </ul>
 *
 * @see org.gocfl.ocfl.logger.OcflLogger
 * @see org.gocfl.ocfl.validation.ValidationStatus
 */
package org.gocfl.ocfl.logger;
