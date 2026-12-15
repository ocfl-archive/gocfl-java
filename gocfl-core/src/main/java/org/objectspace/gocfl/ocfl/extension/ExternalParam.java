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
package org.objectspace.gocfl.ocfl.extension;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Descriptor for an external parameter accepted by an OCFL extension.
 * Compatible with the Go ExternalParam definition.
 */
public class ExternalParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String extensionName;
    private List<String> functions = new ArrayList<>();
    private String param;
    private String name;
    private String description;
    private String defaultValue = "";
    private boolean required;

    public ExternalParam() {
    }

    public ExternalParam(String name, String description, String defaultValue, boolean required) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue != null ? defaultValue : "";
        this.required = required;
    }

    public ExternalParam(String extensionName, List<String> functions, String param, String description, String defaultValue) {
        this.extensionName = extensionName;
        this.functions = functions != null ? new ArrayList<>(functions) : new ArrayList<>();
        this.param = param;
        this.name = (extensionName != null && !extensionName.isEmpty() && param != null && !param.isEmpty())
                ? "ext-" + extensionName + "-" + param
                : (param != null ? param : "");
        this.description = description != null ? description : "";
        this.defaultValue = defaultValue != null ? defaultValue : "";
        this.required = false;
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public List<String> getFunctions() {
        return functions != null ? Collections.unmodifiableList(functions) : List.of();
    }

    public void setFunctions(List<String> functions) {
        this.functions = functions != null ? new ArrayList<>(functions) : new ArrayList<>();
    }

    public String getParam() {
        return param;
    }

    public void setParam(String param) {
        this.param = param;
    }

    public String getName() {
        return name != null && !name.isEmpty() ? name : getParamName();
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getParamName() {
        if (name != null && !name.isEmpty()) {
            return name;
        }
        if (extensionName != null && !extensionName.isEmpty() && param != null && !param.isEmpty()) {
            return "ext-" + extensionName + "-" + param;
        }
        return param != null ? param : "";
    }

    public boolean isApplicable(String functionName) {
        if (functions == null || functions.isEmpty()) {
            return true;
        }
        if (functionName == null || functionName.isEmpty()) {
            return false;
        }
        return functions.stream().anyMatch(f -> f.equalsIgnoreCase(functionName));
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue != null ? defaultValue : "";
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ExternalParam that = (ExternalParam) o;
        return required == that.required &&
                Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(functions, that.functions) &&
                Objects.equals(param, that.param) &&
                Objects.equals(name, that.name) &&
                Objects.equals(description, that.description) &&
                Objects.equals(defaultValue, that.defaultValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, functions, param, name, description, defaultValue, required);
    }

    @Override
    public String toString() {
        return "ExternalParam{" +
                "extensionName='" + extensionName + '\'' +
                ", functions=" + functions +
                ", param='" + param + '\'' +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", defaultValue='" + defaultValue + '\'' +
                ", required=" + required +
                '}';
    }
}
