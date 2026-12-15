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

import java.util.Objects;

/**
 * Entry describing a logical content subpath and its description.
 *
 * @author Juergen Enge
 */
public class ContentSubpathEntry {

    @JsonProperty("path")
    private String path = "";

    @JsonProperty("description")
    private String description = "";

    /**
     * Default constructor.
     */
    public ContentSubpathEntry() {
    }

    /**
     * Constructor with path and description.
     *
     * @param path        subpath within the content directory
     * @param description human-readable description
     */
    public ContentSubpathEntry(String path, String description) {
        this.path = path != null ? path : "";
        this.description = description != null ? description : "";
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path != null ? path : "";
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description != null ? description : "";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContentSubpathEntry that = (ContentSubpathEntry) o;
        return Objects.equals(path, that.path) &&
                Objects.equals(description, that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, description);
    }

    @Override
    public String toString() {
        return "ContentSubpathEntry{" +
                "path='" + path + '\'' +
                ", description='" + description + '\'' +
                '}';
    }
}
