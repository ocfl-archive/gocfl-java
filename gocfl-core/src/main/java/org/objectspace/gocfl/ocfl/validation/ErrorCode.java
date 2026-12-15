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

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Represents an OCFL validation error or warning code according to the OCFL specification (e.g., E001, W001).
 */
public enum ErrorCode {

    // --- Error Codes ---
    E000("E000"), // Unknown error
    E001("E001"),
    E002("E002"),
    E003("E003"),
    E004("E004"),
    E005("E005"),
    E006("E006"),
    E007("E007"),
    E008("E008"),
    E009("E009"),
    E010("E010"),
    E011("E011"),
    E012("E012"),
    E013("E013"),
    E014("E014"),
    E015("E015"),
    E016("E016"),
    E017("E017"),
    E018("E018"),
    E019("E019"),
    E020("E020"),
    E021("E021"),
    E022("E022"),
    E023("E023"),
    E024("E024"),
    E025("E025"),
    E026("E026"),
    E027("E027"),
    E028("E028"),
    E029("E029"),
    E030("E030"),
    E031("E031"),
    E032("E032"),
    E033("E033"),
    E034("E034"),
    E035("E035"),
    E036("E036"),
    E037("E037"),
    E038("E038"),
    E039("E039"),
    E040("E040"),
    E041("E041"),
    E042("E042"),
    E043("E043"),
    E044("E044"),
    E045("E045"),
    E046("E046"),
    E047("E047"),
    E048("E048"),
    E049("E049"),
    E050("E050"),
    E051("E051"),
    E052("E052"),
    E053("E053"),
    E054("E054"),
    E055("E055"),
    E056("E056"),
    E057("E057"),
    E058("E058"),
    E059("E059"),
    E060("E060"),
    E061("E061"),
    E062("E062"),
    E063("E063"),
    E064("E064"),
    E066("E066"),
    E067("E067"),
    E068("E068"),
    E069("E069"),
    E070("E070"),
    E071("E071"),
    E072("E072"),
    E073("E073"),
    E074("E074"),
    E075("E075"),
    E076("E076"),
    E077("E077"),
    E078("E078"),
    E079("E079"),
    E080("E080"),
    E081("E081"),
    E082("E082"),
    E083("E083"),
    E084("E084"),
    E085("E085"),
    E086("E086"),
    E087("E087"),
    E088("E088"),
    E089("E089"),
    E090("E090"),
    E091("E091"),
    E092("E092"),
    E093("E093"),
    E094("E094"),
    E095("E095"),
    E096("E096"),
    E097("E097"),
    E098("E098"),
    E099("E099"),
    E100("E100"),
    E101("E101"),
    E102("E102"),
    E103("E103"),
    E104("E104"),
    E105("E105"),
    E106("E106"),
    E107("E107"),
    E108("E108"),
    E110("E110"),
    E111("E111"),
    E112("E112"),

    // --- Warning Codes ---
    W000("W000"), // Unknown warning
    W001("W001"),
    W002("W002"),
    W003("W003"),
    W004("W004"),
    W005("W005"),
    W007("W007"),
    W008("W008"),
    W009("W009"),
    W010("W010"),
    W011("W011"),
    W012("W012"),
    W013("W013"),
    W014("W014"),
    W015("W015"),
    W016("W016");

    private final String code;

    private static final Map<String, ErrorCode> BY_CODE = Collections.unmodifiableMap(
            Arrays.stream(values())
                    .collect(Collectors.toMap(ErrorCode::getCode, Function.identity()))
    );

    ErrorCode(String code) {
        this.code = code;
    }

    /**
     * Returns the string representation of this error or warning code.
     *
     * @return the error code string (e.g. "E001", "W001")
     */
    public String getCode() {
        return code;
    }

    /**
     * Checks if this code represents an error (starts with 'E').
     *
     * @return true if error, false otherwise
     */
    public boolean isError() {
        return code.startsWith("E");
    }

    /**
     * Checks if this code represents a warning (starts with 'W').
     *
     * @return true if warning, false otherwise
     */
    public boolean isWarning() {
        return code.startsWith("W");
    }

    @Override
    public String toString() {
        return code;
    }

    /**
     * Looks up an ErrorCode by its string code (case-insensitive).
     *
     * @param code the code string, e.g. "E001" or "w001"
     * @return an Optional containing the ErrorCode if found
     */
    public static Optional<ErrorCode> find(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(BY_CODE.get(code.trim().toUpperCase()));
    }

    /**
     * Parses an ErrorCode from a string or throws an {@link IllegalArgumentException} if not found.
     *
     * @param code the code string
     * @return the resolved ErrorCode
     * @throws IllegalArgumentException if the code is invalid or unknown
     */
    public static ErrorCode from(String code) {
        return find(code).orElseThrow(() ->
                new IllegalArgumentException("Unknown or unsupported OCFL error code: " + code));
    }

    /**
     * Checks whether a code string represents a valid known ErrorCode.
     *
     * @param code the code string
     * @return true if valid, false otherwise
     */
    public static boolean isValidCode(String code) {
        return find(code).isPresent();
    }
}
