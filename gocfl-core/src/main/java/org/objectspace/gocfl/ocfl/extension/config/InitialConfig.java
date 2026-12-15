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
import java.util.Objects;

/**
 * Configuration model for the OCFL {@code initial} extension.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class InitialConfig extends BaseExtensionConfig {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String INITIAL_EXTENSION_NAME = "initial";

    @JsonProperty("extension")
    private String extension;

    /**
     * Default constructor for Jackson deserialization.
     */
    public InitialConfig() {
        super(INITIAL_EXTENSION_NAME);
    }

    /**
     * Constructs an initial configuration pointing to the specified functional extension.
     *
     * @param extension name of the extension that must be applied first
     */
    public InitialConfig(String extension) {
        super(INITIAL_EXTENSION_NAME);
        this.extension = extension;
    }

    /**
     * Returns the name of the functional extension to be applied first.
     *
     * @return functional extension name
     */
    public String getExtension() {
        return extension;
    }

    /**
     * Sets the name of the functional extension to be applied first.
     *
     * @param extension functional extension name
     */
    public void setExtension(String extension) {
        this.extension = extension;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        InitialConfig that = (InitialConfig) o;
        return Objects.equals(extension, that.extension);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), extension);
    }

    @Override
    public String toString() {
        return "InitialConfig{" +
                "extensionName='" + getExtensionName() + '\'' +
                ", extension='" + extension + '\'' +
                '}';
    }
}
