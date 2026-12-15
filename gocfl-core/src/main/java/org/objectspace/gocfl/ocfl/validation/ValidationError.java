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

import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a detailed OCFL validation issue (error or warning).
 * Instances of this class are immutable.
 */
public final class ValidationError implements Serializable, Comparable<ValidationError> {

    @Serial
    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final String description;
    private final String ref;
    private final String description2;
    private final String context;
    private final OcflVersion version;

    /**
     * Constructs a ValidationError with all fields.
     *
     * @param code         the OCFL validation error or warning code
     * @param description  the official specification description
     * @param ref          the URL reference to the OCFL specification
     * @param description2 additional dynamic details about the specific occurrence
     * @param context      the architectural context (e.g., "storage root", "object root")
     * @param version      the OCFL specification version
     */
    public ValidationError(ErrorCode code, String description, String ref, String description2, String context, OcflVersion version) {
        this.code = code != null ? code : ErrorCode.E000;
        this.description = description != null ? description : "";
        this.ref = ref != null ? ref : "";
        this.description2 = description2 != null ? description2 : "";
        this.context = context != null ? context : "";
        this.version = version != null ? version : OcflVersion.DEFAULT;
    }

    /**
     * Convenience constructor without context and additional description.
     *
     * @param code        the OCFL validation code
     * @param description the specification description
     * @param ref         the reference URL
     * @param version     the OCFL version
     */
    public ValidationError(ErrorCode code, String description, String ref, OcflVersion version) {
        this(code, description, ref, "", "", version);
    }

    public ErrorCode getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public String getRef() {
        return ref;
    }

    public String getDescription2() {
        return description2;
    }

    public String getContext() {
        return context;
    }

    public OcflVersion getVersion() {
        return version;
    }

    /**
     * Returns true if this issue represents an error.
     *
     * @return true if error, false otherwise
     */
    public boolean isError() {
        return code.isError();
    }

    /**
     * Returns true if this issue represents a warning.
     *
     * @return true if warning, false otherwise
     */
    public boolean isWarning() {
        return code.isWarning();
    }

    /**
     * Creates a new ValidationError with additional information appended to {@code description2}.
     *
     * @param format the format string or message to append
     * @param args   optional format arguments
     * @return a new ValidationError instance with updated description2
     */
    public ValidationError appendDescription(String format, Object... args) {
        if (format == null || format.isEmpty()) {
            return this;
        }
        String formatted = (args == null || args.length == 0) ? format : String.format(format, args);
        String newDesc2 = description2.isEmpty()
                ? formatted.trim()
                : (description2 + " " + formatted).trim();
        return new ValidationError(this.code, this.description, this.ref, newDesc2, this.context, this.version);
    }

    /**
     * Creates a new ValidationError with additional information appended to {@code context}.
     *
     * @param format the format string or context to append
     * @param args   optional format arguments
     * @return a new ValidationError instance with updated context
     */
    public ValidationError appendContext(String format, Object... args) {
        if (format == null || format.isEmpty()) {
            return this;
        }
        String formatted = (args == null || args.length == 0) ? format : String.format(format, args);
        String newContext = context.isEmpty()
                ? formatted.trim()
                : (context + " " + formatted).trim();
        return new ValidationError(this.code, this.description, this.ref, this.description2, newContext, this.version);
    }

    /**
     * Returns a new ValidationError with the specified {@code description2}.
     *
     * @param description2 the new description2
     * @return a new ValidationError instance
     */
    public ValidationError withDescription2(String description2) {
        return new ValidationError(this.code, this.description, this.ref, description2, this.context, this.version);
    }

    /**
     * Returns a new ValidationError with the specified {@code context}.
     *
     * @param context the new context
     * @return a new ValidationError instance
     */
    public ValidationError withContext(String context) {
        return new ValidationError(this.code, this.description, this.ref, this.description2, context, this.version);
    }

    /**
     * Returns a new ValidationError with the specified {@code version}.
     *
     * @param version the new OCFL version
     * @return a new ValidationError instance
     */
    public ValidationError withVersion(OcflVersion version) {
        return new ValidationError(this.code, this.description, this.ref, this.description2, this.context, version);
    }

    /**
     * Returns a string representation of the error including OCFL version prefix (e.g. "ocfl11.E001" or "ocfl10.E001").
     *
     * @return the detail string identifier
     */
    public String getDetailString() {
        if (version == OcflVersion.V1_1) {
            return "ocfl11." + code.getCode();
        }
        return "ocfl10." + code.getCode();
    }

    /**
     * Returns the formatted message of the error or warning matching the Go specification output.
     *
     * @return the formatted error/warning message
     */
    public String getMessage() {
        if (isWarning()) {
            return String.format("Warning #%s [%s]  %s (%s) [%s]", code.getCode(), context, description, ref, description2);
        }
        return String.format("Error #%s [%s] %s (%s) [%s]", code.getCode(), context, description, ref, description2);
    }

    @Override
    public String toString() {
        return getMessage();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ValidationError that = (ValidationError) o;
        return code == that.code &&
                Objects.equals(description, that.description) &&
                Objects.equals(ref, that.ref) &&
                Objects.equals(description2, that.description2) &&
                Objects.equals(context, that.context) &&
                version == that.version;
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, description, ref, description2, context, version);
    }

    @Override
    public int compareTo(ValidationError other) {
        if (other == null) return 1;
        boolean sr1 = this.context.startsWith("storage root");
        boolean sr2 = other.context.startsWith("storage root");
        if (sr1 != sr2) {
            return sr1 ? -1 : 1;
        }
        String key1 = this.context + this.code.getCode() + this.description2;
        String key2 = other.context + other.code.getCode() + other.description2;
        return key1.compareTo(key2);
    }
}
