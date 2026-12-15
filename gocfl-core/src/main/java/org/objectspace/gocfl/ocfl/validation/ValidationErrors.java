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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.objectspace.gocfl.ocfl.version.OcflVersion;

import java.io.InputStream;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static org.objectspace.gocfl.ocfl.validation.ErrorCode.E000;
import static org.objectspace.gocfl.ocfl.validation.ErrorCode.W000;

/**
 * Registry and factory for OCFL validation error definitions across different OCFL specification versions.
 * Definitions and mappings are loaded from JSON resources in the classpath.
 */
public final class ValidationErrors {

    public static final Map<ErrorCode, ErrorCode> OCFL_VALIDATION_ERROR_MAPPING_1_0;
    public static final Map<ErrorCode, ErrorCode> OCFL_VALIDATION_ERROR_MAPPING_1_1;

    public static final Map<ErrorCode, ValidationError> OCFL_VALIDATION_ERRORS_1_0;
    public static final Map<ErrorCode, ValidationError> OCFL_VALIDATION_ERRORS_1_1;

    static {
        ObjectMapper mapper = new ObjectMapper();

        CatalogData cat10 = loadCatalog(mapper, "validation_errors_1.0.json", OcflVersion.V1_0);
        OCFL_VALIDATION_ERROR_MAPPING_1_0 = cat10.mappings();
        OCFL_VALIDATION_ERRORS_1_0 = cat10.errors();

        CatalogData cat11 = loadCatalog(mapper, "validation_errors_1.1.json", OcflVersion.V1_1);
        OCFL_VALIDATION_ERROR_MAPPING_1_1 = cat11.mappings();
        OCFL_VALIDATION_ERRORS_1_1 = cat11.errors();
    }

    private record CatalogData(Map<ErrorCode, ErrorCode> mappings, Map<ErrorCode, ValidationError> errors) {
    }

    private static CatalogData loadCatalog(ObjectMapper mapper, String resourceName, OcflVersion version) {
        try (InputStream is = ValidationErrors.class.getResourceAsStream(resourceName)) {
            if (is == null) {
                throw new IllegalStateException("Validation errors resource not found: " + resourceName);
            }
            JsonNode root = mapper.readTree(is);

            Map<ErrorCode, ErrorCode> mappings = new EnumMap<>(ErrorCode.class);
            JsonNode mappingsNode = root.get("mappings");
            if (mappingsNode != null && mappingsNode.isObject()) {
                mappingsNode.fields().forEachRemaining(entry -> {
                    ErrorCode from = ErrorCode.from(entry.getKey());
                    ErrorCode to = ErrorCode.from(entry.getValue().asText());
                    mappings.put(from, to);
                });
            }

            Map<ErrorCode, ValidationError> errors = new EnumMap<>(ErrorCode.class);
            JsonNode errorsNode = root.get("errors");
            if (errorsNode != null && errorsNode.isObject()) {
                errorsNode.fields().forEachRemaining(entry -> {
                    ErrorCode code = ErrorCode.from(entry.getKey());
                    JsonNode item = entry.getValue();
                    String desc = item.has("description") ? item.get("description").asText() : "";
                    String ref = item.has("ref") ? item.get("ref").asText() : "";
                    errors.put(code, new ValidationError(code, desc, ref, version));
                });
            }

            return new CatalogData(Collections.unmodifiableMap(mappings), Collections.unmodifiableMap(errors));
        } catch (Exception e) {
            throw new ExceptionInInitializerError("Failed to load validation error catalog from " + resourceName + ": " + e.getMessage());
        }
    }

    private ValidationErrors() {
    }

    /**
     * Returns the validation error definitions map for a given OCFL specification version.
     *
     * @param version the OCFL specification version
     * @return an unmodifiable map of ErrorCode to ValidationError
     */
    public static Map<ErrorCode, ValidationError> getValidationErrors(OcflVersion version) {
        if (version == OcflVersion.V1_0) {
            return OCFL_VALIDATION_ERRORS_1_0;
        }
        return OCFL_VALIDATION_ERRORS_1_1;
    }

    /**
     * Returns the error code mapping for a given OCFL specification version.
     *
     * @param version the OCFL specification version
     * @return an unmodifiable map of ErrorCode to mapped ErrorCode
     */
    public static Map<ErrorCode, ErrorCode> getValidationErrorMapping(OcflVersion version) {
        if (version == OcflVersion.V1_0) {
            return OCFL_VALIDATION_ERROR_MAPPING_1_0;
        }
        return OCFL_VALIDATION_ERROR_MAPPING_1_1;
    }

    /**
     * Retrieves a base ValidationError template for the default OCFL version and given error code.
     *
     * @param code the error or warning code
     * @return the ValidationError instance
     */
    public static ValidationError getValidationError(ErrorCode code) {
        return getValidationError(OcflVersion.DEFAULT, code);
    }

    /**
     * Retrieves a base ValidationError template for the given OCFL version and error code.
     * If the code is not directly present for the version, mapping is checked.
     * If still not found, returns an unknown error (E000) or unknown warning (W000) instance.
     *
     * @param version the OCFL version (defaults to {@link OcflVersion#DEFAULT} if null)
     * @param code    the error or warning code
     * @return the ValidationError instance
     */
    public static ValidationError getValidationError(OcflVersion version, ErrorCode code) {
        if (version == null) {
            version = OcflVersion.DEFAULT;
        }
        if (code == null) {
            return new ValidationError(E000, "unknown error null", "", version);
        }

        Map<ErrorCode, ValidationError> errorList = getValidationErrors(version);
        Map<ErrorCode, ErrorCode> mapping = getValidationErrorMapping(version);

        ValidationError err = errorList.get(code);
        if (err == null) {
            ErrorCode mappedCode = mapping.get(code);
            if (mappedCode != null) {
                err = errorList.get(mappedCode);
            }
            if (err == null) {
                if (code.isWarning()) {
                    return new ValidationError(W000, "unknown warning " + code.getCode(), "", version);
                }
                return new ValidationError(E000, "unknown error " + code.getCode(), "", version);
            }
        }
        return err;
    }
}
