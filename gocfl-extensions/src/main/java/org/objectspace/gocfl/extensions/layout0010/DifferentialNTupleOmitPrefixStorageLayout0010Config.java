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
package org.objectspace.gocfl.extensions.layout0010;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0010-differential-n-tuple-omit-prefix-storage-layout}.
 *
 * @author Juergen Enge
 */
public class DifferentialNTupleOmitPrefixStorageLayout0010Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("delimiter")
    private String delimiter = ":";

    @JsonProperty("tupleSegmentSizes")
    private List<Integer> tupleSegmentSizes = new ArrayList<>();

    @JsonProperty("fullIdentifierAsObjectRoot")
    private boolean fullIdentifierAsObjectRoot = true;

    /**
     * Constructs a default configuration.
     */
    public DifferentialNTupleOmitPrefixStorageLayout0010Config() {
        this.extensionName = DifferentialNTupleOmitPrefixStorageLayout0010Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     *
     * @param extensionName              extension name
     * @param delimiter                  delimiter string
     * @param tupleSegmentSizes          list of segment sizes
     * @param fullIdentifierAsObjectRoot whether to append the prefix-omitted identifier as the leaf folder
     */
    @JsonCreator
    public DifferentialNTupleOmitPrefixStorageLayout0010Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("delimiter") String delimiter,
            @JsonProperty("tupleSegmentSizes") List<Integer> tupleSegmentSizes,
            @JsonProperty("fullIdentifierAsObjectRoot") boolean fullIdentifierAsObjectRoot) {
        this.extensionName = extensionName != null ? extensionName : DifferentialNTupleOmitPrefixStorageLayout0010Extension.NAME;
        this.delimiter = delimiter != null ? delimiter : ":";
        this.tupleSegmentSizes = tupleSegmentSizes != null ? new ArrayList<>(tupleSegmentSizes) : new ArrayList<>();
        this.fullIdentifierAsObjectRoot = fullIdentifierAsObjectRoot;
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

    public List<Integer> getTupleSegmentSizes() {
        return tupleSegmentSizes;
    }

    public void setTupleSegmentSizes(List<Integer> tupleSegmentSizes) {
        this.tupleSegmentSizes = tupleSegmentSizes != null ? new ArrayList<>(tupleSegmentSizes) : new ArrayList<>();
    }

    public boolean isFullIdentifierAsObjectRoot() {
        return fullIdentifierAsObjectRoot;
    }

    public void setFullIdentifierAsObjectRoot(boolean fullIdentifierAsObjectRoot) {
        this.fullIdentifierAsObjectRoot = fullIdentifierAsObjectRoot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DifferentialNTupleOmitPrefixStorageLayout0010Config that = (DifferentialNTupleOmitPrefixStorageLayout0010Config) o;
        return fullIdentifierAsObjectRoot == that.fullIdentifierAsObjectRoot &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(delimiter, that.delimiter) &&
                Objects.equals(tupleSegmentSizes, that.tupleSegmentSizes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, delimiter, tupleSegmentSizes, fullIdentifierAsObjectRoot);
    }

    @Override
    public String toString() {
        return "DifferentialNTupleOmitPrefixStorageLayout0010Config{" +
                "extensionName='" + extensionName + '\'' +
                ", delimiter='" + delimiter + '\'' +
                ", tupleSegmentSizes=" + tupleSegmentSizes +
                ", fullIdentifierAsObjectRoot=" + fullIdentifierAsObjectRoot +
                '}';
    }
}
