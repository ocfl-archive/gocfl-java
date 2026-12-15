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
package org.objectspace.gocfl.extensions.contentsubpath;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration for OCFL Community Extension {@code NNNN-content-subpath}.
 *
 * @author Juergen Enge
 */
public class ContentSubpathConfig implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @JsonProperty("extensionName")
    private String extensionName = ContentSubpathExtension.NAME;

    @JsonProperty("subPath")
    private Map<String, ContentSubpathEntry> subPath = new LinkedHashMap<>();

    /**
     * Constructs a default {@link ContentSubpathConfig}.
     */
    public ContentSubpathConfig() {
        this.subPath.put("content", new ContentSubpathEntry("content", "default content folder"));
    }

    /**
     * Constructs a {@link ContentSubpathConfig} with the given subpath map.
     *
     * @param subPath target subpath mapping
     */
    public ContentSubpathConfig(Map<String, ContentSubpathEntry> subPath) {
        if (subPath != null) {
            this.subPath.putAll(subPath);
        } else {
            this.subPath.put("content", new ContentSubpathEntry("content", "default content folder"));
        }
    }

    public String getExtensionName() {
        return extensionName;
    }

    public void setExtensionName(String extensionName) {
        this.extensionName = extensionName;
    }

    public Map<String, ContentSubpathEntry> getSubPath() {
        return subPath;
    }

    public void setSubPath(Map<String, ContentSubpathEntry> subPath) {
        this.subPath = subPath != null ? subPath : new LinkedHashMap<>();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContentSubpathConfig that = (ContentSubpathConfig) o;
        return Objects.equals(extensionName, that.extensionName) &&
                Objects.equals(subPath, that.subPath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extensionName, subPath);
    }

    @Override
    public String toString() {
        return "ContentSubpathConfig{" +
                "extensionName='" + extensionName + '\'' +
                ", subPath=" + subPath +
                '}';
    }
}
