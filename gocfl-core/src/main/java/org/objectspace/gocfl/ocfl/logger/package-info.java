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
/**
 * Public logging API and contracts for OCFL-aware logging and validation error tracking.
 * <p>
 * This package provides {@link org.objectspace.gocfl.ocfl.logger.OcflLogger}, a structured logging interface
 * inspired by Go's {@code gocfl/pkg/ocfllogger} and built on modern Java's SLF4J 2.0+ Fluent Logging API.
 * It integrates OCFL specification versioning, contextual key-value pairs, and real-time validation error
 * collection in {@link org.objectspace.gocfl.ocfl.validation.ValidationStatus}.
 *
 * <h2>Key Features</h2>
 * <ul>
 *   <li><b>Contextual Structured Logging:</b> Fluent addition of key-value attributes (e.g. {@code objectId}, {@code version}).</li>
 *   <li><b>Specification Version Awareness:</b> Logger instances carry an {@link org.objectspace.gocfl.ocfl.version.OcflVersion}.</li>
 *   <li><b>Integrated Validation:</b> {@code validationError(...)} records errors in {@link org.objectspace.gocfl.ocfl.validation.ValidationStatus}
 *       and logs them with structured metadata at the appropriate log level.</li>
 *   <li><b>No-Op Support:</b> {@link org.objectspace.gocfl.ocfl.logger.NopOcflLogger} for high-performance testing and non-logging operations.</li>
 * </ul>
 *
 * @see org.objectspace.gocfl.ocfl.logger.OcflLogger
 * @see org.objectspace.gocfl.ocfl.validation.ValidationStatus
 */
package org.objectspace.gocfl.ocfl.logger;
