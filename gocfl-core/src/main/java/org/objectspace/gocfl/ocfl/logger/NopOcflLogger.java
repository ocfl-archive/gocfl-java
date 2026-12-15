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
import org.objectspace.gocfl.ocfl.validation.ValidationErrors;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.util.*;

/**
 * No-op implementation of {@link OcflLogger}.
 * <p>
 * Discards all log statements while still collecting validation errors in a {@link ValidationStatus}.
 * This is useful in test environments, CLI output redirection, or high-throughput batch operations
 * where log emission is disabled.
 */
public class NopOcflLogger implements OcflLogger {

    /**
     * Shared singleton instance configured with default version {@link OcflVersion#DEFAULT}
     * and an independent validation status.
     */
    public static final NopOcflLogger INSTANCE = new NopOcflLogger();

    private final Map<String, String> data;
    private final OcflVersion version;
    private final ValidationStatus validationStatus;

    /**
     * Default constructor creating a no-op logger with default version and empty status.
     */
    public NopOcflLogger() {
        this(Map.of(), OcflVersion.DEFAULT, new ValidationStatus());
    }

    /**
     * Constructs a no-op logger with the specified OCFL version.
     *
     * @param version target OCFL version
     */
    public NopOcflLogger(OcflVersion version) {
        this(Map.of(), version, new ValidationStatus());
    }

    /**
     * Full constructor for NopOcflLogger.
     *
     * @param data             contextual key-value attributes
     * @param version          target OCFL version
     * @param validationStatus validation status collector
     */
    public NopOcflLogger(Map<String, String> data, OcflVersion version, ValidationStatus validationStatus) {
        this.data = (data != null && !data.isEmpty()) ? Collections.unmodifiableMap(new LinkedHashMap<>(data)) : Map.of();
        this.version = version != null ? version : OcflVersion.DEFAULT;
        this.validationStatus = validationStatus != null ? validationStatus : new ValidationStatus();
    }

    /**
     * Creates a new instance of {@link NopOcflLogger}.
     *
     * @return a new no-op logger
     */
    public static NopOcflLogger create() {
        return new NopOcflLogger();
    }

    /**
     * Creates a new instance of {@link NopOcflLogger} for the specified version.
     *
     * @param version target OCFL version
     * @return a new no-op logger
     */
    public static NopOcflLogger create(OcflVersion version) {
        return new NopOcflLogger(version);
    }

    /**
     * Creates a new instance of {@link NopOcflLogger} with version and validation status.
     *
     * @param version target OCFL version
     * @param status  validation status collector
     * @return a new no-op logger
     */
    public static NopOcflLogger create(OcflVersion version, ValidationStatus status) {
        return new NopOcflLogger(Map.of(), version, status);
    }

    @Override
    public OcflLogger with(String key, String value) {
        if (key == null) {
            return this;
        }
        Map<String, String> newData = new LinkedHashMap<>(this.data);
        newData.put(key, value != null ? value : "null");
        return new NopOcflLogger(newData, this.version, this.validationStatus);
    }

    @Override
    public OcflLogger withVersion(OcflVersion version) {
        OcflVersion newVer = version != null ? version : OcflVersion.DEFAULT;
        return new NopOcflLogger(this.data, newVer, this.validationStatus);
    }

    @Override
    public OcflLogger withValidationStatus(ValidationStatus validationStatus) {
        ValidationStatus newStatus = validationStatus != null ? validationStatus : new ValidationStatus();
        return new NopOcflLogger(this.data, this.version, newStatus);
    }

    @Override
    public OcflVersion getVersion() {
        return version;
    }

    @Override
    public Map<String, String> getContext() {
        return data;
    }

    @Override
    public OcflLogger validationError(ErrorCode code, String message, Object... args) {
        if (code == null) {
            code = ErrorCode.E000;
        }
        String formatted = Slf4jOcflLogger.formatMessage(message, args);
        ValidationError template = ValidationErrors.getValidationError(version, code);
        ValidationError error = template.appendContext(formatted);
        return validationError(error);
    }

    @Override
    public OcflLogger validationErrorWithContext(ErrorCode code, String context, String message, Object... args) {
        if (code == null) {
            code = ErrorCode.E000;
        }
        String formatted = Slf4jOcflLogger.formatMessage(message, args);
        ValidationError template = ValidationErrors.getValidationError(version, code);
        ValidationError error = template.appendContext(context).appendDescription(formatted);
        return validationError(error);
    }

    @Override
    public OcflLogger validationError(ValidationError error) {
        if (error != null) {
            validationStatus.add(error);
        }
        return this;
    }

    @Override
    public ValidationStatus getValidationStatus() {
        return validationStatus;
    }

    @Override
    public List<ValidationError> getValidationErrors() {
        validationStatus.compact();
        return validationStatus.getAll();
    }

    @Override
    public void clearValidationErrors() {
        validationStatus.clear();
    }

    @Override
    public void trace(String message, Object... args) {
        // no-op
    }

    @Override
    public void debug(String message, Object... args) {
        // no-op
    }

    @Override
    public void info(String message, Object... args) {
        // no-op
    }

    @Override
    public void warn(String message, Object... args) {
        // no-op
    }

    @Override
    public void error(String message, Object... args) {
        // no-op
    }

    @Override
    public void error(String message, Throwable throwable) {
        // no-op
    }

    @Override
    public void error(Throwable throwable, String message, Object... args) {
        // no-op
    }
}
