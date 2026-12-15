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
package org.objectspace.gocfl.extensions.layout0011;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0011-direct-clean-path-layout}.
 *
 * @author Juergen Enge
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class DirectCleanPathLayout0011Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("maxPathnameLen")
    private int maxPathnameLen = 32000;

    @JsonProperty("maxPathSegmentLen")
    private int maxPathSegmentLen = 127;

    @JsonProperty("replacementString")
    private String replacementString = "";

    @JsonProperty("whitespaceReplacementString")
    private String whitespaceReplacementString = "";

    @JsonProperty("utfEncode")
    private boolean utfEncode = false;

    @JsonProperty("fallbackDigestAlgorithm")
    private String fallbackDigestAlgorithm = "sha512";

    @JsonProperty("fallbackFolder")
    private String fallbackFolder = "fallback";

    @JsonProperty("numberOfFallbackTuples")
    private int numberOfFallbackTuples = 0;

    @JsonProperty("fallbackTupleSize")
    private int fallbackTupleSize = 0;

    @JsonProperty("maxFilenameLen")
    private int maxFilenameLen = 0;

    @JsonProperty("fallbackSubdirs")
    private int fallbackSubdirs = 0;

    /**
     * Constructs a default configuration.
     */
    public DirectCleanPathLayout0011Config() {
        this.extensionName = DirectCleanPathLayout0011Extension.NAME;
    }

    /**
     * Constructs a configuration with standard parameters.
     */
    public DirectCleanPathLayout0011Config(
            String extensionName,
            int maxPathnameLen,
            int maxPathSegmentLen,
            String replacementString,
            String whitespaceReplacementString,
            boolean utfEncode,
            String fallbackDigestAlgorithm,
            String fallbackFolder,
            int numberOfFallbackTuples,
            int fallbackTupleSize) {
        this(extensionName, maxPathnameLen, maxPathSegmentLen, replacementString, whitespaceReplacementString,
                utfEncode, fallbackDigestAlgorithm, fallbackFolder, numberOfFallbackTuples, fallbackTupleSize, 0, 0);
    }

    /**
     * Constructs a configuration with full parameters.
     */
    @JsonCreator
    public DirectCleanPathLayout0011Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("maxPathnameLen") int maxPathnameLen,
            @JsonProperty("maxPathSegmentLen") int maxPathSegmentLen,
            @JsonProperty("replacementString") String replacementString,
            @JsonProperty("whitespaceReplacementString") String whitespaceReplacementString,
            @JsonProperty("utfEncode") boolean utfEncode,
            @JsonProperty("fallbackDigestAlgorithm") String fallbackDigestAlgorithm,
            @JsonProperty("fallbackFolder") String fallbackFolder,
            @JsonProperty("numberOfFallbackTuples") int numberOfFallbackTuples,
            @JsonProperty("fallbackTupleSize") int fallbackTupleSize,
            @JsonProperty("maxFilenameLen") Integer maxFilenameLen,
            @JsonProperty("fallbackSubdirs") Integer fallbackSubdirs) {
        this.extensionName = extensionName != null ? extensionName : DirectCleanPathLayout0011Extension.NAME;
        this.maxPathnameLen = maxPathnameLen > 0 ? maxPathnameLen : 32000;
        this.maxPathSegmentLen = maxPathSegmentLen > 0 ? maxPathSegmentLen : 127;
        this.replacementString = replacementString != null ? replacementString : "";
        this.whitespaceReplacementString = whitespaceReplacementString != null ? whitespaceReplacementString : "";
        this.utfEncode = utfEncode;
        this.fallbackDigestAlgorithm = fallbackDigestAlgorithm != null ? fallbackDigestAlgorithm : "sha512";
        this.fallbackFolder = fallbackFolder != null ? fallbackFolder : "fallback";
        this.numberOfFallbackTuples = numberOfFallbackTuples;
        this.fallbackTupleSize = fallbackTupleSize;
        this.maxFilenameLen = maxFilenameLen != null ? maxFilenameLen : 0;
        this.fallbackSubdirs = fallbackSubdirs != null ? fallbackSubdirs : 0;
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public int getMaxPathnameLen() {
        return maxPathnameLen;
    }

    public void setMaxPathnameLen(int maxPathnameLen) {
        this.maxPathnameLen = maxPathnameLen;
    }

    public int getMaxPathSegmentLen() {
        return maxPathSegmentLen;
    }

    public void setMaxPathSegmentLen(int maxPathSegmentLen) {
        this.maxPathSegmentLen = maxPathSegmentLen;
    }

    public String getReplacementString() {
        return replacementString;
    }

    public void setReplacementString(String replacementString) {
        this.replacementString = replacementString;
    }

    public String getWhitespaceReplacementString() {
        return whitespaceReplacementString;
    }

    public void setWhitespaceReplacementString(String whitespaceReplacementString) {
        this.whitespaceReplacementString = whitespaceReplacementString;
    }

    public boolean isUtfEncode() {
        return utfEncode;
    }

    public void setUtfEncode(boolean utfEncode) {
        this.utfEncode = utfEncode;
    }

    public String getFallbackDigestAlgorithm() {
        return fallbackDigestAlgorithm;
    }

    public void setFallbackDigestAlgorithm(String fallbackDigestAlgorithm) {
        this.fallbackDigestAlgorithm = fallbackDigestAlgorithm;
    }

    public String getFallbackFolder() {
        return fallbackFolder;
    }

    public void setFallbackFolder(String fallbackFolder) {
        this.fallbackFolder = fallbackFolder;
    }

    public int getNumberOfFallbackTuples() {
        return numberOfFallbackTuples;
    }

    public void setNumberOfFallbackTuples(int numberOfFallbackTuples) {
        this.numberOfFallbackTuples = numberOfFallbackTuples;
    }

    public int getFallbackTupleSize() {
        return fallbackTupleSize;
    }

    public void setFallbackTupleSize(int fallbackTupleSize) {
        this.fallbackTupleSize = fallbackTupleSize;
    }

    public int getMaxFilenameLen() {
        return maxFilenameLen;
    }

    public void setMaxFilenameLen(int maxFilenameLen) {
        this.maxFilenameLen = maxFilenameLen;
    }

    public int getFallbackSubdirs() {
        return fallbackSubdirs;
    }

    public void setFallbackSubdirs(int fallbackSubdirs) {
        this.fallbackSubdirs = fallbackSubdirs;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DirectCleanPathLayout0011Config that = (DirectCleanPathLayout0011Config) o;
        return maxPathnameLen == that.maxPathnameLen &&
                maxPathSegmentLen == that.maxPathSegmentLen &&
                utfEncode == that.utfEncode &&
                numberOfFallbackTuples == that.numberOfFallbackTuples &&
                fallbackTupleSize == that.fallbackTupleSize &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(replacementString, that.replacementString) &&
                Objects.equals(whitespaceReplacementString, that.whitespaceReplacementString) &&
                Objects.equals(fallbackDigestAlgorithm, that.fallbackDigestAlgorithm) &&
                Objects.equals(fallbackFolder, that.fallbackFolder);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, maxPathnameLen, maxPathSegmentLen, replacementString,
                whitespaceReplacementString, utfEncode, fallbackDigestAlgorithm, fallbackFolder,
                numberOfFallbackTuples, fallbackTupleSize);
    }

    @Override
    public String toString() {
        return "DirectCleanPathLayout0011Config{" +
                "extensionName='" + extensionName + '\'' +
                ", maxPathnameLen=" + maxPathnameLen +
                ", maxPathSegmentLen=" + maxPathSegmentLen +
                ", replacementString='" + replacementString + '\'' +
                ", whitespaceReplacementString='" + whitespaceReplacementString + '\'' +
                ", utfEncode=" + utfEncode +
                ", fallbackDigestAlgorithm='" + fallbackDigestAlgorithm + '\'' +
                ", fallbackFolder='" + fallbackFolder + '\'' +
                ", numberOfFallbackTuples=" + numberOfFallbackTuples +
                ", fallbackTupleSize=" + fallbackTupleSize +
                '}';
    }
}
