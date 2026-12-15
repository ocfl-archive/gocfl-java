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
package org.objectspace.gocfl.ocfl.extension.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Base configuration model for all OCFL extensions.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class BaseExtensionConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName;

    /**
     * Default constructor for Jackson deserialization.
     */
    public BaseExtensionConfig() {
    }

    /**
     * Constructs a base extension configuration with the given extension name.
     *
     * @param extensionName the unique extension name
     */
    public BaseExtensionConfig(String extensionName) {
        this.extensionName = extensionName;
    }

    /**
     * Returns the unique extension name.
     *
     * @return extension name
     */
    public String getExtensionName() {
        return extensionName;
    }

    /**
     * Sets the unique extension name.
     *
     * @param extensionName extension name
     */
    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BaseExtensionConfig that = (BaseExtensionConfig) o;
        return Objects.equals(extensionName, that.extensionName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName);
    }

    @Override
    public String toString() {
        return "BaseExtensionConfig{" +
                "extensionName='" + extensionName + '\'' +
                '}';
    }
}
