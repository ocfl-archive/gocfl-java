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
package org.objectspace.gocfl.extensions.layout0012;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0012-hash-and-no-prefix-id-n-tuple-storage-layout}.
 *
 * @author Juergen Enge
 */
public class HashAndNoPrefixIdNTupleStorageLayout0012Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("digestAlgorithm")
    private String digestAlgorithm = "sha256";

    @JsonProperty("tupleSize")
    private int tupleSize = 3;

    @JsonProperty("numberOfTuples")
    private int numberOfTuples = 3;

    @JsonProperty("delimiters")
    private List<String> delimiters = new ArrayList<>();

    /**
     * Constructs a default configuration.
     */
    public HashAndNoPrefixIdNTupleStorageLayout0012Config() {
        this.extensionName = HashAndNoPrefixIdNTupleStorageLayout0012Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     */
    @JsonCreator
    public HashAndNoPrefixIdNTupleStorageLayout0012Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("digestAlgorithm") String digestAlgorithm,
            @JsonProperty("tupleSize") int tupleSize,
            @JsonProperty("numberOfTuples") int numberOfTuples,
            @JsonProperty("delimiters") List<String> delimiters) {
        this.extensionName = extensionName != null ? extensionName : HashAndNoPrefixIdNTupleStorageLayout0012Extension.NAME;
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : "sha256";
        this.tupleSize = tupleSize;
        this.numberOfTuples = numberOfTuples;
        this.delimiters = delimiters != null ? new ArrayList<>(delimiters) : new ArrayList<>();
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public String getDigestAlgorithm() {
        return digestAlgorithm;
    }

    public void setDigestAlgorithm(String digestAlgorithm) {
        this.digestAlgorithm = digestAlgorithm;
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

    public List<String> getDelimiters() {
        return delimiters;
    }

    public void setDelimiters(List<String> delimiters) {
        this.delimiters = delimiters != null ? new ArrayList<>(delimiters) : new ArrayList<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HashAndNoPrefixIdNTupleStorageLayout0012Config that = (HashAndNoPrefixIdNTupleStorageLayout0012Config) o;
        return tupleSize == that.tupleSize &&
                numberOfTuples == that.numberOfTuples &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(digestAlgorithm, that.digestAlgorithm) &&
                Objects.equals(delimiters, that.delimiters);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, digestAlgorithm, tupleSize, numberOfTuples, delimiters);
    }

    @Override
    public String toString() {
        return "HashAndNoPrefixIdNTupleStorageLayout0012Config{" +
                "extensionName='" + extensionName + '\'' +
                ", digestAlgorithm='" + digestAlgorithm + '\'' +
                ", tupleSize=" + tupleSize +
                ", numberOfTuples=" + numberOfTuples +
                ", delimiters=" + delimiters +
                '}';
    }
}
