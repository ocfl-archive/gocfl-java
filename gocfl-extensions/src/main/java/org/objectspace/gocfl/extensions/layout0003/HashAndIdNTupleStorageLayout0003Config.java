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
package org.objectspace.gocfl.extensions.layout0003;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0003-hash-and-id-n-tuple-storage-layout}.
 *
 * @author Juergen Enge
 */
public class HashAndIdNTupleStorageLayout0003Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("digestAlgorithm")
    private String digestAlgorithm = "sha512";

    @JsonProperty("tupleSize")
    private int tupleSize = 0;

    @JsonProperty("numberOfTuples")
    private int numberOfTuples = 0;

    /**
     * Constructs a default configuration.
     */
    public HashAndIdNTupleStorageLayout0003Config() {
        this.extensionName = HashAndIdNTupleStorageLayout0003Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     *
     * @param extensionName   extension name
     * @param digestAlgorithm digest algorithm
     * @param tupleSize       tuple size
     * @param numberOfTuples  number of tuples
     */
    @JsonCreator
    public HashAndIdNTupleStorageLayout0003Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("digestAlgorithm") String digestAlgorithm,
            @JsonProperty("tupleSize") int tupleSize,
            @JsonProperty("numberOfTuples") int numberOfTuples) {
        this.extensionName = extensionName != null ? extensionName : HashAndIdNTupleStorageLayout0003Extension.NAME;
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : "sha512";
        this.tupleSize = tupleSize;
        this.numberOfTuples = numberOfTuples;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HashAndIdNTupleStorageLayout0003Config that = (HashAndIdNTupleStorageLayout0003Config) o;
        return tupleSize == that.tupleSize &&
                numberOfTuples == that.numberOfTuples &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(digestAlgorithm, that.digestAlgorithm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, digestAlgorithm, tupleSize, numberOfTuples);
    }

    @Override
    public String toString() {
        return "HashAndIdNTupleStorageLayout0003Config{" +
                "extensionName='" + extensionName + '\'' +
                ", digestAlgorithm='" + digestAlgorithm + '\'' +
                ", tupleSize=" + tupleSize +
                ", numberOfTuples=" + numberOfTuples +
                '}';
    }
}
