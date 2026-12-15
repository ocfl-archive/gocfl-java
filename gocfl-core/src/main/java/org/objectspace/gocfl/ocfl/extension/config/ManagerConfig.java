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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration model for {@code NNNN-gocfl-extension-manager}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class ManagerConfig extends BaseExtensionConfig {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String GOCFL_EXTENSION_MANAGER_NAME = "NNNN-gocfl-extension-manager";

    @JsonProperty("sort")
    private Map<String, List<String>> sort = new HashMap<>();

    @JsonProperty("exclusion")
    private Map<String, List<List<String>>> exclusion = new HashMap<>();

    /**
     * Default constructor for Jackson deserialization.
     */
    public ManagerConfig() {
        super(GOCFL_EXTENSION_MANAGER_NAME);
    }

    /**
     * Constructs a manager configuration with sorting and exclusion rules.
     *
     * @param sort      sorting rules mapping hook names to ordered extension names
     * @param exclusion exclusion rules mapping hook names to lists of conflicting extension groups
     */
    public ManagerConfig(Map<String, List<String>> sort, Map<String, List<List<String>>> exclusion) {
        super(GOCFL_EXTENSION_MANAGER_NAME);
        this.sort = sort != null ? new HashMap<>(sort) : new HashMap<>();
        this.exclusion = exclusion != null ? new HashMap<>(exclusion) : new HashMap<>();
    }

    /**
     * Returns the sorting rules for extension hooks.
     *
     * @return map of hook name to ordered list of extension names
     */
    public Map<String, List<String>> getSort() {
        return sort;
    }

    /**
     * Sets the sorting rules for extension hooks.
     *
     * @param sort map of hook name to ordered list of extension names
     */
    public void setSort(Map<String, List<String>> sort) {
        this.sort = sort != null ? new HashMap<>(sort) : new HashMap<>();
    }

    /**
     * Returns the exclusion rules for extension hooks.
     *
     * @return map of hook name to exclusion groups
     */
    public Map<String, List<List<String>>> getExclusion() {
        return exclusion;
    }

    /**
     * Sets the exclusion rules for extension hooks.
     *
     * @param exclusion map of hook name to exclusion groups
     */
    public void setExclusion(Map<String, List<List<String>>> exclusion) {
        this.exclusion = exclusion != null ? new HashMap<>(exclusion) : new HashMap<>();
    }

    /**
     * Adds a sort ordering for a specific hook group.
     *
     * @param hookGroup      hook group identifier
     * @param extensionNames ordered extension names
     * @return this configuration instance for chaining
     */
    public ManagerConfig addSort(String hookGroup, List<String> extensionNames) {
        if (this.sort == null) {
            this.sort = new HashMap<>();
        }
        this.sort.put(hookGroup, new ArrayList<>(extensionNames));
        return this;
    }

    /**
     * Adds an exclusion group for a specific hook group.
     *
     * @param hookGroup      hook group identifier
     * @param extensionGroup conflicting extension names where only the first active is kept
     * @return this configuration instance for chaining
     */
    public ManagerConfig addExclusion(String hookGroup, List<String> extensionGroup) {
        if (this.exclusion == null) {
            this.exclusion = new HashMap<>();
        }
        this.exclusion.computeIfAbsent(hookGroup, k -> new ArrayList<>()).add(new ArrayList<>(extensionGroup));
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        ManagerConfig that = (ManagerConfig) o;
        return Objects.equals(sort, that.sort) && Objects.equals(exclusion, that.exclusion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), sort, exclusion);
    }

    @Override
    public String toString() {
        return "ManagerConfig{" +
                "extensionName='" + getExtensionName() + '\'' +
                ", sort=" + sort +
                ", exclusion=" + exclusion +
                '}';
    }
}
