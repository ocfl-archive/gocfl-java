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
package org.objectspace.gocfl.extensions.layout0006;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0006-flat-omit-prefix-storage-layout}.
 *
 * @author Juergen Enge
 */
public class FlatOmitPrefixStorageLayout0006Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    @JsonProperty("delimiter")
    private String delimiter = ":";

    /**
     * Constructs a default configuration.
     */
    public FlatOmitPrefixStorageLayout0006Config() {
        this.extensionName = FlatOmitPrefixStorageLayout0006Extension.NAME;
    }

    /**
     * Constructs a configuration with parameters.
     *
     * @param extensionName extension name
     * @param delimiter     prefix delimiter string
     */
    @JsonCreator
    public FlatOmitPrefixStorageLayout0006Config(
            @JsonProperty("extensionName") String extensionName,
            @JsonProperty("delimiter") String delimiter) {
        this.extensionName = extensionName != null ? extensionName : FlatOmitPrefixStorageLayout0006Extension.NAME;
        this.delimiter = delimiter != null ? delimiter : ":";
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FlatOmitPrefixStorageLayout0006Config that = (FlatOmitPrefixStorageLayout0006Config) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(delimiter, that.delimiter);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, delimiter);
    }

    @Override
    public String toString() {
        return "FlatOmitPrefixStorageLayout0006Config{" +
                "extensionName='" + extensionName + '\'' +
                ", delimiter='" + delimiter + '\'' +
                '}';
    }
}
