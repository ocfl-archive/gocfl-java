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
package org.objectspace.gocfl.extensions.layout0007;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0007-n-tuple-omit-prefix-storage-layout}.
 *
 * @author Juergen Enge
 */
public class NTupleOmitPrefixStorageLayout0007Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("delimiter")
    private String delimiter = ":";

    @JsonProperty("tupleSize")
    private int tupleSize = 0;

    @JsonProperty("numberOfTuples")
    private int numberOfTuples = 0;

    @JsonProperty("zeroPadding")
    private String zeroPadding = "none";

    @JsonProperty("reverseObjectRoot")
    private boolean reverseObjectRoot = false;

    /**
     * Constructs a default configuration.
     */
    public NTupleOmitPrefixStorageLayout0007Config() {
        this.extensionName = NTupleOmitPrefixStorageLayout0007Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     *
     * @param extensionName     extension name
     * @param delimiter         delimiter
     * @param tupleSize         tuple size
     * @param numberOfTuples    number of tuples
     * @param zeroPadding       zero padding ("left", "right", or "none")
     * @param reverseObjectRoot whether to reverse base tuples
     */
    @JsonCreator
    public NTupleOmitPrefixStorageLayout0007Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("delimiter") String delimiter,
            @JsonProperty("tupleSize") int tupleSize,
            @JsonProperty("numberOfTuples") int numberOfTuples,
            @JsonProperty("zeroPadding") String zeroPadding,
            @JsonProperty("reverseObjectRoot") boolean reverseObjectRoot) {
        this.extensionName = extensionName != null ? extensionName : NTupleOmitPrefixStorageLayout0007Extension.NAME;
        this.delimiter = delimiter != null ? delimiter : ":";
        this.tupleSize = tupleSize;
        this.numberOfTuples = numberOfTuples;
        this.zeroPadding = zeroPadding != null ? zeroPadding : "none";
        this.reverseObjectRoot = reverseObjectRoot;
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public String getDelimiter() {
        return delimiter;
    }

    public void setDelimiter(String delimiter) {
        this.delimiter = delimiter;
    }

    public int getTupleSize() {
        return tupleSize;
    }

    public void setTupleSize(int tupleSize) {
        this.tupleSize = tupleSize;
    }

    public int getNumberOfTuples() {
        return numberOfTuples;
    }

    public void setNumberOfTuples(int numberOfTuples) {
        this.numberOfTuples = numberOfTuples;
    }

    public String getZeroPadding() {
        return zeroPadding;
    }

    public void setZeroPadding(String zeroPadding) {
        this.zeroPadding = zeroPadding;
    }

    public boolean isReverseObjectRoot() {
        return reverseObjectRoot;
    }

    public void setReverseObjectRoot(boolean reverseObjectRoot) {
        this.reverseObjectRoot = reverseObjectRoot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NTupleOmitPrefixStorageLayout0007Config that = (NTupleOmitPrefixStorageLayout0007Config) o;
        return tupleSize == that.tupleSize &&
                numberOfTuples == that.numberOfTuples &&
                reverseObjectRoot == that.reverseObjectRoot &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(delimiter, that.delimiter) &&
                Objects.equals(zeroPadding, that.zeroPadding);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, delimiter, tupleSize, numberOfTuples, zeroPadding, reverseObjectRoot);
    }

    @Override
    public String toString() {
        return "NTupleOmitPrefixStorageLayout0007Config{" +
                "extensionName='" + extensionName + '\'' +
                ", delimiter='" + delimiter + '\'' +
                ", tupleSize=" + tupleSize +
                ", numberOfTuples=" + numberOfTuples +
                ", zeroPadding='" + zeroPadding + '\'' +
                ", reverseObjectRoot=" + reverseObjectRoot +
                '}';
    }
}
