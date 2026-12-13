package org.gocfl.ocfl.extension.config;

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
