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
package org.objectspace.gocfl.ocfl.logger.impl;

import org.objectspace.gocfl.ocfl.logger.OcflLogger;
import org.objectspace.gocfl.ocfl.validation.ErrorCode;
import org.objectspace.gocfl.ocfl.validation.ValidationError;
import org.objectspace.gocfl.ocfl.validation.ValidationErrors;
import org.objectspace.gocfl.ocfl.validation.ValidationStatus;
import org.objectspace.gocfl.ocfl.version.OcflVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;

import java.util.*;
import java.util.regex.Pattern;

/**
 * SLF4J 2.0+ implementation of {@link OcflLogger}.
 * <p>
 * Emits structured log records using the SLF4J Fluent Logging API ({@code addKeyValue})
 * while collecting validation errors in a shared thread-safe {@link ValidationStatus}.
 */
public class Slf4jOcflLogger implements OcflLogger {

    private static final Pattern PRINTF_PATTERN = Pattern.compile("%[a-zA-Z]");

    private final Logger baseLogger;
    private final Map<String, String> data;
    private final OcflVersion version;
    private final ValidationStatus validationStatus;

    /**
     * Constructs a Slf4jOcflLogger wrapping the given base logger with default OCFL version.
     *
     * @param baseLogger underlying SLF4J logger
     */
    public Slf4jOcflLogger(Logger baseLogger) {
        this(baseLogger, OcflVersion.DEFAULT);
    }

    /**
     * Constructs a Slf4jOcflLogger with the given base logger and OCFL version.
     *
     * @param baseLogger underlying SLF4J logger
     * @param version    target OCFL version
     */
    public Slf4jOcflLogger(Logger baseLogger, OcflVersion version) {
        this(baseLogger, Map.of(), version, new ValidationStatus());
    }

    /**
     * Full constructor for Slf4jOcflLogger.
     *
     * @param baseLogger       underlying SLF4J logger
     * @param data             structured context attributes
     * @param version          target OCFL version
     * @param validationStatus shared validation status collector
     */
    public Slf4jOcflLogger(Logger baseLogger, Map<String, String> data, OcflVersion version, ValidationStatus validationStatus) {
        this.baseLogger = baseLogger != null ? baseLogger : LoggerFactory.getLogger(Slf4jOcflLogger.class);
        this.data = (data != null && !data.isEmpty()) ? Collections.unmodifiableMap(new LinkedHashMap<>(data)) : Map.of();
        this.version = version != null ? version : OcflVersion.DEFAULT;
        this.validationStatus = validationStatus != null ? validationStatus : new ValidationStatus();
    }

    /**
     * Returns the underlying SLF4J {@link Logger}.
     *
     * @return underlying base logger
     */
    public Logger getBaseLogger() {
        return baseLogger;
    }

    @Override
    public OcflLogger with(String key, String value) {
        if (key == null) {
            return this;
        }
        Map<String, String> newData = new LinkedHashMap<>(this.data);
        newData.put(key, value != null ? value : "null");
        return new Slf4jOcflLogger(this.baseLogger, newData, this.version, this.validationStatus);
    }

    @Override
    public OcflLogger withVersion(OcflVersion version) {
        OcflVersion newVer = version != null ? version : OcflVersion.DEFAULT;
        return new Slf4jOcflLogger(this.baseLogger, this.data, newVer, this.validationStatus);
    }

    @Override
    public OcflLogger withValidationStatus(ValidationStatus validationStatus) {
        ValidationStatus newStatus = validationStatus != null ? validationStatus : new ValidationStatus();
        return new Slf4jOcflLogger(this.baseLogger, this.data, this.version, newStatus);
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
        String formatted = formatMessage(message, args);
        ValidationError template = ValidationErrors.getValidationError(version, code);
        ValidationError error = template.appendContext(formatted);
        return validationError(error);
    }

    @Override
    public OcflLogger validationErrorWithContext(ErrorCode code, String context, String message, Object... args) {
        if (code == null) {
            code = ErrorCode.E000;
        }
        String formatted = formatMessage(message, args);
        ValidationError template = ValidationErrors.getValidationError(version, code);
        ValidationError error = template.appendContext(context).appendDescription(formatted);
        return validationError(error);
    }

    @Override
    public OcflLogger validationError(ValidationError error) {
        if (error == null) {
            return this;
        }
        validationStatus.add(error);

        LoggingEventBuilder builder = error.isWarning() ? baseLogger.atWarn() : baseLogger.atError();
        builder.addKeyValue("ocflVersion", version.getVersion())
                .addKeyValue("validationErrorCode", error.getCode().getCode())
                .addKeyValue("validationErrorDescription", error.getDescription());

        if (!error.getContext().isEmpty()) {
            builder.addKeyValue("validationErrorContext", error.getContext());
        }
        if (!error.getDescription2().isEmpty()) {
            builder.addKeyValue("validationErrorDetails", error.getDescription2());
        }

        data.forEach(builder::addKeyValue);
        builder.log(error.getMessage());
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

    // =========================================================================
    // SLF4J Logging Methods
    // =========================================================================

    @Override
    public void trace(String message, Object... args) {
        if (baseLogger.isTraceEnabled()) {
            log(baseLogger.atTrace(), message, args);
        }
    }

    @Override
    public void debug(String message, Object... args) {
        if (baseLogger.isDebugEnabled()) {
            log(baseLogger.atDebug(), message, args);
        }
    }

    @Override
    public void info(String message, Object... args) {
        if (baseLogger.isInfoEnabled()) {
            log(baseLogger.atInfo(), message, args);
        }
    }

    @Override
    public void warn(String message, Object... args) {
        if (baseLogger.isWarnEnabled()) {
            log(baseLogger.atWarn(), message, args);
        }
    }

    @Override
    public void error(String message, Object... args) {
        if (baseLogger.isErrorEnabled()) {
            log(baseLogger.atError(), message, args);
        }
    }

    @Override
    public void error(String message, Throwable throwable) {
        if (baseLogger.isErrorEnabled()) {
            LoggingEventBuilder builder = baseLogger.atError();
            if (throwable != null) {
                builder.setCause(throwable);
            }
            data.forEach(builder::addKeyValue);
            builder.log(message != null ? message : "");
        }
    }

    @Override
    public void error(Throwable throwable, String message, Object... args) {
        if (baseLogger.isErrorEnabled()) {
            LoggingEventBuilder builder = baseLogger.atError();
            if (throwable != null) {
                builder.setCause(throwable);
            }
            data.forEach(builder::addKeyValue);
            builder.log(formatMessage(message, args));
        }
    }

    private void log(LoggingEventBuilder builder, String message, Object... args) {
        data.forEach(builder::addKeyValue);
        if (args != null && args.length > 0 && args[args.length - 1] instanceof Throwable t) {
            builder.setCause(t);
            Object[] subArgs = Arrays.copyOf(args, args.length - 1);
            builder.log(formatMessage(message, subArgs));
        } else {
            builder.log(formatMessage(message, args));
        }
    }

    /**
     * Formats a message supporting both Java's {@code %s}/{@code %d} printf-style
     * and SLF4J's {@code {}} placeholder-style.
     *
     * @param message template message
     * @param args    arguments
     * @return formatted message
     */
    public static String formatMessage(String message, Object... args) {
        if (message == null) {
            return "";
        }
        if (args == null || args.length == 0) {
            return message;
        }

        // Check if message uses SLF4J {} placeholders
        if (message.contains("{}")) {
            StringBuilder sb = new StringBuilder();
            int argIdx = 0;
            int cursor = 0;
            int nextPlaceholder;
            while ((nextPlaceholder = message.indexOf("{}", cursor)) != -1 && argIdx < args.length) {
                sb.append(message, cursor, nextPlaceholder);
                sb.append(args[argIdx++]);
                cursor = nextPlaceholder + 2;
            }
            sb.append(message.substring(cursor));
            return sb.toString();
        }

        // Check if message uses printf style format (%s, %d, %f, etc.)
        if (PRINTF_PATTERN.matcher(message).find()) {
            try {
                return String.format(message, args);
            } catch (Exception ignored) {
                // fallback to simple string representation if format string fails
            }
        }

        // Default: join arguments
        return message + " " + Arrays.toString(args);
    }
}
