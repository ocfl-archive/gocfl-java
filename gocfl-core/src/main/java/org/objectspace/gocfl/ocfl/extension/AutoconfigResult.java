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

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Structured result returned by {@link InitializableConfig#initConfig(String, org.objectspace.gocfl.ocfl.logger.OcflLogger)}
 * and {@link Autoconfigurable#autoconfig(org.objectspace.gocfl.ocfl.logger.OcflLogger)}.
 * <p>
 * Combines generated configuration key-value entries with structured diagnostic {@link ConfigNotice} items.
 */
public class AutoconfigResult {

    private final Map<String, String> values;
    private final List<ConfigNotice> notices;

    /**
     * Constructs an empty {@link AutoconfigResult}.
     */
    public AutoconfigResult() {
        this(new LinkedHashMap<>(), new ArrayList<>());
    }

    /**
     * Constructs an {@link AutoconfigResult} initialized with the given values.
     *
     * @param values generated configuration key-value entries
     */
    public AutoconfigResult(Map<String, String> values) {
        this(values, new ArrayList<>());
    }

    /**
     * Constructs an {@link AutoconfigResult} initialized with the given values and notices.
     *
     * @param values  generated configuration key-value entries
     * @param notices diagnostic notices
     */
    public AutoconfigResult(Map<String, String> values, List<ConfigNotice> notices) {
        this.values = values != null ? new LinkedHashMap<>(values) : new LinkedHashMap<>();
        this.notices = notices != null ? new ArrayList<>(notices) : new ArrayList<>();
    }

    /**
     * Returns the mutable map of generated configuration values.
     *
     * @return configuration values map
     */
    public Map<String, String> getValues() {
        return values;
    }

    /**
     * Returns an unmodifiable view of all recorded notices.
     *
     * @return list of notices
     */
    public List<ConfigNotice> getNotices() {
        return Collections.unmodifiableList(notices);
    }

    /**
     * Stores a configuration key-value entry.
     *
     * @param key   configuration key
     * @param value configuration value
     * @return this result instance
     */
    public AutoconfigResult putValue(String key, String value) {
        if (key != null) {
            values.put(key, value);
        }
        return this;
    }

    /**
     * Adds a structured diagnostic notice.
     *
     * @param level     severity level
     * @param component affected sub-component
     * @param message   human-readable summary
     * @param hint      optional actionable detail
     * @return this result instance
     */
    public AutoconfigResult addNotice(NoticeLevel level, String component, String message, String hint) {
        notices.add(new ConfigNotice(level, component, message, hint));
        return this;
    }

    /**
     * Adds an {@link NoticeLevel#INFO} notice.
     */
    public AutoconfigResult addInfo(String component, String message, String hint) {
        return addNotice(NoticeLevel.INFO, component, message, hint);
    }

    /**
     * Adds a {@link NoticeLevel#WARNING} notice.
     */
    public AutoconfigResult addWarning(String component, String message, String hint) {
        return addNotice(NoticeLevel.WARNING, component, message, hint);
    }

    /**
     * Adds an {@link NoticeLevel#ERROR} notice.
     */
    public AutoconfigResult addError(String component, String message, String hint) {
        return addNotice(NoticeLevel.ERROR, component, message, hint);
    }

    /**
     * Returns {@code true} if any notice has level {@link NoticeLevel#WARNING} or {@link NoticeLevel#ERROR}.
     *
     * @return whether warnings or errors are present
     */
    public boolean hasWarnings() {
        for (ConfigNotice notice : notices) {
            if (notice.level() == NoticeLevel.WARNING || notice.level() == NoticeLevel.ERROR) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if both {@code values} and {@code notices} are empty.
     *
     * @return whether the result is empty
     */
    public boolean isEmpty() {
        return values.isEmpty() && notices.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutoconfigResult that)) return false;
        return Objects.equals(values, that.values) && Objects.equals(notices, that.notices);
    }

    @Override
    public int hashCode() {
        return Objects.hash(values, notices);
    }

    @Override
    public String toString() {
        return "AutoconfigResult{values=" + values + ", notices=" + notices + '}';
    }
}
