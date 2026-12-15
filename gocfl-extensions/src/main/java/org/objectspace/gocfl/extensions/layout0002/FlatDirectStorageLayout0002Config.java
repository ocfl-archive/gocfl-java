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
package org.objectspace.gocfl.extensions.layout0002;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code 0002-flat-direct-storage-layout}.
 *
 * @author Juergen Enge
 */
public class FlatDirectStorageLayout0002Config implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    /**
     * Constructs a default configuration.
     */
    public FlatDirectStorageLayout0002Config() {
        this.extensionName = FlatDirectStorageLayout0002Extension.NAME;
    }

    /**
     * Constructs a configuration with the specified extension name.
     *
     * @param extensionName extension name
     */
    @JsonCreator
    public FlatDirectStorageLayout0002Config(@JsonProperty("extensionName") String extensionName) {
        this.extensionName = extensionName != null ? extensionName : FlatDirectStorageLayout0002Extension.NAME;
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FlatDirectStorageLayout0002Config that = (FlatDirectStorageLayout0002Config) o;
        return Objects.equals(extensionName, that.extensionName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName);
    }

    @Override
    public String toString() {
        return "FlatDirectStorageLayout0002Config{" +
                "extensionName='" + extensionName + '\'' +
                '}';
    }
}
