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
package org.objectspace.gocfl.extensions.layout0004;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0004-hashed-n-tuple-storage-layout}.
 *
 * @author Juergen Enge
 */
public class HashedNTupleStorageLayout0004Config implements Serializable {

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

    @JsonProperty("shortObjectRoot")
    private boolean shortObjectRoot = false;

    /**
     * Constructs a default configuration.
     */
    public HashedNTupleStorageLayout0004Config() {
        this.extensionName = HashedNTupleStorageLayout0004Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     *
     * @param extensionName   extension name
     * @param digestAlgorithm digest algorithm
     * @param tupleSize       tuple size
     * @param numberOfTuples  number of tuples
     * @param shortObjectRoot whether to truncate object root directory
     */
    @JsonCreator
    public HashedNTupleStorageLayout0004Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("digestAlgorithm") String digestAlgorithm,
            @JsonProperty("tupleSize") int tupleSize,
            @JsonProperty("numberOfTuples") int numberOfTuples,
            @JsonProperty("shortObjectRoot") boolean shortObjectRoot) {
        this.extensionName = extensionName != null ? extensionName : HashedNTupleStorageLayout0004Extension.NAME;
        this.digestAlgorithm = digestAlgorithm != null ? digestAlgorithm : "sha512";
        this.tupleSize = tupleSize;
        this.numberOfTuples = numberOfTuples;
        this.shortObjectRoot = shortObjectRoot;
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

    public boolean isShortObjectRoot() {
        return shortObjectRoot;
    }

    public void setShortObjectRoot(boolean shortObjectRoot) {
        this.shortObjectRoot = shortObjectRoot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HashedNTupleStorageLayout0004Config that = (HashedNTupleStorageLayout0004Config) o;
        return tupleSize == that.tupleSize &&
                numberOfTuples == that.numberOfTuples &&
                shortObjectRoot == that.shortObjectRoot &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(digestAlgorithm, that.digestAlgorithm);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, digestAlgorithm, tupleSize, numberOfTuples, shortObjectRoot);
    }

    @Override
    public String toString() {
        return "HashedNTupleStorageLayout0004Config{" +
                "extensionName='" + extensionName + '\'' +
                ", digestAlgorithm='" + digestAlgorithm + '\'' +
                ", tupleSize=" + tupleSize +
                ", numberOfTuples=" + numberOfTuples +
                ", shortObjectRoot=" + shortObjectRoot +
                '}';
    }
}
